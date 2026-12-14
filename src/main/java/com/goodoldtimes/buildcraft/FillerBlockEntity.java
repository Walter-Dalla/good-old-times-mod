package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.builders.Box;
import com.goodoldtimes.buildcraft.builders.FillerCells;
import com.goodoldtimes.buildcraft.builders.FillerPattern;
import com.goodoldtimes.buildcraft.builders.FillerRecipes;
import com.goodoldtimes.buildcraft.builders.FillerRule;
import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.gate.GateMachine;
import com.goodoldtimes.buildcraft.gate.Statements;

import net.fabricmc.fabric.api.entity.FakePlayer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The filler of BuildCraft Builders 3.1.5 in the world, {@code good-old-times:filler}
 * ({@code docs/modpack/buildcraft-preenchedor.md}): 36 saved slots, the pattern grid (0 to 8) and the
 * materials (9 to 35, the only ones pipes and hoppers reach), an MJ store, and the box it takes from
 * the area provider beside it on its first tick. The work is {@link FillerRule}'s; this class is the
 * world it works on ({@link FillerCells}) and the gate machine it is (on, off and loop set its mode).
 */
public class FillerBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, GateMachine {
	/** The saved box, corners inclusive, x y z min then max; absent while the filler has none. */
	static final String BOX_TAG = "box";
	static final String DONE_TAG = "done";
	/** The gate mode, by its {@link FillerRule.Mode} name. */
	static final String MODE_TAG = "mode";
	/** Client: the pattern number, 0 for none. */
	static final String PATTERN_TAG = "pattern";
	/** The height the flattener clears up to, the original's number whatever the world top. */
	public static final int FLATTEN_TOP = 128;
	private static final int[] MATERIAL_SLOTS = IntStream.range(FillerRule.FIRST_MATERIAL_SLOT, FillerRule.SLOTS).toArray();

	private NonNullList<ItemStack> items = NonNullList.withSize(FillerRule.SLOTS, ItemStack.EMPTY);
	private final FillerRule rule = new FillerRule();
	private final MjBuffer buffer = FillerRule.newBuffer();
	private final FillerRule.Store store = FillerRule.store(buffer);
	private final MjReceiver receiver = FactoryMachine.receiver(buffer, rule::powerRequest);
	private @Nullable Box box;
	private boolean initialized;
	/** The world time of the last work the store itself started, as the original's latency tracker. */
	private long workMark;
	/** The material slot the next place takes from, -1 for none. */
	private int heldSlot = -1;
	/** The state last sent to the client: pattern number and done; on the client, what it read. */
	private int syncedPattern;
	private boolean syncedDone = true;
	private @Nullable Box syncedBox;

