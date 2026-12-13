package com.goodoldtimes.ic2;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSource;
import com.goodoldtimes.ic2.reactor.ReactorGrid;
import com.goodoldtimes.ic2.reactor.ReactorHeat;
import com.goodoldtimes.ic2.reactor.ReactorPart;
import com.goodoldtimes.ic2.reactor.ReactorRule;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The world side of a nuclear reactor ({@code docs/modpack/industrialcraft-2-reator.md}): its 54
 * slots are the 9 × 6 grid (slot = column + 9 × row), the {@link ReactorRule} keeps the hull heat
 * and the output. A source of the EU network on every face, a sink on none; it sends its output
 * every game tick and runs a reactor tick every {@link ReactorRule#TICK_PERIOD} game ticks, at a
 * phase drawn per block. Saves {@code heat}, {@code output} and the slots in the vanilla container
 * form.
 * <p>
 * The heat effects a reactor tick returns ({@link ReactorHeat#effects}) are applied to the blocks
 * and living things around, as the spec's "Calor do casco" describes.
 */
public class ReactorBlockEntity extends BaseContainerBlockEntity implements EuSource, WorldlyContainer, ExtendedMenuProvider<Integer> {
	public static final int SLOTS = ReactorGrid.CELLS;
	private static final String HEAT_TAG = "heat";
	private static final String OUTPUT_TAG = "output";
	/** The 1.2.5 rule: the screen stays open while the player is within 8 blocks of the block's centre. */
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;
	/** The reactor works only while the blocks this far around it are loaded. */
	private static final int LOADED_RADIUS = 2;
	/** Thrown-out items land at a random spot of the middle 70 % of the block, each way. */
	private static final float EJECT_SPREAD = 0.7F;
	/** Game ticks before a thrown-out item can be picked up. */
	private static final int EJECT_PICKUP_DELAY = 10;
	private static final int[] ALL_SLOTS = IntStream.range(0, SLOTS).toArray();
	/** The chambers send what the reactor could not, in this order: above, below, then east, west, south, north. */
	private static final Direction[] CHAMBER_SEND = {Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST, Direction.SOUTH,
			Direction.NORTH};
	/** Damage of the radiation effect to each living thing near. */
	private static final float RADIATION_DAMAGE = 1.0F;
	/** Share of the blocks a meltdown destroys that drop their items. */
	private static final float MELTDOWN_DROP_RATE = 0.01F;
	/**
	 * What a melted block becomes: the falling lava of level 15, which 1.2.5 placed as flowing lava
	 * with metadata 15. With no source feeding it, it runs down and dries up.
	 */
	private static final BlockState MELTED = Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 15);

	private final ReactorRule rule = new ReactorRule(new Random());
	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
	/** Counts game ticks; a reactor tick runs when it is a multiple of the period. Drawn on the first tick, not saved. */
	private int ticker = -1;

	public ReactorBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Reactor.REACTOR_BLOCK_ENTITY, pos, state);
	}

	/** Hull heat. */
	public int heat() {
		return rule.heat();
	}

	public void setHeat(int heat) {
		rule.setHeat(heat);
	}

	/** EU per game tick the last reactor tick produced, sent out every game tick. */
	public int output() {
		return rule.output();
	}

	/** Columns in use: 3 plus the reactor chambers on the six faces; 9 outside a level. */
	public int size() {
		if (level == null) {
			return ReactorRule.MAX_SIZE;
		}
		return ReactorRule.MIN_SIZE + chambers();
	}

	/** The reactor chambers on the six faces. */
	private int chambers() {
		int chambers = 0;
		for (Direction face : Direction.values()) {
			if (chamberAt(face) != null) {
				chambers++;
			}
		}
		return chambers;
	}

	private @Nullable ReactorChamberBlockEntity chamberAt(Direction face) {
		return level != null && level.getBlockEntity(worldPosition.relative(face)) instanceof ReactorChamberBlockEntity chamber ? chamber : null;
	}

	@Override
	public boolean emitsTo(EuSide side, EuNode receiver) {
		return true;
	}

	@Override
	public boolean acceptsFrom(EuSide side, EuNode emitter) {
		return false;
	}

	@Override
	public int maxOutput() {
		return ReactorRule.MAX_OUTPUT;
	}

	/** Server ticker: the output goes out every tick; a reactor tick runs once per period. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, ReactorBlockEntity reactor) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		if (reactor.ticker < 0) {
			reactor.ticker = serverLevel.getRandom().nextInt(ReactorRule.TICK_PERIOD);
		}
		reactor.sendEnergy(serverLevel, reactor.rule.output());
		if (reactor.ticker++ % ReactorRule.TICK_PERIOD == 0) {
			reactor.reactorTick(serverLevel);
		}
	}

	/**
	 * Sends {@code amount} EU into the network from the reactor; what no sink took goes on to the
	 * chambers in {@link #CHAMBER_SEND} order, each sending from its own place. What is left is lost.
	 */
	private void sendEnergy(ServerLevel level, int amount) {
		if (amount <= 0) {
			return;
		}
		int left = Ic2Energy.network(level).emit(Ic2Energy.euPos(worldPosition), amount);
		for (Direction face : CHAMBER_SEND) {
			if (left <= 0) {
				return;
			}
			ReactorChamberBlockEntity chamber = chamberAt(face);
			if (chamber != null) {
				left = chamber.sendEnergy(level, left);
			}
		}
	}

	/**
	 * One reactor tick: with the area around unloaded, only the output drops to 0. Otherwise what is
	 * no reactor part is thrown out, the grid is read from the slots, the rule ticks (producing
	 * while no redstone signal reaches the block), the grid is written back, and the parts the rule
	 * took out of columns beyond the size are thrown out.
	 */
	private void reactorTick(ServerLevel level) {
		int heatBefore = rule.heat();
		int outputBefore = rule.output();
		if (!level.hasChunksAt(worldPosition.offset(-LOADED_RADIUS, -LOADED_RADIUS, -LOADED_RADIUS),
				worldPosition.offset(LOADED_RADIUS, LOADED_RADIUS, LOADED_RADIUS))) {
			rule.setOutput(0);
		} else {
			rule.setSize(size());
			Map<ReactorGrid.Cell, ItemStack> origin = readGrid(level);
			ReactorRule.Tick tick = rule.tick(outsideCooling(level), !level.hasNeighborSignal(worldPosition));
			writeGrid(origin);
			for (ReactorGrid.Cell cell : tick.thrownOut()) {
				eject(level, stackOf(cell, origin.get(cell)));
			}
			if (tick.effects().contains(ReactorHeat.Effect.EXPLODE)) {
				meltdown(level);
				return;
			}
			applyHeatEffects(level, tick.effects());
			MachineBlock.setActive(level, worldPosition, rule.active());
			setChanged();
		}
		ReactorBlock.setOutputLevel(level, worldPosition, rule.output());
		if (rule.heat() != heatBefore || rule.output() != outputBefore) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/**
	 * Throws out every stack that is no reactor part, then fills the rule's grid from the slots.
	 *
	 * @return the stack each cell was read from, to keep its components when it is written back
	 */
	private Map<ReactorGrid.Cell, ItemStack> readGrid(ServerLevel level) {
		Map<ReactorGrid.Cell, ItemStack> origin = new IdentityHashMap<>();
		ReactorGrid grid = rule.grid();
		for (int slot = 0; slot < SLOTS; slot++) {
			ItemStack stack = items.get(slot);
			ReactorPart part = Ic2Reactor.partOf(stack);
			if (part == null && !stack.isEmpty()) {
				eject(level, stack);
				items.set(slot, ItemStack.EMPTY);
			}
			ReactorGrid.Cell cell = null;
			if (part != null) {
				cell = new ReactorGrid.Cell(part, part.wears() ? stack.getDamageValue() : 0, stack.getCount());
				origin.put(cell, stack);
			}
			grid.set(slot % ReactorGrid.COLUMNS, slot / ReactorGrid.COLUMNS, cell);
		}
		return origin;
	}

	private void writeGrid(Map<ReactorGrid.Cell, ItemStack> origin) {
		ReactorGrid grid = rule.grid();
		for (int slot = 0; slot < SLOTS; slot++) {
			ReactorGrid.Cell cell = grid.get(slot % ReactorGrid.COLUMNS, slot / ReactorGrid.COLUMNS);
			items.set(slot, cell == null ? ItemStack.EMPTY : stackOf(cell, origin.get(cell)));
		}
	}

	/**
	 * The stack of a cell: a copy of the stack it was read from while the part is the same item
	 * (a bucket that turned empty, a uranium cell that turned near-depleted is a new stack), with
	 * the cell's count and, for a part that wears, its damage. Empty when the cell has no item left.
	 */
	private static ItemStack stackOf(ReactorGrid.Cell cell, @Nullable ItemStack from) {
		if (cell.count() <= 0) {
			return ItemStack.EMPTY;
		}
		Item item = Ic2Reactor.itemOf(cell.part());
		ItemStack stack = from != null && from.is(item) ? from.copyWithCount(cell.count()) : new ItemStack(item, cell.count());
		if (cell.part().wears() && stack.isDamageableItem()) {
			// The item keeps no damage below 0; at 0 or below a part behaves the same in every rule.
			stack.setDamageValue(cell.damage());
		}
		return stack;
	}

	/** Drops {@code stack} at a random spot inside the block; it cannot be picked up for a moment. */
	private void eject(ServerLevel level, ItemStack stack) {
		if (stack.isEmpty()) {
			return;
		}
		double margin = (1.0F - EJECT_SPREAD) * 0.5;
		double x = worldPosition.getX() + level.getRandom().nextFloat() * EJECT_SPREAD + margin;
		double y = worldPosition.getY() + level.getRandom().nextFloat() * EJECT_SPREAD + margin;
		double z = worldPosition.getZ() + level.getRandom().nextFloat() * EJECT_SPREAD + margin;
		ItemEntity entity = new ItemEntity(level, x, y, z, stack);
		entity.setPickUpDelay(EJECT_PICKUP_DELAY);
		level.addFreshEntity(entity);
	}

	/**
	 * Power of the meltdown of a reactor whose grid is {@code grid}: {@link ReactorHeat#explosionPower}
	 * of its uranium cells and platings, capped at {@link ReactorHeat#EXPLOSION_CAP}. The whole grid
	 * counts: a reactor tick has already thrown out what lay beyond the size.
	 */
	public static float meltdownPower(ReactorGrid grid) {
		int cells = 0;
		int platings = 0;
		for (int y = 0; y < ReactorGrid.ROWS; y++) {
			for (int x = 0; x < ReactorGrid.COLUMNS; x++) {
				if (grid.is(x, y, ReactorPart.URANIUM_CELL)) {
					cells++;
				} else if (grid.is(x, y, ReactorPart.REACTOR_PLATING)) {
					platings++;
				}
			}
		}
		return ReactorHeat.explosionPower(cells, platings, ReactorHeat.EXPLOSION_CAP);
	}

	/**
	 * The hull reached its maximum heat: the reactor block goes (its slots drop as items) and an
	 * explosion of {@link #meltdownPower} with the nuke's damage takes its place, at the block's
	 * corner as in 1.2.5.
	 */
	private void meltdown(ServerLevel level) {
		float power = meltdownPower(rule.grid());
		BlockPos at = worldPosition;
		level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		Ic2Explosives.explode(level, at.getX(), at.getY(), at.getZ(), power, MELTDOWN_DROP_RATE, Ic2Explosives.NUKE, null);
	}

	/**
	 * The effects below the explosion, in the order of 1.2.5: fire, radiation, evaporation, burn.
	 * Each block effect draws its own block within {@link ReactorHeat#EFFECT_RADIUS}.
	 */
	private void applyHeatEffects(ServerLevel level, Set<ReactorHeat.Effect> effects) {
		if (effects.contains(ReactorHeat.Effect.FIRE)) {
			BlockPos pos = randomPosAround(level);
			if (pos != null) {
				BlockState state = level.getBlockState(pos);
				if (!state.is(Blocks.BEDROCK)) {
					level.setBlock(pos, meltsToLava(level, pos, state) ? MELTED : Blocks.FIRE.defaultBlockState(), Block.UPDATE_ALL);
				}
			}
		}
		if (effects.contains(ReactorHeat.Effect.RADIATION)) {
			DamageSource radiation = level.damageSources().source(Ic2Reactor.RADIATION);
			for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(worldPosition).inflate(ReactorHeat.RADIATION_RADIUS))) {
				entity.hurtServer(level, radiation, RADIATION_DAMAGE);
			}
		}
		if (effects.contains(ReactorHeat.Effect.EVAPORATE)) {
			BlockPos pos = randomPosAround(level);
			if (pos != null && level.getBlockState(pos).is(Blocks.WATER)) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
		}
		if (effects.contains(ReactorHeat.Effect.BURN)) {
			BlockPos pos = randomPosAround(level);
			if (pos != null && burns(level.getBlockState(pos))) {
				level.setBlock(pos, Blocks.FIRE.defaultBlockState(), Block.UPDATE_ALL);
			}
		}
	}

	/** A block drawn in the cube of radius {@link ReactorHeat#EFFECT_RADIUS} around the reactor; null when the draw is the reactor. */
	private @Nullable BlockPos randomPosAround(ServerLevel level) {
		int span = 2 * ReactorHeat.EFFECT_RADIUS + 1;
		int dx = level.getRandom().nextInt(span) - ReactorHeat.EFFECT_RADIUS;
		int dy = level.getRandom().nextInt(span) - ReactorHeat.EFFECT_RADIUS;
		int dz = level.getRandom().nextInt(span) - ReactorHeat.EFFECT_RADIUS;
		return dx == 0 && dy == 0 && dz == 0 ? null : worldPosition.offset(dx, dy, dz);
	}

	/** The 1.2.5 wood, leaves and wool materials: the wood one is the bass under a note block. */
	private static boolean burns(BlockState state) {
		return state.instrument() == NoteBlockInstrument.BASS || state.is(BlockTags.LEAVES) || state.is(BlockTags.WOOL);
	}

	/**
	 * The 1.2.5 stone, iron, lava, dirt and clay materials: the bass drum under a note block (stone),
	 * the metal map colour and the gold and diamond blocks (iron), lava, the dirt tag but grass and
	 * mycelium, plus farmland (dirt), and clay.
	 */
	private static boolean meltsToLava(ServerLevel level, BlockPos pos, BlockState state) {
		return state.instrument() == NoteBlockInstrument.BASEDRUM
				|| state.getMapColor(level, pos) == MapColor.METAL || state.is(Blocks.GOLD_BLOCK) || state.is(Blocks.DIAMOND_BLOCK)
				|| state.getFluidState().is(FluidTags.LAVA)
				|| state.is(BlockTags.DIRT) && !state.is(Blocks.GRASS_BLOCK) && !state.is(Blocks.MYCELIUM) || state.is(Blocks.FARMLAND)
				|| state.is(Blocks.CLAY);
	}

	/** {@link ReactorHeat#outsideCooling} from the 27 blocks of the 3 × 3 × 3 centred on the reactor. */
	private int outsideCooling(ServerLevel level) {
		int chambers = 0;
		int water = 0;
		int air = 0;
		int fire = 0;
		int lava = 0;
		for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-1, -1, -1), worldPosition.offset(1, 1, 1))) {
			BlockState state = level.getBlockState(pos);
			FluidState fluid = state.getFluidState();
			if (isChamber(state)) {
				chambers++;
			}
			if (fluid.is(FluidTags.WATER)) {
				water++;
			}
			if (state.isAir()) {
				air++;
			}
			if (state.is(Blocks.FIRE)) {
				fire++;
			}
			if (fluid.is(FluidTags.LAVA)) {
				lava++;
			}
		}
		return ReactorHeat.outsideCooling(chambers, water, air, fire, lava);
	}

	private static boolean isChamber(BlockState state) {
		return state.is(Ic2Reactor.REACTOR_CHAMBER);
	}

	/**
	 * The slot a container access reaches: a slot in a column at or beyond the size stands for the
	 * slot of the same row in the last column in use.
	 */
	private int inSize(int slot) {
		int size = size();
		int column = slot % ReactorGrid.COLUMNS;
		return column < size ? slot : slot - column + size - 1;
	}

	@Override
	public ItemStack getItem(int slot) {
		return super.getItem(inSize(slot));
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		super.setItem(inSize(slot), stack);
	}

	@Override
	public ItemStack removeItem(int slot, int amount) {
		return super.removeItem(inSize(slot), amount);
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		return super.removeItemNoUpdate(inSize(slot));
	}

	/** Only reactor parts go in, through {@link Ic2Reactor#partOf}. */
	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return Ic2Reactor.partOf(stack) != null;
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return ALL_SLOTS;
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
		return SLOTS;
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
		return ReactorMenu.server(containerId, inventory, this);
	}

	/** The screen is laid out by the size the reactor has when it opens. */
	@Override
	public Integer getScreenOpeningData(ServerPlayer player) {
		return size();
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		rule.setHeat(input.getIntOr(HEAT_TAG, 0));
		rule.setOutput(input.getIntOr(OUTPUT_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt(HEAT_TAG, rule.heat());
		output.putInt(OUTPUT_TAG, rule.output());
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** The client sees the heat (for the smoke and flames) and the output, not the slots. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			output.putInt(HEAT_TAG, rule.heat());
			output.putInt(OUTPUT_TAG, rule.output());
			return output.buildResult();
		}
	}
}
