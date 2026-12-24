package com.goodoldtimes.buildcraft;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.energy.CombustionEngineRule;
import com.goodoldtimes.buildcraft.energy.EnergyStage;
import com.goodoldtimes.buildcraft.energy.EngineFuel;
import com.goodoldtimes.buildcraft.energy.EngineRule;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.energy.SteamEngineRule;
import com.goodoldtimes.core.FluidContainers;
import com.goodoldtimes.forestry.ForestryFluids;
import com.goodoldtimes.forestry.factory.LiquidContainers;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

/**
 * An engine in the world: carries the rule of its {@link EngineKind} and ties it to the level (the
 * redstone signal, the world time, the receiver in front, the explosion). The rule decides; this
 * class only feeds it and saves it.
 * <p>
 * One slot, for every kind: the fuel of the steam engine, open to automation on every face; the
 * filled container of the combustion engine, closed to it; unused by the redstone engine. It takes
 * only what the engine uses ({@link #accepts}). Its content spills when the block goes.
 * <p>
 * Saves {@code energy}, {@code progress} and {@code mj} (the store that takes MJ from other
 * engines), the slot in the vanilla container form and, for the steam engine, {@code burnTime} and
 * {@code totalBurnTime}; for the combustion engine, {@code fuel} (the fuel kind's name, absent while
 * no kind was ever filled), {@code fuelQty}, {@code coolantQty}, {@code heat},
 * {@code penaltyCooling} and {@code burnTime}. The combustion engine also takes fluids on every face
 * but its front ({@link #fluidStorage}). The client gets the stage, the stroke, the piston speed and the burning look in the
 * update tag when a stroke starts and every {@link #SYNC_PERIOD} ticks; between two, it moves the
 * stroke on by itself.
 */