	public FillerBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftBuilders.FILLER_BLOCK_ENTITY, pos, state);
	}

	/** What power pipes and engines deliver to. */
	public MjReceiver mjReceiver() {
		return receiver;
	}

	/** The MJ store. */
	public MjBuffer buffer() {
		return buffer;
	}

	/** The box the filler works on, or null; on the client, the one it was sent. */
	public @Nullable Box box() {
		return level != null && level.isClientSide() ? syncedBox : box;
	}

	/** Whether the pattern is done (server); on the client, what it was sent. */
	public boolean done() {
		return level != null && level.isClientSide() ? syncedDone : rule.done();
	}

	/** The pattern number, 1 to 6, or 0 for none (server); on the client, what it was sent. */
	public int patternId() {
		return level != null && level.isClientSide() ? syncedPattern : rule.patternId();
	}

	/** The world as the patterns see it now (server only): soft, unbreakable, place and break. */
	public FillerCells cells() {
		if (!(level instanceof ServerLevel serverLevel)) {
			throw new IllegalStateException("the filler's cells are read on the server");
		}
		return new WorldCells(serverLevel);
	}

	/** The gate mode (server). */
	public FillerRule.Mode mode() {
		return rule.mode();
	}

	/** Working and not switched off by a gate (server). */
	@Override
	public boolean gateActive() {
		return rule.isActive();
	}

	@Override
	public boolean allowsGateActions() {
		return true;
	}

	/** The on, off and loop actions set the mode; the others do nothing. */
	@Override
	public void gateAction(Statements.Action action) {
		if (action.equals(Statements.ON)) {
			rule.setMode(FillerRule.Mode.ON);
		} else if (action.equals(Statements.OFF)) {
			rule.setMode(FillerRule.Mode.OFF);
		} else if (action.equals(Statements.LOOP)) {
			rule.setMode(FillerRule.Mode.LOOP);
		} else {
			return;
		}
		setChanged();
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, FillerBlockEntity filler) {
		if (level instanceof ServerLevel serverLevel) {
			filler.tick(serverLevel, state);
		}
	}

	/**
	 * First tick: the box of the area provider beside, which leaves the world. Every tick: the grid
	 * picks the pattern, the store updates (and starts a work every {@link FillerRule#LATENCY} ticks
	 * while it holds its activation), then the rule's own tick.
	 */
	private void tick(ServerLevel level, BlockState state) {
		if (!initialized) {
			initialized = true;
			AreaProvider provider = AreaProvider.nearby(level, worldPosition);
			if (provider != null) {
				box = provider.box();
				provider.removeFromWorld();
				setChanged();
			}
		}
		rule.recompute(selectedPattern());
		WorldCells cells = new WorldCells(level);
		FillerPattern.Bounds bounds = box == null ? null
				: new FillerPattern.Bounds(box.xMin(), box.yMin(), box.zMin(), box.xMax(), box.yMax(), box.zMax());
		Slots materials = new Slots();
		float storedBefore = buffer.stored();
		boolean doneBefore = rule.done();
		long time = level.getGameTime();
		buffer.tick(time, () -> {
			if (latencyDue(time)) {
				rule.work(store, bounds, cells, materials);
			}
		});
		rule.tick(store, bounds, cells, materials);
		if (buffer.stored() != storedBefore || rule.done() != doneBefore) {
			setChanged();
		}
		syncIfChanged(level, state);
	}

	/** The original's time tracker: due when {@link FillerRule#LATENCY} ticks passed since the mark. */
	private boolean latencyDue(long time) {
		if (time < workMark) {
			workMark = time;
			return false;
		}
		if (workMark + FillerRule.LATENCY <= time) {
			workMark = time;
			return true;
		}
		return false;
	}

	/** The pattern the grid selects now, or null. */
	private @Nullable FillerPattern selectedPattern() {
		List<FillerRecipes.Ingredient> grid = new ArrayList<>(FillerRule.FIRST_MATERIAL_SLOT);
		for (int slot = 0; slot < FillerRule.FIRST_MATERIAL_SLOT; slot++) {
			grid.add(ingredient(items.get(slot)));
		}
		return FillerRecipes.match(grid).orElse(null);
	}

	private static FillerRecipes.Ingredient ingredient(ItemStack stack) {
		if (stack.isEmpty()) {
			return FillerRecipes.Ingredient.EMPTY;
		}
		if (stack.is(Items.BRICKS)) {
			return FillerRecipes.Ingredient.BRICKS;
		}
		if (stack.is(Items.GLASS)) {
			return FillerRecipes.Ingredient.GLASS;
		}
		return FillerRecipes.Ingredient.OTHER;
	}

	/** Sends the box, pattern and done to the client and sets the block's active state when they changed. */
	private void syncIfChanged(ServerLevel level, BlockState state) {
		boolean active = rule.isActive();
		if (state.hasProperty(FillerBlock.ACTIVE) && state.getValue(FillerBlock.ACTIVE) != active) {
			level.setBlock(worldPosition, state.setValue(FillerBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
		}
		int pattern = rule.patternId();
		boolean done = rule.done();
		if (pattern != syncedPattern || done != syncedDone || !Objects.equals(box, syncedBox)) {
			syncedPattern = pattern;
			syncedDone = done;
			syncedBox = box;
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	// container: the grid and the materials; pipes and hoppers reach the materials only

	@Override
	public int getContainerSize() {
		return FillerRule.SLOTS;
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
	public int[] getSlotsForFace(Direction side) {
		return MATERIAL_SLOTS;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return slot >= FillerRule.FIRST_MATERIAL_SLOT;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot >= FillerRule.FIRST_MATERIAL_SLOT;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("container." + GoodOldTimes.MOD_ID + "." + BuildCraftBuilders.FILLER_ID);
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return FillerMenu.server(containerId, inventory, this);
	}

	// save and sync

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(FillerRule.SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		box = input.getIntArray(BOX_TAG).filter(v -> v.length == 6).map(v -> new Box(v[0], v[1], v[2], v[3], v[4], v[5])).orElse(null);
		boolean done = input.getBooleanOr(DONE_TAG, true);
		FillerRule.Mode mode = input.getString(MODE_TAG).map(FillerBlockEntity::modeNamed).orElse(FillerRule.Mode.UNKNOWN);
		rule.load(done, mode);
		FactoryMachine.loadMj(input, buffer);
		// the client reads these from the update tag
		syncedBox = box;
		syncedDone = done;
		syncedPattern = input.getIntOr(PATTERN_TAG, 0);
	}

	private static FillerRule.Mode modeNamed(String name) {
		for (FillerRule.Mode mode : FillerRule.Mode.values()) {
			if (mode.name().equals(name)) {
				return mode;
			}
		}
		return FillerRule.Mode.UNKNOWN;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		writeBox(output);
		output.putBoolean(DONE_TAG, rule.done());
		output.putString(MODE_TAG, rule.mode().name());
		FactoryMachine.saveMj(output, buffer);
	}

	private void writeBox(ValueOutput output) {
		if (box != null) {
			output.putIntArray(BOX_TAG, new int[] { box.xMin(), box.yMin(), box.zMin(), box.xMax(), box.yMax(), box.zMax() });
		}
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** The client gets the box, the pattern number and whether the pattern is done. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			writeBox(output);
			output.putInt(PATTERN_TAG, rule.patternId());
			output.putBoolean(DONE_TAG, rule.done());
			return output.buildResult();
		}
	}

	/** The material slots as the rule sees them. */
	private final class Slots implements FillerRule.Materials {
		@Override
		public boolean hasItems(int slot) {
			return !items.get(slot).isEmpty();
		}

		@Override
		public void hold(int slot) {
			heldSlot = slot;
		}
	}

	/**
	 * The world as the patterns see it. Soft: air, short grass, fern, tall grass, large fern, the snow
	 * layer and water (the 1.2.5 tall grass, snow layer and water); with the stairs pattern, every cell
	 * outside the box is not soft. Unbreakable: bedrock, lava and any block that cannot be broken. A
	 * cell whose chunk is not loaded is neither soft nor breakable.
	 */
	private final class WorldCells implements FillerCells {
		private final ServerLevel level;

		WorldCells(ServerLevel level) {
			this.level = level;
		}

		@Override
		public boolean soft(int x, int y, int z) {
			if (rule.pattern() == FillerPattern.STAIRS && box != null && !box.contains(x, y, z)) {
				return false;
			}
			BlockPos pos = new BlockPos(x, y, z);
			if (!level.isLoaded(pos)) {
				return false;
			}
			BlockState state = level.getBlockState(pos);
			return state.isAir() || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.FERN) || state.is(Blocks.TALL_GRASS)
					|| state.is(Blocks.LARGE_FERN) || state.is(Blocks.SNOW) || state.is(Blocks.WATER);
		}

		@Override
		public boolean unbreakable(int x, int y, int z) {
			BlockPos pos = new BlockPos(x, y, z);
			if (!level.isLoaded(pos)) {
				return true;
			}
			BlockState state = level.getBlockState(pos);
			return state.is(Blocks.BEDROCK) || state.is(Blocks.LAVA) || state.getDestroySpeed(level, pos) < 0;
		}

		/**
		 * The held material used by a fake player on the top face of the block below the cell; when
		 * that block is replaceable too, on the cell itself, so the block lands in the cell as in 1.2.5.
		 */
		@Override
		public void place(int x, int y, int z) {
			if (heldSlot < 0) {
				return;
			}
			ItemStack stack = items.get(heldSlot);
			if (stack.isEmpty()) {
				return;
			}
			BlockPos cell = new BlockPos(x, y, z);
			BlockPos aimed = level.getBlockState(cell.below()).canBeReplaced() ? cell : cell.below();
			FakePlayer player = FakePlayer.get(level);
			player.setPos(Vec3.atCenterOf(worldPosition));
			BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(aimed).add(0, 0.5, 0), Direction.UP, aimed, false);
			// the fake player is shared: its hand is emptied whatever the use does
			try {
				player.setItemInHand(InteractionHand.MAIN_HAND, stack.copy());
				player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
				items.set(heldSlot, player.getMainHandItem().copy());
			} finally {
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			}
			setChanged();
		}

		/** Drops what the block drops, as it is now, then leaves air. */
		@Override
		public void breakBlock(int x, int y, int z) {
			BlockPos pos = new BlockPos(x, y, z);
			if (!level.getBlockState(pos).isAir()) {
				for (ItemStack drop : FactoryMachine.drops(level, pos)) {
					Block.popResource(level, pos, drop);
				}
			}
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}

		@Override
		public int machineX() {
			return worldPosition.getX();
		}

		@Override
		public int machineY() {
			return worldPosition.getY();
		}

		@Override
		public int machineZ() {
			return worldPosition.getZ();
		}

		@Override
		public int bottomY() {
			return level.getMinY();
		}

		@Override
		public int topY() {
			return FLATTEN_TOP;
		}
	}
}
