package com.goodoldtimes.ic2;

import java.util.function.IntUnaryOperator;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.core.FluidContainers;
import com.goodoldtimes.forestry.factory.LiquidContainers;
import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSource;
import com.goodoldtimes.ic2.generator.ActivityMeter;
import com.goodoldtimes.ic2.generator.FuelBurner;
import com.goodoldtimes.ic2.generator.FuelSlot;
import com.goodoldtimes.ic2.generator.GeneratorBuffer;
import com.goodoldtimes.ic2.generator.GeneratorKind;
import com.goodoldtimes.ic2.generator.GeothermalTank;
import com.goodoldtimes.ic2.generator.SolarRule;
import com.goodoldtimes.ic2.generator.TankSlot;
import com.goodoldtimes.ic2.generator.WaterMillRule;
import com.goodoldtimes.ic2.generator.WindMillRule;
import com.goodoldtimes.ic2.generator.WindSite;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.phys.Vec3;

/**
 * The energy, the slots and the tick of a generator; the fuel side is the rule of its
 * {@link GeneratorKind}. A source of the EU network on every face, a sink on none. Saves
 * {@code fuel}, {@code storage} and the slots in the vanilla container form.
 * <p>
 * The rule is made on the first tick, with its random start phase drawn from the level's random
 * (not saved: a reloaded generator draws a new one); until then the loaded fuel waits beside it.
 */
public class GeneratorBlockEntity extends BaseContainerBlockEntity implements EuSource, WorldlyContainer {
	/** The upper slot: charges an electric item of tier 1. */
	public static final int CHARGE_SLOT = 0;
	/** The lower slot, for the kinds that have one: fuel, or the bucket or cell of the tank. */
	public static final int FUEL_SLOT = 1;
	/** Every generator charges an item as a tier-1 source. */
	public static final int ITEM_TIER = 1;
	/** Droplets in one unit of lava in the geothermal generator's tank (1000 units to the bucket). */
	public static final long DROPLETS_PER_UNIT = FluidConstants.BUCKET / GeothermalTank.PORTION;
	private static final String FUEL_TAG = "fuel";
	private static final String STORAGE_TAG = "storage";
	/** The 1.2.5 rule: the screen stays open while the player is within 8 blocks of the block's centre. */
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;
	/** The wind gauge counts hundredths of an EU per tick. */
	public static final int WIND_GAUGE_SCALE = 100;
	/** The rotor gauge is full at 3 EU per tick. */
	public static final int ROTOR_FULL = 3;
	/** The heat gauge starts above 5 EU per tick ({@link WindMillRule#SAFE_VALUE}) and is full 5 above it. */
	public static final int HEAT_SPAN = 5;
	/** A broken wind mill drops up to this many iron ingots. */
	private static final int MAX_BREAK_INGOTS = 4;
	private static final int[] UPPER = {CHARGE_SLOT};
	private static final int[] LOWER = {FUEL_SLOT};

	private final GeneratorKind kind;
	private final GeneratorBuffer buffer;
	/** The geothermal generator's tank as pipes see it; null for the other kinds. */
	private final @Nullable LavaStorage lavaStorage;
	private NonNullList<ItemStack> items;
	/** The fuel side, made on the first server tick. */
	private GeneratorBuffer.@Nullable Fuel rule;
	/** The lit look of the slow generators; null for the others. */
	private @Nullable ActivityMeter meter;
	/** The fuel read from the save, handed to the rule when it is made. */
	private int loadedFuel;
	/** The flame gauge's full mark taken from the fuel left, until an item gives one; not saved. */
	private int reloadedFullMark;
	/** The height the wind mill uses instead of its own; set only by the gametests. */
	private @Nullable Integer testHeight;
	/** The wind mill's rolls (the break roll and the ingot count) in place of the random; set only by the gametests. */
	private @Nullable IntUnaryOperator testRoll;