public class EngineBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	/** The one slot. */
	public static final int SLOT = 0;
	/** World ticks between two syncs when no stroke starts. */
	static final int SYNC_PERIOD = 20;
	private static final String ENERGY_TAG = "energy";
	private static final String PROGRESS_TAG = "progress";
	private static final String MJ_TAG = "mj";
	private static final String STAGE_TAG = "stage";
	private static final String STROKE_TAG = "strokePart";
	private static final String SPEED_TAG = "pistonSpeed";
	private static final String BURNING_TAG = "burning";
	private static final String BURN_TIME_TAG = "burnTime";
	private static final String TOTAL_BURN_TIME_TAG = "totalBurnTime";
	private static final String FUEL_TAG = "fuel";
	private static final String FUEL_QTY_TAG = "fuelQty";
	private static final String COOLANT_QTY_TAG = "coolantQty";
	private static final String HEAT_TAG = "heat";
	private static final String PENALTY_TAG = "penaltyCooling";
	/** Droplets in one unit of the combustion engine's tanks (1000 units to the bucket). */
	public static final long DROPLETS_PER_UNIT = FluidConstants.BUCKET / CombustionEngineRule.BUCKET;
	private static final int[] ALL_SLOTS = {SLOT};
	private static final int[] NO_SLOTS = {};

	private final EngineKind kind;
	private final EngineRule rule;
	private NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
	/** The combustion engine's tanks as a fluid storage; null for the other kinds. */
	private final @Nullable Tanks tanks;
	/** Client side: what the last sync said. */
	private EnergyStage syncedStage = EnergyStage.BLUE;
	private float syncedSpeed;
	private boolean syncedBurning;

	public EngineBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftEnergy.BLOCK_ENTITY, pos, state);
		this.kind = state.getBlock() instanceof EngineBlock block ? block.kind() : EngineKind.REDSTONE;
		this.rule = kind.createRule(this);
		rule.setFacing(MjSides.of(state.getValue(EngineBlock.FACING)));
		this.tanks = rule instanceof CombustionEngineRule combustion ? new Tanks(combustion) : null;
	}

	public EngineKind kind() {
		return kind;
	}

	/** The rule of the engine's kind (gametests read and push it). */
	public EngineRule rule() {
		return rule;
	}

	private boolean client() {
		return level != null && level.isClientSide();
	}

	/** The colour of the engine: the rule's on the server, the last synced one on the client. */
	public EnergyStage stage() {
		return client() ? syncedStage : rule.stage();
	}

	/** Where the piston is in its stroke, 0 to 1. */
	public float progress() {
		return rule.progress();
	}

	/** Whether the engine looks lit: the rule's on the server, the last synced one on the client. */
	public boolean burning() {
		return client() ? syncedBurning : rule.burning();
	}

	/** Server ticker: one tick of the rule with the level's signal, time and receiver in front. */
	@SuppressWarnings("deprecation")
	public static void serverTick(Level level, BlockPos pos, BlockState state, EngineBlockEntity engine) {
		if (engine.getBlockState() != state) {
			// turned inside its own placement: the chunk handed the block entity the state from before the turn
			engine.setBlockState(state);
		}
		Direction facing = state.getValue(EngineBlock.FACING);
		MjReceiver front = BuildCraftEnergy.MJ.find(level, pos.relative(facing), null);
		int savedBefore = engine.savedState();
		boolean started = engine.rule.tick(level.hasNeighborSignal(pos), level.getGameTime(), front);
		if (engine.isRemoved()) {
			// it blew up
			return;
		}
		if (engine.savedState() != savedBefore) {
			engine.setChanged();
		}
		if (started || level.getGameTime() % SYNC_PERIOD == 0) {
			level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
		}
	}

	/** Client ticker: the stroke goes on at the synced speed and stops past the end. */
	public static void clientTick(Level level, BlockPos pos, BlockState state, EngineBlockEntity engine) {
		EngineRule rule = engine.rule;
		if (rule.strokePart() != EngineRule.IDLE) {
			rule.setProgress(rule.progress() + engine.syncedSpeed);
			if (rule.progress() > 1.0F) {
				rule.setStrokePart(EngineRule.IDLE);
			}
		}
	}

	/** The rule's explosion: at the block's centre, the range as power, breaking blocks (the engine with them). */
	void explode(int range) {
		if (level instanceof ServerLevel serverLevel) {
			serverLevel.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, range,
					Level.ExplosionInteraction.BLOCK);
		}
	}

	/** A digest of what is saved besides the slot, to mark the block changed only when it moved. */
	private int savedState() {
		int state = Objects.hash(rule.energy(), rule.progress(), rule.buffer().stored());
		if (rule instanceof SteamEngineRule steam) {
			state = Objects.hash(state, steam.burnTime(), steam.totalBurnTime());
		} else if (rule instanceof CombustionEngineRule combustion) {
			state = Objects.hash(state, combustion.fuel(), combustion.fuelQty(), combustion.coolantQty(), combustion.heat(),
					combustion.penaltyCooling(), combustion.burnTime());
		}
		return state;
	}

	/**
	 * The steam rule's fuel: the furnace burn ticks of the slot's item (its {@code cooking_fuel}
	 * component, resolved as the furnace does), and that item consumed; the last item of a stack
	 * leaves its crafting remainder (a lava bucket leaves the empty bucket). 0, and nothing taken,
	 * when the item is no fuel.
	 */
	int takeFuel() {
		ItemStack stack = items.get(SLOT);
		if (stack.isEmpty() || !(level instanceof ServerLevel serverLevel)) {
			return 0;
		}
		int ticks = burnTicks(serverLevel, stack);
		if (ticks <= 0) {
			return 0;
		}
		consumeOne();
		return ticks;
	}

	/** The furnace burn ticks of {@code stack}, 0 when it is no fuel. */
	private int burnTicks(ServerLevel serverLevel, ItemStack stack) {
		return ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime, getLootContext(serverLevel), 0);
	}

	/**
	 * Whether {@code slot} takes {@code stack}, by hand or by automation: in the steam engine what
	 * {@link #takeFuel} would burn, in the combustion engine a container {@link #tryBucket} would
	 * empty; the redstone engine uses no item.
	 */
	boolean accepts(int slot, ItemStack stack) {
		if (slot == SLOT && kind == EngineKind.STEAM && level instanceof ServerLevel serverLevel) {
			return !stack.isEmpty() && burnTicks(serverLevel, stack) > 0;
		}
		return slot == SLOT && looksAccepted(kind, stack);
	}

	/**
	 * The answer of {@link #accepts} as the client's screen can give it, with no engine at hand: a
	 * burn time is only resolved on the server, so here any item with one is a fuel.
	 */
	static boolean looksAccepted(EngineKind kind, ItemStack stack) {
		return switch (kind) {
			case STEAM -> stack.has(DataComponents.COOKING_FUEL);
			case COMBUSTION -> pouredFluid(stack) != Fluids.EMPTY;
			default -> false;
		};
	}

	/** One item of the slot used: the last of a stack becomes its crafting remainder, if any. */
	private void consumeOne() {
		ItemStack stack = items.get(SLOT);
		ItemStackTemplate remainder = stack.getItem().getCraftingRemainder();
		if (stack.getCount() == 1 && remainder != null) {
			items.set(SLOT, remainder.create());
		} else {
			stack.shrink(1);
		}
		setChanged();
	}

	/**
	 * The combustion rule's container step, every tick: one bucket out of the container in the slot,
	 * of a fuel to the fuel tank or of water to the coolant tank, only when the tank takes all of it.
	 * A bucket leaves the empty bucket, a can or a capsule nothing ({@link #afterPouring}).
	 */
	void tryBucket(CombustionEngineRule combustion) {
		ItemStack stack = items.get(SLOT);
		Fluid poured = pouredFluid(stack);
		ItemStack left = poured == Fluids.EMPTY ? null : afterPouring(stack, poured);
		if (left == null) {
			return;
		}
		if (poured == Fluids.WATER) {
			if (combustion.fillCoolant(CombustionEngineRule.BUCKET, false) == CombustionEngineRule.BUCKET) {
				combustion.fillCoolant(CombustionEngineRule.BUCKET, true);
				setItem(SLOT, left);
			}
			return;
		}
		EngineFuel fuel = fuelOf(poured);
		if (fuel != null && combustion.fillFuel(fuel, CombustionEngineRule.BUCKET, false) == CombustionEngineRule.BUCKET) {
			combustion.fillFuel(fuel, CombustionEngineRule.BUCKET, true);
			setItem(SLOT, left);
		}
	}

	/**
	 * The liquid the combustion engine takes from a container of any mod, one bucket at a time: water
	 * or a fuel, or {@link Fluids#EMPTY} when the item holds none of them or cannot give exactly one
	 * bucket (a bottle of water).
	 */
	private static Fluid pouredFluid(ItemStack stack) {
		FluidContainers.Held held = FluidContainers.held(stack);
		if (held == null || held.fluid() != Fluids.WATER && fuelOf(held.fluid()) == null
				|| FluidContainers.drained(stack, held.fluid(), FluidConstants.BUCKET) == null) {
			return Fluids.EMPTY;
		}
		return held.fluid();
	}

	/**
	 * What the slot holds after one container of {@code stack} gave a bucket of {@code fluid}, or null
	 * when it cannot. Cans, capsules and cells, the rows of {@link LiquidContainers} that are no bucket, are
	 * used up, though their own fluid storage would hand the empty one back.
	 */
	private static @Nullable ItemStack afterPouring(ItemStack stack, Fluid fluid) {
		LiquidContainers.Row row = LiquidContainers.byFilled(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
		if (row != null && !row.bucket()) {
			return stack.getCount() == 1 ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - 1);
		}
		return FluidContainers.poured(stack, fluid, FluidConstants.BUCKET);
	}

	/**
	 * The fluid storage of the face {@code side} (null = no particular face): the combustion
	 * engine's tanks on every face but the one it points to; nothing for the other kinds.
	 */
	public @Nullable Storage<FluidVariant> fluidStorage(@Nullable Direction side) {
		if (tanks == null || side == getBlockState().getValue(EngineBlock.FACING)) {
			return null;
		}
		return tanks;
	}

	/** The fuel kind the combustion engine burns this fluid as, or null when it is no fuel. */
	private static @Nullable EngineFuel fuelOf(Fluid fluid) {
		return fluid == Fluids.LAVA ? EngineFuel.LAVA
				: fluid == BuildCraftFluids.OIL ? EngineFuel.OIL
				: fluid == BuildCraftFluids.FUEL ? EngineFuel.FUEL
				: fluid == ForestryFluids.BIOFUEL ? EngineFuel.BIOFUEL
				: null;
	}

	/** What the combustion engine's tanks held, for a transaction to roll back to. */
	private record TankSnapshot(@Nullable EngineFuel fuel, int fuelQty, int coolantQty) {
	}

	/**
	 * The combustion engine's two tanks seen from outside: insert only. Water goes to the coolant
	 * tank; lava, oil, fuel and biofuel to the fuel tank under the rule's one-kind rule. Inserts are counted
	 * in whole units, rounded down.
	 */
	private final class Tanks extends SnapshotParticipant<TankSnapshot> implements InsertionOnlyStorage<FluidVariant> {
		private final CombustionEngineRule combustion;

		Tanks(CombustionEngineRule combustion) {
			this.combustion = combustion;
		}

		@Override
		public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			StoragePreconditions.notBlankNotNegative(resource, maxAmount);
			int units = (int) Math.min(maxAmount / DROPLETS_PER_UNIT, CombustionEngineRule.TANK);
			Fluid fluid = resource.getFluid();
			if (units <= 0) {
				return 0;
			}
			if (fluid == Fluids.WATER) {
				int accepted = combustion.fillCoolant(units, false);
				if (accepted > 0) {
					updateSnapshots(transaction);
					combustion.fillCoolant(accepted, true);
				}
				return accepted * DROPLETS_PER_UNIT;
			}
			EngineFuel fuel = fuelOf(fluid);
			if (fuel == null) {
				return 0;
			}
			int accepted = combustion.fillFuel(fuel, units, false);
			if (accepted > 0) {
				updateSnapshots(transaction);
				combustion.fillFuel(fuel, accepted, true);
			}
			return accepted * DROPLETS_PER_UNIT;
		}

		@Override
		protected TankSnapshot createSnapshot() {
			return new TankSnapshot(combustion.fuel(), combustion.fuelQty(), combustion.coolantQty());
		}

		@Override
		protected void readSnapshot(TankSnapshot snapshot) {
			combustion.setFuel(snapshot.fuel());
			combustion.setFuelQty(snapshot.fuelQty());
			combustion.setCoolantQty(snapshot.coolantQty());
		}

		@Override
		protected void onFinalCommit() {
			setChanged();
		}
	}

	/** The facing is a block state property: every change reaches the rule. */
	@Override
	@SuppressWarnings("deprecation")
	public void setBlockState(BlockState state) {
		super.setBlockState(state);
		rule.setFacing(MjSides.of(state.getValue(EngineBlock.FACING)));
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(1, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		rule.setEnergy(input.getIntOr(ENERGY_TAG, 0));
		rule.setProgress(input.getFloatOr(PROGRESS_TAG, 0.0F));
		rule.buffer().setStored(input.getFloatOr(MJ_TAG, 0.0F));
		rule.setFacing(MjSides.of(getBlockState().getValue(EngineBlock.FACING)));
		if (rule instanceof SteamEngineRule steam) {
			steam.setBurnTime(input.getIntOr(BURN_TIME_TAG, 0));
			steam.setTotalBurnTime(input.getIntOr(TOTAL_BURN_TIME_TAG, 0));
		} else if (rule instanceof CombustionEngineRule combustion) {
			combustion.setFuel(input.getString(FUEL_TAG).map(EngineBlockEntity::fuelNamed).orElse(null));
			combustion.setFuelQty(input.getIntOr(FUEL_QTY_TAG, 0));
			combustion.setCoolantQty(input.getIntOr(COOLANT_QTY_TAG, 0));
			combustion.setHeat(input.getIntOr(HEAT_TAG, 0));
			combustion.setPenaltyCooling(input.getIntOr(PENALTY_TAG, 0));
			combustion.setBurnTime(input.getIntOr(BURN_TIME_TAG, 0));
		}
		// only in the update tag
		rule.setStrokePart(input.getIntOr(STROKE_TAG, EngineRule.IDLE));
		syncedStage = input.getString(STAGE_TAG).map(EngineBlockEntity::stageNamed).orElse(EnergyStage.BLUE);
		syncedSpeed = input.getFloatOr(SPEED_TAG, 0.0F);
		syncedBurning = input.getBooleanOr(BURNING_TAG, false);
	}

	private static @Nullable EngineFuel fuelNamed(String name) {
		for (EngineFuel fuel : EngineFuel.values()) {
			if (fuel.name().equals(name)) {
				return fuel;
			}
		}
		return null;
	}

	private static EnergyStage stageNamed(String name) {
		for (EnergyStage stage : EnergyStage.values()) {
			if (stage.name().equals(name)) {
				return stage;
			}
		}
		return EnergyStage.BLUE;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(ENERGY_TAG, rule.energy());
		output.putFloat(PROGRESS_TAG, rule.progress());
		output.putFloat(MJ_TAG, rule.buffer().stored());
		ContainerHelper.saveAllItems(output, items);
		if (rule instanceof SteamEngineRule steam) {
			output.putInt(BURN_TIME_TAG, steam.burnTime());
			output.putInt(TOTAL_BURN_TIME_TAG, steam.totalBurnTime());
		} else if (rule instanceof CombustionEngineRule combustion) {
			if (combustion.fuel() != null) {
				output.putString(FUEL_TAG, combustion.fuel().name());
			}
			output.putInt(FUEL_QTY_TAG, combustion.fuelQty());
			output.putInt(COOLANT_QTY_TAG, combustion.coolantQty());
			output.putInt(HEAT_TAG, combustion.heat());
			output.putInt(PENALTY_TAG, combustion.penaltyCooling());
			output.putInt(BURN_TIME_TAG, combustion.burnTime());
		}
	}

	/** The steam engine's slot takes and gives on every face; the other kinds expose none. */
	@Override
	public int[] getSlotsForFace(Direction side) {
		return kind == EngineKind.STEAM ? ALL_SLOTS : NO_SLOTS;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return accepts(slot, stack);
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return kind == EngineKind.STEAM && accepts(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return kind == EngineKind.STEAM;
	}

	@Override
	public int getContainerSize() {
		return items.size();
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	/** {@code container.good-old-times.<kind>}. */
	@Override
	protected Component getDefaultName() {
		return Component.translatable("container." + GoodOldTimes.MOD_ID + "." + kind.id());
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return EngineMenu.server(containerId, inventory, this);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			output.putString(STAGE_TAG, rule.stage().name());
			output.putFloat(PROGRESS_TAG, rule.progress());
			output.putInt(STROKE_TAG, rule.strokePart());
			output.putFloat(SPEED_TAG, rule.pistonSpeed());
			output.putBoolean(BURNING_TAG, rule.burning());
			return output.buildResult();
		}
	}
}
