package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.builders.Blueprint;
import com.goodoldtimes.buildcraft.builders.BlueprintBuild;
import com.goodoldtimes.buildcraft.builders.BlueprintBuild.ItemCount;
import com.goodoldtimes.buildcraft.builders.BlueprintBuild.Slot;
import com.goodoldtimes.buildcraft.builders.Box;
import com.goodoldtimes.buildcraft.builders.BuildRobot;
import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.factory.QuarryArea.Cell;
import com.goodoldtimes.buildcraft.gate.GateMachine;

import net.fabricmc.fabric.api.entity.FakePlayer;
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
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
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
 * The builder of BuildCraft Builders 3.1.5 in the world, {@code good-old-times:builder}
 * ({@code docs/modpack/buildcraft-plantas.md}, section O construtor): 28 saved slots (0 the template
 * or blueprint, 1 to 27 the materials, the only ones pipes and hoppers reach), an MJ store, and the
 * work of {@link BlueprintBuild} handed to a {@link BuildRobot}, whose actions this class carries out
 * on the world. The robot is no entity: the client draws it from the synced box and target.
 *
 * <p>Every {@link #LATENCY} ticks with 25 MJ stored, the builder takes the 25 MJ and, while it is not
 * done and the robot's queue has room, hands the robot the next cell of the build. Putting an item in
 * slot 0 clears {@code done}; the build of the written item is placed with its anchor on the builder,
 * turned for the builder's facing. A blueprint number the store lacks, or a template where the store
 * holds a blueprint (or the reverse), leaves the builder idle and done.
 *
 * <p>On its first tick the builder looks for a path mark in the 3 x 3 x 3 around it; it takes that
 * mark's path, its first point moved to the builder, and the marks leave the world as items. With a
 * path, the build is repeated along it ({@link PathIterator}).
 *
 * <p>The stacks a step takes for a cell are held until the robot carries that cell out. A save
 * writes them under {@link #ROBOT_ITEMS_TAG}; the first tick after a load puts them back into the
 * material slots, since the robot and the lists of the build are not saved.
 */
public class BuilderBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, GateMachine, ExtendedMenuProvider<BlockPos> {
	/** The slot of the template or blueprint. */
	public static final int TEMPLATE_SLOT = 0;
	/** Slots: the template slot and 27 materials. */
	public static final int SLOTS = 28;
	/** MJ taken by one step of the work. */
	public static final int MJ_PER_STEP = 25;
	/** World ticks between two works the store starts, as the original's store. */
	public static final int LATENCY = 10;
	static final String BOX_TAG = "box";
	static final String DONE_TAG = "done";
	/** Client: the cell the robot works on. */
	static final String TARGET_TAG = "target";
	/** Client: the actions queued for the robot (the beam's strength). */
	static final String QUEUED_TAG = "queued";
	/** Client: the items the build still needs. */
	static final String NEEDED_TAG = "needed";
	/** The path, x y z of each point in a row; absent without one. Saved and sent to the client. */
	static final String PATH_TAG = "path";
	/** The stacks taken for cells the robot did not carry out yet; absent without any. Never sent to the client. */
	static final String ROBOT_ITEMS_TAG = "robotItems";
	private static final int[] MATERIAL_SLOTS = IntStream.range(TEMPLATE_SLOT + 1, SLOTS).toArray();

	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
	private final MjBuffer buffer = newBuffer();
	private final MjReceiver receiver = FactoryMachine.receiver(buffer, this::powerRequest);
	/** The build under way; its cells are of either kind, so it is held without its type. */
	private @Nullable BlueprintBuild<Object> build;
	private @Nullable BuildRobot<Object> robot;
	private @Nullable Box box;
	private boolean done = true;
	private boolean initialized;
	/** The path the build is repeated along, its first point the builder; null without one. */
	private @Nullable List<Cell> path;
	private @Nullable PathIterator pathIterator;
	/** Whether the world counts as creative for this builder; null = ask the server. Never saved nor synced. */
	private @Nullable Boolean creativeOverride;
	/** The world time of the last work the store itself started, as the original's latency tracker. */
	private long workMark;
	/** The stacks taken for the cells queued for the robot, in the order they were queued. */
	private final List<Carried> carried = new ArrayList<>();
	/** Stacks read from a save, to go back into the material slots on the next server tick. */
	private List<ItemStack> returning = List.of();
	/** What the client was last sent; on the client, what it read. */
	private @Nullable Box syncedBox;
	private @Nullable Cell syncedTarget;
	private int syncedQueued;
	private List<ItemStack> syncedNeeded = List.of();
	private List<String> syncedNeededKey = List.of();
	private List<Cell> syncedPath = List.of();

	/** What was taken out of the inventories for a queued slot. */
	private record Carried(Slot<Object> slot, List<ItemStack> stacks) {
	}

	public BuilderBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftBlueprints.BUILDER_BLOCK_ENTITY, pos, state);
	}

	/** The builder's store, the defaults of the original's power provider: 25 / 25 / 25 / 25, losing 1 MJ every 100 ticks. */
	public static MjBuffer newBuffer() {
		return new MjBuffer(MJ_PER_STEP, MJ_PER_STEP, MJ_PER_STEP, MJ_PER_STEP, MjBuffer.DEFAULT_LOSS, MjBuffer.DEFAULT_LOSS_PERIOD);
	}

	/** What power pipes and engines deliver to. */
	public MjReceiver mjReceiver() {
		return receiver;
	}

	/** The MJ store. */
	public MjBuffer buffer() {
		return buffer;
	}

	/** Whether the builder has nothing left to build (server); on the client, what it was sent. */
	public boolean done() {
		return done;
	}

	/** The box of the build under way, or null; on the client, the one it was sent. */
	public @Nullable Box box() {
		return level != null && level.isClientSide() ? syncedBox : box;
	}

	/** The cell the robot works on, or null; on the client, the one it was sent. */
	public @Nullable Cell target() {
		if (level != null && level.isClientSide()) {
			return syncedTarget;
		}
		Slot<Object> slot = robot == null ? null : robot.target();
		return slot == null ? null : new Cell(slot.x(), slot.y(), slot.z());
	}

	/** The actions queued for the robot, 0 to {@link BuildRobot#MAX_QUEUED}; on the client, what it was sent. */
	public int queued() {
		if (level != null && level.isClientSide()) {
			return syncedQueued;
		}
		return robot == null ? 0 : robot.queued();
	}

	/**
	 * The items the blueprint under way still needs, most first (empty for a template or with no
	 * build); on the client, what it was sent.
	 */
	public List<ItemStack> neededItems() {
		if (level != null && level.isClientSide()) {
			return syncedNeeded;
		}
		return build == null ? List.of() : build.neededItems().stream().map(BuilderInventory::stack).toList();
	}

	/** The path, first point the builder; empty without one. On the client, the one it was sent. */
	public List<Cell> path() {
		if (level != null && level.isClientSide()) {
			return syncedPath;
		}
		return path == null ? List.of() : List.copyOf(path);
	}

	/** The power pipes are asked for 25 MJ while there is a build or a path under way and the builder is not done. */
	int powerRequest() {
		return (build != null || pathIterator != null) && !done ? MJ_PER_STEP : 0;
	}

	/**
	 * Only the gametests use this: their world is creative, where a blueprint is built without
	 * paying. {@code true} or {@code false} decides for this builder; {@code null} (the default)
	 * asks the server's default game mode. Never saved nor synced.
	 */
	public void setCreativeOverride(@Nullable Boolean creative) {
		this.creativeOverride = creative;
	}

	/** Whether the builder builds as in a creative world: the override, else the server's default game mode. */
	private boolean creative(ServerLevel level) {
		return creativeOverride != null ? creativeOverride : level.getServer().getDefaultGameType().isCreative();
	}

	/** Active while it is not done. */
	@Override
	public boolean gateActive() {
		return !done;
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, BuilderBlockEntity builder) {
		if (level instanceof ServerLevel serverLevel) {
			builder.tick(serverLevel);
		}
	}

	/**
	 * First tick: the stacks the robot held when the builder was saved go back to the material slots,
	 * the path of a path mark nearby is taken, then the build of slot 0 is set up. Every tick: the store updates (and starts a work
	 * every {@link #LATENCY} ticks while it holds its activation), then the robot's tick; once the
	 * build is over and the robot idle, the box is let go.
	 */
	private void tick(ServerLevel level) {
		if (!returning.isEmpty()) {
			returnStacks(level);
		}
		if (!initialized) {
			initialized = true;
			takePath(level);
			iterateBuild(level);
		}
		float storedBefore = buffer.stored();
		boolean doneBefore = done;
		long time = level.getGameTime();
		buffer.tick(time, () -> {
			if (latencyDue(time)) {
				work(level);
			}
		});
		if (robot != null) {
			robot.tick(new Hands(level));
		}
		boolean building = build != null && !build.done();
		if (building || box == null || (robot != null && !robot.done())) {
			if (box == null && build == null && robot != null) {
				dropRobot();
			}
		} else {
			box = null;
		}
		if (buffer.stored() != storedBefore || done != doneBefore) {
			setChanged();
		}
		syncIfChanged(level);
	}

	/** The original's time tracker: due when {@link #LATENCY} ticks passed since the mark. */
	private boolean latencyDue(long time) {
		if (time < workMark) {
			workMark = time;
			return false;
		}
		if (workMark + LATENCY <= time) {
			workMark = time;
			return true;
		}
		return false;
	}

	/**
	 * Looks at the 3 x 3 x 3 around the builder, x then y then z, for a path mark; the path of each
	 * one found is taken and its marks are removed and dropped as items. As in the original, only
	 * the innermost loop stops at a mark, so a later mark of another path would replace the path.
	 * A path of a single point is no path. Positions whose chunk is not loaded are passed over.
	 */
	private void takePath(ServerLevel level) {
		for (int x = -1; x <= 1; x++) {
			for (int y = -1; y <= 1; y++) {
				for (int z = -1; z <= 1; z++) {
					BlockPos at = worldPosition.offset(x, y, z);
					if (level.isLoaded(at) && level.getBlockEntity(at) instanceof PathMarkBlockEntity mark) {
						List<Cell> found = mark.path();
						for (Cell cell : found) {
							BlockPos markPos = LandMarkBlockEntity.pos(cell);
							if (level.getBlockState(markPos).is(BuildCraftBuilders.PATH_MARK)) {
								level.removeBlock(markPos, false);
								Block.popResource(level, markPos, new ItemStack(BuildCraftBuilders.PATH_MARK_ITEM));
							}
						}
						path = new ArrayList<>(found);
						setChanged();
						break;
					}
				}
			}
		}
		if (path != null && path.size() < 2) {
			path = null;
		}
		if (path != null) {
			path.set(0, new Cell(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ()));
		}
	}

	/** One work: with room in the robot's queue, 25 MJ pay for the next cell of the build. */
	private void work(ServerLevel level) {
		if (done || (robot != null && !robot.readyToBuild())) {
			return;
		}
		if (buffer.use(MJ_PER_STEP, MJ_PER_STEP, true) < MJ_PER_STEP) {
			return;
		}
		iterateBuild(level);
		if (build == null || build.done()) {
			return;
		}
		if (box == null) {
			box = boxOf(build);
		}
		if (robot == null) {
			robot = new BuildRobot<>();
		}
		Materials materials = new Materials(this, level);
		Slot<Object> slot = build.next(new Site(level, creative(level)), materials);
		robot.schedule(slot);
		if (slot != null && !materials.spent.isEmpty()) {
			carried.add(new Carried(slot, materials.spent));
			setChanged();
		}
	}

	/** The stacks taken for a slot the robot carries out now, no longer held; empty when it cost none. */
	private List<ItemStack> release(Slot<Object> slot) {
		for (int i = 0; i < carried.size(); i++) {
			// two copies along a path may queue equal slots
			if (carried.get(i).slot() == slot) {
				// the chunk of the cell may be another one: without this a save could keep a stack already used
				setChanged();
				return carried.remove(i).stacks();
			}
		}
		return List.of();
	}

	/** The robot goes with its queue and what was taken for it, as in the original. */
	private void dropRobot() {
		robot = null;
		carried.clear();
	}

	/** Every stack taken and not used yet, the ones of a save not put back yet included. */
	private List<ItemStack> heldStacks() {
		List<ItemStack> held = new ArrayList<>(returning);
		carried.forEach(entry -> held.addAll(entry.stacks()));
		return held;
	}

	/** Puts the stacks of the save into the material slots, like stacks first, and drops at the builder what does not fit. */
	private void returnStacks(ServerLevel level) {
		List<ItemStack> stacks = returning;
		returning = List.of();
		for (ItemStack stack : stacks) {
			for (int slot : MATERIAL_SLOTS) {
				ItemStack there = items.get(slot);
				if (ItemStack.isSameItemSameComponents(there, stack)) {
					int moved = Math.clamp(getMaxStackSize(there) - there.getCount(), 0, stack.getCount());
					there.grow(moved);
					stack.shrink(moved);
				}
			}
			for (int slot : MATERIAL_SLOTS) {
				if (!stack.isEmpty() && items.get(slot).isEmpty()) {
					items.set(slot, stack.split(getMaxStackSize(stack)));
				}
			}
			drop(level, stack);
		}
		setChanged();
	}

	private void drop(Level level, ItemStack stack) {
		Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
	}

	/**
	 * Sets up the next build: with a written template or blueprint in slot 0 and no build under way
	 * (or the last one done), along a path the next copy (the builder is done when the path is over);
	 * else the build of slot 0 at the builder, or the end of the last one. With anything else in slot
	 * 0, the build, the robot, the box and the walk along the path are let go.
	 */
	private void iterateBuild(ServerLevel level) {
		if (!(items.get(TEMPLATE_SLOT).getItem() instanceof BlueprintItem)) {
			build = null;
			dropRobot();
			box = null;
			pathIterator = null;
			return;
		}
		if (build != null && !build.done()) {
			return;
		}
		if (path != null) {
			if (pathIterator == null) {
				pathIterator = new PathIterator(path, 1);
			}
			if (build != null && robot != null) {
				robot.markEndOfBlueprint(build);
			}
			build = pathIterator.next(new PathIterator.Placer() {
				@Override
				public @Nullable Blueprint<?> blueprint(int turns) {
					return rotated(level, turns);
				}

				@Override
				public BlueprintBuild<Object> build(Blueprint<?> blueprint, int x, int y, int z) {
					return buildOf(blueprint, x, y, z);
				}
			});
			if (build != null) {
				box = boxOf(build);
			} else {
				pathIterator = pathIterator.iterate();
			}
			if (pathIterator == null) {
				done = true;
			}
			return;
		}
		if (build != null) {
			if (robot != null) {
				robot.markEndOfBlueprint(build);
			}
			done = true;
			build = null;
			return;
		}
		Direction front = getBlockState().hasProperty(BuilderBlock.FACING) ? getBlockState().getValue(BuilderBlock.FACING) : Direction.WEST;
		build = instantiate(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
				Blueprint.buildLeftTurns(front.getStepX(), front.getStepZ()));
		if (build != null) {
			box = boxOf(build);
		} else {
			// nothing to build from slot 0: idle
			done = true;
		}
	}

	/**
	 * The build of the item in slot 0 with its anchor at (x, y, z), turned left {@code turns} times;
	 * null when the item is blank, its number is not in the store, or the stored kind is not the item's.
	 */
	private @Nullable BlueprintBuild<Object> instantiate(ServerLevel level, int x, int y, int z, int turns) {
		Blueprint<?> blueprint = rotated(level, turns);
		return blueprint == null ? null : buildOf(blueprint, x, y, z);
	}

	/** A copy of the stored template or blueprint of slot 0, turned left {@code turns} times; null as {@link #instantiate}. */
	private @Nullable Blueprint<?> rotated(ServerLevel level, int turns) {
		ItemStack stack = items.get(TEMPLATE_SLOT);
		if (!(stack.getItem() instanceof BlueprintItem item)) {
			return null;
		}
		Optional<BlueprintStore.Entry> entry = BlueprintItem.written(stack)
				.flatMap(written -> BlueprintStore.get(level.getServer()).get(written.number()));
		if (entry.isEmpty() || entry.get().kind() != item.kind()) {
			return null;
		}
		if (item.kind() == Blueprint.Kind.TEMPLATE) {
			Blueprint<Boolean> template = entry.get().template();
			template.rotateLeft(turns, mark -> mark);
			return template;
		}
		Blueprint<BlueprintCell> blueprint = entry.get().blueprint();
		blueprint.rotateLeft(turns, BlueprintBlockRules::rotateLeft);
		return blueprint;
	}

	/** The build of a turned template or blueprint with its anchor at (x, y, z). */
	@SuppressWarnings("unchecked")
	private static BlueprintBuild<Object> buildOf(Blueprint<?> blueprint, int x, int y, int z) {
		if (blueprint.kind() == Blueprint.Kind.TEMPLATE) {
			return (BlueprintBuild<Object>) (BlueprintBuild<?>) BlueprintBuild.template((Blueprint<Boolean>) blueprint, x, y, z);
		}
		return (BlueprintBuild<Object>) (BlueprintBuild<?>) BlueprintBuild.blueprint((Blueprint<BlueprintCell>) blueprint, x, y, z, CELLS);
	}

	private static Box boxOf(BlueprintBuild<?> build) {
		Blueprint.Box b = build.box();
		return new Box(b.xMin(), b.yMin(), b.zMin(), b.xMax(), b.yMax(), b.zMax());
	}

	/** Sends the box, the robot's target and queue, the needed items and the path to the client when they changed. */
	private void syncIfChanged(ServerLevel level) {
		Cell target = target();
		int queued = queued();
		List<ItemStack> needed = neededItems();
		List<String> neededKey = needed.stream().map(stack -> stack.getCount() + "x" + stack.getItem() + "@" + stack.getDamageValue()).toList();
		List<Cell> pathNow = path();
		if (!Objects.equals(box, syncedBox) || !Objects.equals(target, syncedTarget) || queued != syncedQueued
				|| !neededKey.equals(syncedNeededKey) || !pathNow.equals(syncedPath)) {
			syncedPath = pathNow;
			syncedBox = box;
			syncedTarget = target;
			syncedQueued = queued;
			syncedNeeded = needed;
			syncedNeededKey = neededKey;
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	// the world as the build and the robot see it

	/** Soft: air, short grass, fern, tall grass, large fern, the snow layer and water (the 1.2.5 soft blocks). */
	static boolean soft(BlockState state) {
		return state.isAir() || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.FERN) || state.is(Blocks.TALL_GRASS)
				|| state.is(Blocks.LARGE_FERN) || state.is(Blocks.SNOW) || state.is(Blocks.WATER);
	}

	/** Whether the world at {@code pos} holds what the cell asks for: air for nothing, else the cell's rule. */
	static boolean valid(@Nullable Object cell, ServerLevel level, BlockPos pos) {
		if (cell instanceof BlueprintCell blueprintCell) {
			return BlueprintBlockRules.valid(blueprintCell, level, pos);
		}
		return level.getBlockState(pos).isAir();
	}

	/** The blueprint cells as the build sees them: air, solid, ignored and the requirements by the block rules. */
	private static final BlueprintBuild.Cells<BlueprintCell> CELLS = new BlueprintBuild.Cells<>() {
		@Override
		public boolean air(BlueprintCell cell) {
			return cell.state().isAir();
		}

		@Override
		public boolean solid(BlueprintCell cell) {
			return cell.state().isSolidRender();
		}

		@Override
		public boolean ignored(BlueprintCell cell) {
			return BlueprintBlockRules.ignored(cell);
		}

		@Override
		public List<ItemCount> requirements(BlueprintCell cell) {
			List<ItemCount> result = new ArrayList<>();
			for (ItemStack stack : BlueprintBlockRules.requirements(cell)) {
				ItemCount count = BuilderInventory.count(stack);
				if (count != null) {
					result.add(count);
				}
			}
			return result;
		}
	};

	/** What the world says to the build. Creative: as the builder decides ({@link #creative(ServerLevel)}). */
	private static final class Site implements BlueprintBuild.Site<Object> {
		private final ServerLevel level;
		private final boolean creative;

		Site(ServerLevel level, boolean creative) {
			this.level = level;
			this.creative = creative;
		}

		@Override
		public boolean soft(int x, int y, int z) {
			return BuilderBlockEntity.soft(level.getBlockState(new BlockPos(x, y, z)));
		}

		@Override
		public boolean valid(@Nullable Object cell, int x, int y, int z) {
			return BuilderBlockEntity.valid(cell, level, new BlockPos(x, y, z));
		}

		@Override
		public boolean creative() {
			return creative;
		}
	}

	/**
	 * The materials for one step of the build, keeping the real stacks the step takes. A payment in
	 * durability, or by a full container that leaves its empty one in the slot, takes no whole stack
	 * and keeps none.
	 */
	private static final class Materials implements BlueprintBuild.Inventory {
		private final Map<ItemCount, ItemStack> taken = new IdentityHashMap<>();
		private final BuilderInventory inventory;
		private final List<ItemStack> spent = new ArrayList<>();

		Materials(BuilderBlockEntity builder, ServerLevel level) {
			this.inventory = new BuilderInventory(builder, level, builder.worldPosition, taken);
		}

		@Override
		public int size() {
			return inventory.size();
		}

		@Override
		public boolean isBuildingMaterial(int slot) {
			return inventory.isBuildingMaterial(slot);
		}

		@Override
		public @Nullable ItemCount get(int slot) {
			return inventory.get(slot);
		}

		@Override
		public void set(int slot, @Nullable ItemCount stack) {
			ItemCount before = inventory.get(slot);
			int left = stack == null ? 0 : stack.count();
			if (before != null && !before.damageable() && left < before.count() && (stack == null || stack.item() == before.item())) {
				remove(slot, before.count() - left);
			} else {
				inventory.set(slot, stack);
			}
		}

		@Override
		public @Nullable ItemCount remove(int slot, int count) {
			ItemCount removed = inventory.remove(slot, count);
			ItemStack stack = removed == null ? null : taken.remove(removed);
			if (stack != null) {
				spent.add(stack);
			}
			return removed;
		}
	}

	/** The robot's actions on the world. */
	private final class Hands implements BuildRobot.Hands<Object> {
		private final ServerLevel level;

		Hands(ServerLevel level) {
			this.level = level;
		}

		@Override
		public boolean valid(Slot<Object> slot) {
			return BuilderBlockEntity.valid(slot.cell(), level, pos(slot));
		}

		/** Empties the cell; what was there is gone, as in the original. */
		@Override
		public void clear(Slot<Object> slot) {
			level.setBlock(pos(slot), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}

		/**
		 * Empties the cell, then a fake player uses the taken stack on the top face of the block
		 * below; when that block is replaceable too, on the cell itself, so the block lands in the cell
		 * as in 1.2.5. What the use leaves of the stack is gone.
		 */
		@Override
		public void useItem(Slot<Object> slot) {
			BlockPos cell = pos(slot);
			List<ItemStack> stacks = release(slot);
			ItemStack stack = stacks.isEmpty() ? BuilderInventory.stack(slot.stackToUse()) : stacks.getFirst();
			level.setBlock(cell, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			BlockPos aimed = level.getBlockState(cell.below()).canBeReplaced() ? cell : cell.below();
			FakePlayer player = FakePlayer.get(level);
			player.setPos(Vec3.atCenterOf(worldPosition));
			BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(aimed).add(0, 0.5, 0), Direction.UP, aimed, false);
			// the fake player is shared: its hand is emptied whatever the use does
			try {
				player.setItemInHand(InteractionHand.MAIN_HAND, stack);
				player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
			} finally {
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			}
		}

		/** Builds the cell by its block's rule; nothing (or an air cell) empties the world cell. */
		@Override
		public void build(Slot<Object> slot) {
			release(slot);
			if (slot.cell() instanceof BlueprintCell cell && !cell.state().isAir()) {
				BlueprintBlockRules.build(cell, level, pos(slot));
			} else {
				level.setBlock(pos(slot), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
		}

		/** Each built cell of the finished blueprint, in list order, gets its block rule's post-processing. */
		@Override
		public void postProcess(BlueprintBuild<Object> finished) {
			for (Slot<Object> slot : finished.postProcessingList()) {
				if (slot.cell() instanceof BlueprintCell cell) {
					BlueprintBlockRules.postProcess(cell, level, pos(slot));
				}
			}
		}

		private static BlockPos pos(Slot<Object> slot) {
			return new BlockPos(slot.x(), slot.y(), slot.z());
		}
	}

	// container: slot 0 and the materials; pipes and hoppers reach the materials only

	@Override
	public int getContainerSize() {
		return SLOTS;
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	/**
	 * An item put in slot 0 clears {@code done} and sets up its build (which sets {@code done} again
	 * when the item gives nothing to build).
	 */
	@Override
	public void setItem(int slot, ItemStack stack) {
		super.setItem(slot, stack);
		if (slot == TEMPLATE_SLOT && level instanceof ServerLevel serverLevel) {
			done = false;
			iterateBuild(serverLevel);
			setChanged();
		}
	}

	/** Taking from slot 0 lets the build go when nothing written is left there. */
	@Override
	public ItemStack removeItem(int slot, int amount) {
		ItemStack removed = super.removeItem(slot, amount);
		if (slot == TEMPLATE_SLOT && level instanceof ServerLevel serverLevel) {
			iterateBuild(serverLevel);
		}
		return removed;
	}

	/** Empties what the robot holds too: a builder built from a blueprint is emptied through this. */
	@Override
	public void clearContent() {
		super.clearContent();
		carried.clear();
		returning = List.of();
	}

	/** Broken, the builder drops what was taken for the robot with its inventory. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level instanceof ServerLevel serverLevel) {
			heldStacks().forEach(stack -> drop(serverLevel, stack));
			carried.clear();
			returning = List.of();
		}
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return MATERIAL_SLOTS;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return slot != TEMPLATE_SLOT;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot != TEMPLATE_SLOT;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("container." + GoodOldTimes.MOD_ID + "." + BuildCraftBlueprints.BUILDER_ID);
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return BuilderMenu.server(containerId, inventory, this);
	}

	/** The screen finds the builder by its position. */
	@Override
	public BlockPos getScreenOpeningData(ServerPlayer player) {
		return worldPosition;
	}

	// save and sync

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		box = input.getIntArray(BOX_TAG).filter(v -> v.length == 6).map(v -> new Box(v[0], v[1], v[2], v[3], v[4], v[5])).orElse(null);
		done = input.getBooleanOr(DONE_TAG, true);
		FactoryMachine.loadMj(input, buffer);
		returning = input.read(ROBOT_ITEMS_TAG, ItemStack.CODEC.listOf()).orElse(List.of());
		// the client reads these from the update tag
		syncedBox = box;
		syncedTarget = LandMarkBlockEntity.cell(input.getIntArray(TARGET_TAG).filter(v -> v.length == 3).orElse(null));
		syncedQueued = input.getIntOr(QUEUED_TAG, 0);
		syncedNeeded = input.read(NEEDED_TAG, ItemStack.CODEC.listOf()).orElse(List.of());
		path = input.getIntArray(PATH_TAG).map(BuilderBlockEntity::cells).orElse(null);
		syncedPath = path == null ? List.of() : List.copyOf(path);
	}

	/** The cells of a row of x y z values; null when the row is not a whole number of cells. */
	private static @Nullable List<Cell> cells(int[] values) {
		if (values.length == 0 || values.length % 3 != 0) {
			return null;
		}
		List<Cell> result = new ArrayList<>();
		for (int i = 0; i < values.length; i += 3) {
			result.add(new Cell(values[i], values[i + 1], values[i + 2]));
		}
		return result;
	}

	private void writePath(ValueOutput output) {
		List<Cell> cells = path();
		if (cells.isEmpty()) {
			return;
		}
		int[] values = new int[cells.size() * 3];
		for (int i = 0; i < cells.size(); i++) {
			values[i * 3] = cells.get(i).x();
			values[i * 3 + 1] = cells.get(i).y();
			values[i * 3 + 2] = cells.get(i).z();
		}
		output.putIntArray(PATH_TAG, values);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		writeBox(output);
		output.putBoolean(DONE_TAG, done);
		writePath(output);
		FactoryMachine.saveMj(output, buffer);
		List<ItemStack> held = heldStacks();
		if (!held.isEmpty()) {
			output.store(ROBOT_ITEMS_TAG, ItemStack.CODEC.listOf(), held);
		}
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

	/** The client gets the box, done, the robot's target and queue, the needed items and the path. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			writeBox(output);
			output.putBoolean(DONE_TAG, done);
			Cell target = target();
			if (target != null) {
				output.putIntArray(TARGET_TAG, LandMarkBlockEntity.values(target));
			}
			output.putInt(QUEUED_TAG, queued());
			List<ItemStack> needed = neededItems();
			if (!needed.isEmpty()) {
				output.store(NEEDED_TAG, ItemStack.CODEC.listOf(), needed);
			}
			writePath(output);
			return output.buildResult();
		}
	}

	/**
	 * The walk of a build along one stretch of a path, free of any game class: from one point toward
	 * the next in steps of a tenth of a block (the walked distance kept as floats and rounded, as the
	 * original; kept from the stretch's start rather than in world coordinates, so a walk far from
	 * the world's centre does not lose its steps to float precision),
	 * the template or blueprint is put at each rounded position whose box does not touch the box of
	 * the last copy put; the stretch ends when a step takes the walk farther from the next point. The
	 * copies are turned by the stretch's main direction: none toward +x, one toward +z, two toward -x,
	 * three toward -z (the side with the larger step wins; x only when strictly larger).
	 */
	static final class PathIterator {
		/** What the walk puts down. */
		interface Placer {
			/** The template or blueprint turned left {@code turns} times, or null when there is none. */
			@Nullable Blueprint<?> blueprint(int turns);

			/** The build of a turned blueprint with its anchor at (x, y, z). */
			BlueprintBuild<Object> build(Blueprint<?> blueprint, int x, int y, int z);
		}

		private final List<Cell> path;
		private final int toIndex;
		private final Cell from;
		private final int toX;
		private final int toY;
		private final int toZ;
		private final double cx;
		private final double cy;
		private final double cz;
		private final int turns;
		/** The walked distance from the stretch's start. */
		private float ix;
		private float iy;
		private float iz;
		private double lastDistance;
		private Blueprint.@Nullable Box lastBox;

		/** The stretch from point {@code toIndex - 1} of the path to point {@code toIndex}. */
		PathIterator(List<Cell> path, int toIndex) {
			this.path = path;
			this.toIndex = toIndex;
			this.from = path.get(toIndex - 1);
			Cell to = path.get(toIndex);
			this.toX = to.x() - from.x();
			this.toY = to.y() - from.y();
			this.toZ = to.z() - from.z();
			double dx = toX;
			double dy = toY;
			double dz = toZ;
			double size = Math.sqrt(dx * dx + dy * dy + dz * dz);
			this.cx = dx / size / 10.0;
			this.cy = dy / size / 10.0;
			this.cz = dz / size / 10.0;
			this.lastDistance = distance();
			if (Math.abs(dx) > Math.abs(dz)) {
				this.turns = dx > 0 ? 0 : 2;
			} else {
				this.turns = dz > 0 ? 1 : 3;
			}
		}

		/** Left turns of the copies of this stretch. */
		int turns() {
			return turns;
		}

		/** Squared distance to the next point, in float steps as the original. */
		private double distance() {
			float ddx = ix - toX;
			float ddy = iy - toY;
			float ddz = iz - toZ;
			return ddx * ddx + ddy * ddy + ddz * ddz;
		}

		/** The next copy of the stretch, or null when the stretch is over (or there is nothing to build). */
		@Nullable BlueprintBuild<Object> next(Placer placer) {
			Blueprint<?> blueprint = placer.blueprint(turns);
			if (blueprint == null) {
				return null;
			}
			while (true) {
				int x = from.x() + Math.round(ix);
				int y = from.y() + Math.round(iy);
				int z = from.z() + Math.round(iz);
				Blueprint.Box box = blueprint.boxAt(x, y, z);
				if (lastBox == null || !touches(lastBox, box)) {
					lastBox = box;
					return placer.build(blueprint, x, y, z);
				}
				float nextX = (float) (ix + cx);
				float nextY = (float) (iy + cy);
				float nextZ = (float) (iz + cz);
				// a step that does not move would never end the walk: the stretch is over
				if (nextX == ix && nextY == iy && nextZ == iz) {
					return null;
				}
				ix = nextX;
				iy = nextY;
				iz = nextZ;
				double distance = distance();
				// a step that takes the walk farther (or a stretch of no length) ends it
				if (!(distance <= lastDistance)) {
					return null;
				}
				lastDistance = distance;
			}
		}

		/** The next stretch of the path, keeping the last box; null after the last point. */
		@Nullable PathIterator iterate() {
			if (toIndex + 1 >= path.size()) {
				return null;
			}
			PathIterator next = new PathIterator(path, toIndex + 1);
			next.lastBox = lastBox;
			return next;
		}

		/** Whether two boxes share a cell (both corners inclusive). */
		static boolean touches(Blueprint.Box a, Blueprint.Box b) {
			return a.xMax() >= b.xMin() && a.xMin() <= b.xMax() && a.yMax() >= b.yMin() && a.yMin() <= b.yMax()
					&& a.zMax() >= b.zMin() && a.zMin() <= b.zMax();
		}
	}
}