	public GeneratorBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Generators.BLOCK_ENTITY, pos, state);
		this.kind = state.getBlock() instanceof GeneratorBlock block ? block.kind() : GeneratorKind.GENERATOR;
		this.buffer = new GeneratorBuffer(kind);
		this.lavaStorage = kind == GeneratorKind.GEOTHERMAL ? new LavaStorage() : null;
		this.items = NonNullList.withSize(slotCount(kind), ItemStack.EMPTY);
	}

	/** Two slots (charge and fuel) for the fuel generator, the geothermal generator and the water mill; one (charge) for the others. */
	public static int slotCount(GeneratorKind kind) {
		return switch (kind) {
			case GENERATOR, GEOTHERMAL, WATER_MILL -> 2;
			case SOLAR_PANEL, WIND_MILL -> 1;
		};
	}

	public GeneratorKind kind() {
		return kind;
	}

	public GeneratorBuffer buffer() {
		return buffer;
	}

	/** Fuel units left: ticks of burning, lava or water units, sun or wind ticks. */
	public int fuel() {
		return rule != null ? rule.fuel() : loadedFuel;
	}

	/**
	 * What the fuel gauge of the screen shows, by kind: the fuel left (fuel generator), the lava or
	 * water in the tank (geothermal generator, water mill), 1 while the sun was seen at the last look
	 * and 0 otherwise (solar panel), the wind value in hundredths of an EU per tick (wind mill).
	 */
	public int gauge() {
		return switch (kind) {
			case GENERATOR, GEOTHERMAL, WATER_MILL -> fuel();
			case SOLAR_PANEL -> rule instanceof SolarRule solar && solar.sun() ? 1 : 0;
			case WIND_MILL -> rule instanceof WindMillRule mill ? (int) Math.round(mill.value() * WIND_GAUGE_SCALE) : 0;
		};
	}

	/**
	 * The fuel generator's full mark: the fuel the last item gave. Before any item in this session
	 * (a generator reloaded with fuel left: the mark is not saved, as in 1.2.5) the fuel found at
	 * the first reading becomes the mark, so the flame starts full; kept in memory only.
	 */
	private int burnerFullMark() {
		int ofItem = rule instanceof FuelBurner burner ? burner.fuelOfItem() : 0;
		if (ofItem > 0) {
			return ofItem;
		}
		if (reloadedFullMark <= 0) {
			reloadedFullMark = fuel();
		}
		return reloadedFullMark;
	}

	/**
	 * The gauge's full mark, in the unit of {@link #gauge()}: the fuel the last item gave (or, before
	 * any, the fuel at the first reading), the tank size, 1 for the sun, 3 EU per tick for the wind mill's rotor.
	 */
	public int gaugeFull() {
		return switch (kind) {
			case GENERATOR -> burnerFullMark();
			case GEOTHERMAL -> GeothermalTank.TANK;
			case WATER_MILL -> WaterMillRule.TANK;
			case SOLAR_PANEL -> 1;
			case WIND_MILL -> ROTOR_FULL * WIND_GAUGE_SCALE;
		};
	}

	@Override
	public boolean emitsTo(EuSide side, EuNode receiver) {
		return true;
	}

	@Override
	public boolean acceptsFrom(EuSide side, EuNode emitter) {
		return false;
	}

	/** The packet of the last tick, never below 0 (the wind mill's can be). */
	@Override
	public int maxOutput() {
		return Math.max(0, buffer.maxOutput());
	}

	/** Server ticker: one tick of the buffer and the fuel side, then the lit look. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, GeneratorBlockEntity generator) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		GeneratorBuffer.Fuel fuel = generator.rule(serverLevel);
		int storedBefore = generator.buffer.stored();
		int fuelBefore = fuel.fuel();
		ItemStack charged = generator.items.get(CHARGE_SLOT);
		boolean produced = generator.buffer.tick(fuel, stored -> Ic2Electric.charge(charged, stored, ITEM_TIER, false, false),
				amount -> Ic2Energy.network(serverLevel).emit(Ic2Energy.euPos(pos), amount));
		if (generator.isRemoved()) {
			return;
		}
		boolean lit = generator.meter != null ? generator.meter.tick(produced) : produced;
		BlockState current = generator.getBlockState();
		if (current.getValue(GeneratorBlock.ACTIVE) != lit) {
			level.setBlock(pos, current.setValue(GeneratorBlock.ACTIVE, lit), Block.UPDATE_ALL);
		}
		if (generator.buffer.stored() != storedBefore || fuel.fuel() != fuelBefore) {
			generator.setChanged();
		}
	}

	/**
	 * Lava offered from outside (a pump beside): a geothermal generator pours it into its tank as
	 * {@link GeothermalTank#fill} says; any other kind takes none.
	 *
	 * @return the part of {@code amount} not taken
	 */
	public int offerLava(int amount) {
		if (kind != GeneratorKind.GEOTHERMAL || !(level instanceof ServerLevel serverLevel)
				|| !(rule(serverLevel) instanceof GeothermalTank tank)) {
			return amount;
		}
		int left = tank.fill(amount);
		if (left != amount) {
			setChanged();
		}
		return left;
	}

	/** The fluid storage of every face: the geothermal generator's tank, insert only; null for the other kinds. */
	public @Nullable Storage<FluidVariant> fluidStorage(@Nullable Direction side) {
		return lavaStorage;
	}

	/**
	 * The geothermal generator's tank seen from outside: takes lava only, counted in whole units
	 * rounded down, shows what it holds (the gates read it) and gives nothing back.
	 */
	private final class LavaStorage extends SnapshotParticipant<Integer> implements SingleSlotStorage<FluidVariant> {
		@Override
		public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			StoragePreconditions.notBlankNotNegative(resource, maxAmount);
			int units = (int) Math.min(maxAmount / DROPLETS_PER_UNIT, GeothermalTank.TANK - fuel());
			if (units <= 0 || !resource.isOf(Fluids.LAVA) || !(level instanceof ServerLevel serverLevel)
					|| !(rule(serverLevel) instanceof GeothermalTank tank)) {
				return 0;
			}
			updateSnapshots(transaction);
			return tank.add(units) * DROPLETS_PER_UNIT;
		}

		@Override
		public boolean supportsExtraction() {
			return false;
		}

		@Override
		public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			StoragePreconditions.notBlankNotNegative(resource, maxAmount);
			return 0;
		}

		@Override
		public boolean isResourceBlank() {
			return getResource().isBlank();
		}

		@Override
		public FluidVariant getResource() {
			return fuel() > 0 ? FluidVariant.of(Fluids.LAVA) : FluidVariant.blank();
		}

		@Override
		public long getAmount() {
			return Math.max(0, fuel()) * DROPLETS_PER_UNIT;
		}

		@Override
		public long getCapacity() {
			return GeothermalTank.TANK * DROPLETS_PER_UNIT;
		}

		@Override
		protected Integer createSnapshot() {
			return fuel();
		}

		@Override
		protected void readSnapshot(Integer snapshot) {
			setRuleFuel(rule, snapshot);
		}

		@Override
		protected void onFinalCommit() {
			setChanged();
		}
	}

	private GeneratorBuffer.Fuel rule(ServerLevel level) {
		if (rule == null) {
			RandomSource random = level.getRandom();
			rule = createRule(level, random);
			setRuleFuel(rule, loadedFuel);
			if (kind.delayedLook()) {
				meter = new ActivityMeter(random.nextInt(ActivityMeter.PERIOD));
			}
		}
		return rule;
	}

	private GeneratorBuffer.Fuel createRule(ServerLevel level, RandomSource random) {
		return switch (kind) {
			case GENERATOR -> new FuelBurner(new BurnerSlot());
			case GEOTHERMAL -> new GeothermalTank(new FluidSlot(TankLiquid.of(kind)));
			case WATER_MILL -> new WaterMillRule(random.nextInt(WaterMillRule.LOOK_PERIOD),
					new FluidSlot(TankLiquid.of(kind)), () -> waterAround(level));
			case SOLAR_PANEL -> new SolarRule(random.nextInt(SolarRule.LOOK_PERIOD), () -> sunVisible(level));
			case WIND_MILL -> new WindMillRule(random.nextInt(WindMillRule.LOOK_PERIOD), () -> Ic2Wind.wind(level.getServer()).strength(),
					new MillSite(level), windRoll(random), () -> breakMill(level, windRoll(level.getRandom())));
		};
	}

	private static void setRuleFuel(GeneratorBuffer.Fuel rule, int fuel) {
		if (rule instanceof FuelBurner burner) {
			burner.setFuel(fuel);
		} else if (rule instanceof GeothermalTank tank) {
			tank.setFuel(fuel);
		} else if (rule instanceof WaterMillRule mill) {
			mill.setFuel(fuel);
		} else if (rule instanceof SolarRule solar) {
			solar.setFuel(fuel);
		} else if (rule instanceof WindMillRule mill) {
			mill.setFuel(fuel);
		}
	}

	/**
	 * The blocks of the 3 × 3 × 3 around the mill whose fluid is water, source or flowing: a
	 * waterlogged block counts, today's form of a water block beside the mill.
	 */
	private int waterAround(ServerLevel level) {
		int count = 0;
		for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-1, -1, -1), worldPosition.offset(1, 1, 1))) {
			if (level.getFluidState(pos).is(Fluids.WATER)) {
				count++;
			}
		}
		return count;
	}

	/**
	 * Whether the solar panel sees the sun: it is day, the dimension has a sky, the block over the
	 * panel is open to the sky (nothing that stops sky light above it: glass does not, leaves do),
	 * and it neither rains nor thunders, unless the biome there has no precipitation (the 1.2.5
	 * desert rule).
	 */
	private boolean sunVisible(ServerLevel level) {
		return sunVisible(level, worldPosition.above());
	}

	/**
	 * The sun test of the solar panel at {@code over}, the block over the panel (or over whatever
	 * else looks at the sun, as the solar helmet): see {@link #sunVisible(ServerLevel)}.
	 */
	public static boolean sunVisible(ServerLevel level, BlockPos over) {
		if (!level.isBrightOutside() || !level.dimensionType().hasSkyLight() || !openToTheSky(level, over)) {
			return false;
		}
		return !level.isRaining() && !level.isThundering() || !level.getBiome(over).value().hasPrecipitation();
	}

	/**
	 * Whether sky light falls straight down to {@code pos}: read from the chunk's sky light
	 * sources, which follow each block change at once (the light engine itself catches up later).
	 */
	private static boolean openToTheSky(ServerLevel level, BlockPos pos) {
		int lowestSource = level.getChunkAt(pos).getSkyLightSources()
				.getLowestSourceY(SectionPos.sectionRelative(pos.getX()), SectionPos.sectionRelative(pos.getZ()));
		return pos.getY() >= lowestSource;
	}

	/**
	 * Gametests only: the wind mill computes its value as if it stood at {@code y}. The gametest
	 * structures sit near the ground, far below the height where a mill produces; the obstruction
	 * is still counted around the real block.
	 */
	public void setHeightForTest(int y) {
		testHeight = y;
	}

	/**
	 * Gametests only: the wind mill's rolls (given a bound, a value from 0 to bound − 1) come from
	 * {@code roll} instead of the random: the break roll of the rule and the count of iron ingots a
	 * broken mill drops. Set before the first tick.
	 */
	public void setRollForTest(IntUnaryOperator roll) {
		testRoll = roll;
	}

	private IntUnaryOperator windRoll(RandomSource random) {
		return testRoll != null ? testRoll : random::nextInt;
	}

	/** Where the wind mill stands: its height, the blocks around it, the level's weather. */
	private final class MillSite implements WindSite {
		/** The box counted for the obstruction: 4 blocks each way, 2 below to 4 above. */
		private static final int REACH = 4;
		private static final int BELOW = 2;
		private static final int ABOVE = 4;

		private final ServerLevel level;

		MillSite(ServerLevel level) {
			this.level = level;
		}

		@Override
		public int y() {
			return testHeight != null ? testHeight : worldPosition.getY();
		}

		@Override
		public int obstruction() {
			int count = -1;
			for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-REACH, -BELOW, -REACH), worldPosition.offset(REACH, ABOVE, REACH))) {
				if (!level.getBlockState(pos).isAir()) {
					count++;
				}
			}
			return count;
		}

		@Override
		public boolean thundering() {
			return level.isThundering();
		}

		@Override
		public boolean raining() {
			return level.isRaining();
		}
	}

	/** The wind mill breaks: the block becomes an empty fuel generator, same facing, and 0 to 4 iron ingots drop. */
	private void breakMill(ServerLevel level, IntUnaryOperator roll) {
		Direction facing = getBlockState().getValue(GeneratorBlock.FACING);
		level.setBlock(worldPosition, Ic2Generators.block(GeneratorKind.GENERATOR).defaultBlockState().setValue(GeneratorBlock.FACING, facing),
				Block.UPDATE_ALL);
		for (int ingots = roll.applyAsInt(MAX_BREAK_INGOTS + 1); ingots > 0; ingots--) {
			Block.popResource(level, worldPosition, new ItemStack(Items.IRON_INGOT));
		}
	}

	/**
	 * The furnace burn time of {@code stack} in ticks, 0 when it is no fuel: the item's
	 * {@code cooking_fuel} component, resolved in this block entity's loot context as the furnace
	 * resolves it.
	 */
	int burnTicks(ServerLevel level, ItemStack stack) {
		return ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime, getLootContext(level), 0);
	}

	/**
	 * The fuel slot as {@link FuelBurner} sees it. The burn time is the game's for every item, with
	 * no exception for scrap: the pack burns it ({@code enableBurningScrap} on).
	 */
	private final class BurnerSlot implements FuelSlot {
		@Override
		public boolean lavaBucket() {
			return neverBurnt(items.get(FUEL_SLOT));
		}

		@Override
		public int burnTime() {
			ItemStack stack = items.get(FUEL_SLOT);
			return stack.isEmpty() || !(level instanceof ServerLevel serverLevel) ? 0 : burnTicks(serverLevel, stack);
		}

		@Override
		public void consume() {
			ItemStack stack = items.get(FUEL_SLOT);
			ItemStackTemplate remainder = stack.getItem().getCraftingRemainder();
			stack.shrink(1);
			if (stack.isEmpty() && remainder != null) {
				items.set(FUEL_SLOT, remainder.create());
			}
		}
	}

	/** The one furnace fuel the fuel generator never takes. */
	private static boolean neverBurnt(ItemStack stack) {
		return stack.is(Items.LAVA_BUCKET);
	}

	/**
	 * The fuel slot of a tank (geothermal generator, water mill), for the generator's own fluid: a
	 * bucket of it becomes an empty bucket, a cell of it is consumed (the empty cell is not given
	 * back, as in 1.2.5). Any other item that gives exactly one bucket of the fluid counts as a cell:
	 * the rows of {@link LiquidContainers} that are no bucket are used up too, as in 1.2.5, and the rest leave what
	 * {@link FluidContainers#poured} says.
	 */
	private final class FluidSlot implements TankSlot {
		private final TankLiquid liquid;

		FluidSlot(TankLiquid liquid) {
			this.liquid = liquid;
		}

		@Override
		public Fill fill() {
			return liquid.fill(items.get(FUEL_SLOT));
		}

		@Override
		public void drain() {
			ItemStack stack = items.get(FUEL_SLOT);
			if (stack.is(liquid.bucket())) {
				items.set(FUEL_SLOT, new ItemStack(Items.BUCKET));
				return;
			}
			// the cell first: its own fluid storage would hand the empty cell back
			ItemStack left = stack.is(liquid.cell()) ? null : liquid.poured(stack);
			if (left != null) {
				items.set(FUEL_SLOT, left);
			} else {
				stack.shrink(1);
			}
		}
	}

	/** The liquid of a tank's fuel slot, with its bucket and its cell. */
	private record TankLiquid(Fluid fluid, Item bucket, Item cell) {
		/** The liquid {@code kind} takes in its fuel slot; null for the kinds with no tank. */
		static @Nullable TankLiquid of(GeneratorKind kind) {
			return switch (kind) {
				case GEOTHERMAL -> new TankLiquid(Fluids.LAVA, Items.LAVA_BUCKET, Ic2Materials.LAVA_CELL);
				case WATER_MILL -> new TankLiquid(Fluids.WATER, Items.WATER_BUCKET, Ic2Materials.WATER_CELL);
				case GENERATOR, SOLAR_PANEL, WIND_MILL -> null;
			};
		}

		/** What {@code stack} is for the tank. */
		TankSlot.Fill fill(ItemStack stack) {
			if (stack.is(bucket)) {
				return TankSlot.Fill.BUCKET;
			}
			return stack.is(cell) || poured(stack) != null ? TankSlot.Fill.CELL : TankSlot.Fill.NONE;
		}

		/**
		 * What the slot holds after one other container of {@code stack} gave a bucket of the fluid, or
		 * null when it cannot. The rows of {@link LiquidContainers} that are no bucket (cans, capsules,
		 * cells) leave nothing, though their own fluid storage would hand the empty one back.
		 */
		@Nullable ItemStack poured(ItemStack stack) {
			ItemStack left = FluidContainers.poured(stack, fluid, FluidConstants.BUCKET);
			LiquidContainers.Row row = left == null ? null
					: LiquidContainers.byFilled(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
			return row == null || row.bucket() ? left : stack.copyWithCount(stack.getCount() - 1);
		}
	}

	/**
	 * What a slot of {@code kind} takes: an electric item of tier 1 in the charge slot, in the fuel slot
	 * only what the generator uses (the plain 1.2.5 slot took anything): furnace fuel but the lava
	 * bucket, or a container of the tank's liquid. How long a fuel burns is known only on the server:
	 * {@link #canPlaceItem} asks that too.
	 */
	public static boolean acceptsInSlot(GeneratorKind kind, int slot, ItemStack stack) {
		if (slot == CHARGE_SLOT) {
			return stack.getItem() instanceof ElectricItem item && item.spec().tier() <= ITEM_TIER;
		}
		if (slot != FUEL_SLOT) {
			return false;
		}
		if (kind == GeneratorKind.GENERATOR) {
			return !neverBurnt(stack) && stack.has(DataComponents.COOKING_FUEL);
		}
		TankLiquid liquid = TankLiquid.of(kind);
		return liquid != null && liquid.fill(stack) != TankSlot.Fill.NONE;
	}

	/** {@link #acceptsInSlot}, and a fuel must burn long enough to give the generator at least one tick. */
	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		if (!acceptsInSlot(kind, slot, stack)) {
			return false;
		}
		return slot != FUEL_SLOT || kind != GeneratorKind.GENERATOR || !(level instanceof ServerLevel serverLevel)
				|| burnTicks(serverLevel, stack) >= FuelBurner.BURN_DIVISOR;
	}

	/** Hoppers reach the fuel slot through the bottom face and the charge slot through the other five. */
	@Override
	public int[] getSlotsForFace(Direction side) {
		return side == Direction.DOWN && items.size() > FUEL_SLOT ? LOWER : UPPER;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return true;
	}

	@Override
	public boolean stillValid(Player player) {
		return level != null && level.getBlockEntity(worldPosition) == this
				&& player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= MAX_USE_DISTANCE_SQR;
	}

	@Override
	public int getContainerSize() {
		return items.size();
	}

	@Override
	protected Component getDefaultName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return GeneratorMenu.server(containerId, inventory, this);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(slotCount(kind), ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		buffer.setStored(input.getIntOr(STORAGE_TAG, 0));
		loadedFuel = input.getIntOr(FUEL_TAG, 0);
		if (rule != null) {
			setRuleFuel(rule, loadedFuel);
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt(FUEL_TAG, fuel());
		output.putInt(STORAGE_TAG, buffer.stored());
	}
}
