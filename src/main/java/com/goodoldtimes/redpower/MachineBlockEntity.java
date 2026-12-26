package com.goodoldtimes.redpower;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntSupplier;

import com.goodoldtimes.redpower.MachineKind.Trait;
import com.goodoldtimes.redpower.machine.MachineBuffer;
import com.goodoldtimes.redpower.machine.MachineOutput;
import com.goodoldtimes.redpower.machine.MachineWorld;
import com.goodoldtimes.redpower.wiring.SignalNode;
import com.goodoldtimes.redpower.wiring.WireClass;
import com.goodoldtimes.redpower.wiring.WireMask;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.SignalGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What the item machines have in common ({@code docs/modpack/redpower-2-maquinas.md}): the flags, the clock, the queue
 * of what waits to go out, the output and the inventory. What a kind does is its {@link MachineWork}, which works through
 * the public methods here. The rotation is the {@link MachineBlock#FACING} of the block.
 *
 * <p>Saves {@code flags} (one bit per {@link Flag}), {@code due} (the time of the next tick asked for), {@code waiting}
 * and {@code plugged} (the queue, the next to leave first), the slots in the game's form and {@code work}.
 */
public final class MachineBlockEntity extends BlockEntity implements TubePort, Rotatable, WireWorld.PlainNode, ExtendedMenuProvider<MachineKind> {
	/** Their order is the order of the bits of the save. */
	public enum Flag {
		/** In the middle of its work: it is drawn otherwise and begins no other. */
		ACTIVE,
		/** The redstone it reads is on; for a kind that {@link Trait#EMITS}, it gives redstone. */
		POWERED,
		/** A half step of the work of some kinds. */
		DELAY,
		/** For the machines that run on blue electricity. */
		CHARGED
	}

	private static final String FLAGS = "flags";
	private static final String DUE = "due";
	private static final String WAITING = "waiting";
	private static final String PLUGGED = "plugged";
	private static final String WORK = "work";
	private static final Codec<MachineBuffer.Waiting<ItemStack>> WAITING_CODEC = RecordCodecBuilder.create(instance -> instance.group(
			ItemStack.CODEC.fieldOf("stack").forGetter(MachineBuffer.Waiting::stack),
			Codec.INT.optionalFieldOf("colour", 0).forGetter(MachineBuffer.Waiting::colour)
	).apply(instance, MachineBuffer.Waiting::new));

	private static final long NOT_SCHEDULED = -1;
	/** A tick due later than this was set by a clock that has gone back since. */
	private static final long LATEST = 1200;
	private static final int LAST_ROTATION = 5;
	/** The mode of an item that comes back to the machine that sent it. */
	private static final int RETURNING = 2;
	/** The mode of an item that a machine pushes into a tube. */
	private static final int PUSHED = 0;
	private static final int SEEKING = 1;
	/** The inventory is within reach while the player is this near to the centre of the block. */
	private static final double REACH_SQR = 8.0 * 8.0;

	private final MachineKind kind;
	private final MachineWork work;
	private final Set<Flag> flags = EnumSet.noneOf(Flag.class);
	private final MachineBuffer<ItemStack> buffer = new MachineBuffer<>(ItemStack::isEmpty);
	private final Inventory inventory;
	private long due = NOT_SCHEDULED;
	/** What came for the queue while it was sending, which may not change under it; null when it is not. */
	private @Nullable List<Runnable> meanwhile;
	/** The last stack that waited went whole where {@link MachineWork#putFirst} puts it. */
	private boolean wentFirst;

	public MachineBlockEntity(BlockPos pos, BlockState state) {
		super(RedPowerMachines.MACHINE_ENTITY, pos, state);
		kind = ((MachineBlock) state.getBlock()).kind();
		work = kind.work();
		inventory = new Inventory(work.slots());
	}

	public MachineKind kind() {
		return kind;
	}

	public MachineWork work() {
		return work;
	}

	/** Its level, on the server. */
	public ServerLevel server() {
		return (ServerLevel) level;
	}

	// ---- rotation ----

	/** The output face, 0-5. */
	public int rotation() {
		return outputFace().get3DDataValue();
	}

	public Direction outputFace() {
		return getBlockState().getValue(MachineBlock.FACING);
	}

	public Direction workFace() {
		return outputFace().getOpposite();
	}

	@Override
	public int maxRotation(int part, boolean sneaking) {
		return sneaking ? 0 : LAST_ROTATION;
	}

	@Override
	public int rotation(int part, boolean sneaking) {
		return sneaking ? 0 : rotation();
	}

	@Override
	public void rotate(int part, boolean sneaking, int rotation) {
		if (!sneaking && level instanceof ServerLevel server) {
			server.setBlock(worldPosition, getBlockState().setValue(MachineBlock.FACING, Direction.from3DDataValue(rotation)), Block.UPDATE_ALL);
			nodeChanged();
		}
	}

	// ---- flags ----

	/** The look of a machine changes the shape of nothing beside it; asked, the blocks around would come with their chunks. */
	private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	public boolean is(Flag flag) {
		return flags.contains(flag);
	}

	/** The block is drawn by it at once; for a kind that gives redstone, a change of {@link Flag#POWERED} is told around. */
	public void set(Flag flag, boolean on) {
		if (on ? !flags.add(flag) : !flags.remove(flag)) {
			return;
		}
		setChanged();
		if (!(level instanceof ServerLevel server) || isRemoved()) {
			return;
		}
		boolean emits = flag == Flag.POWERED && kind.has(Trait.EMITS);
		if (flag == Flag.ACTIVE || emits) {
			server.setBlock(worldPosition, getBlockState().setValue(emits ? MachineBlock.EMITTING : MachineBlock.ACTIVE, on), QUIETLY);
		}
		if (emits) {
			MicroHostBlockEntity.notifyAround(server, worldPosition, getBlockState().getBlock());
		}
	}

	// ---- the clock ----

	/** Asks for a tick of the work; of two asked for, the earliest is kept. */
	public void schedule(int ticks) {
		long time = level.getGameTime() + ticks;
		if (!isScheduled() || time < due) {
			due = time;
			setChanged();
		}
	}

	public boolean isScheduled() {
		return due != NOT_SCHEDULED;
	}

	void serverTick() {
		if (isScheduled()) {
			long now = level.getGameTime();
			if (due > now + LATEST) {
				due = now + LATEST;
				setChanged();
			} else if (due <= now) {
				due = NOT_SCHEDULED;
				setChanged();
				work.tick(this);
			}
		}
		if (!isRemoved()) {
			work.everyTick(this);
		}
	}

	/** One round of what waits: it leaves, as far as it is taken, and the next round is asked for; with nothing left to do, it rests once the redstone is off. */
	public void cycle() {
		int next = whileSending(() -> buffer.cycle(this::putOut));
		if (next != MachineBuffer.REST) {
			schedule(next);
		} else if (!is(Flag.POWERED)) {
			set(Flag.ACTIVE, false);
		}
	}

	// ---- redstone ----

	void neighbourChanged() {
		work.noticed(this, isFed());
	}

	private boolean isFed() {
		Around around = new Around(new LoadedLevel(level));
		for (Direction side : Direction.values()) {
			if (!(side == workFace() && kind.has(Trait.WORK_FACE_APART)) && around.hasSignal(worldPosition.relative(side), side)) {
				return true;
			}
		}
		return false;
	}

	/** The signals of the blocks around, as far as their chunks are there. */
	private record Around(LoadedLevel level) implements SignalGetter {
		@Override
		public BlockState getBlockState(BlockPos pos) {
			return level.getBlockState(pos);
		}

		@Override
		public FluidState getFluidState(BlockPos pos) {
			return level.getFluidState(pos);
		}

		@Override
		public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
			return level.getBlockEntity(pos);
		}

		@Override
		public int getHeight() {
			return level.getHeight();
		}

		@Override
		public int getMinY() {
			return level.getMinY();
		}
	}

	/** What it is to wires changed: the wire network looks again, and then the blocks around are told. */
	public void nodeChanged() {
		if (level instanceof ServerLevel server) {
			WireWorld.plainNodeChanged(server, worldPosition);
		}
	}

	@Override
	public @Nullable SignalNode signalNode() {
		SignalNode own = work.node(this);
		return own == null && kind.has(Trait.WORK_FACE_APART) ? new FiveFaces(rotation() ^ 1) : own;
	}

	/** A machine that wires join as they do any source of the game, but not on its work face. It reads the game's redstone, so it gives and hears nothing here. */
	private record FiveFaces(int workFace) implements SignalNode {
		@Override
		public int offered() {
			return (WireMask.ALL_EDGES | WireMask.ALL_CENTRES) & ~WireMask.toward(workFace);
		}

		@Override
		public int connectClass(int face) {
			return WireClass.REDSTONE;
		}

		@Override
		public int cornerMode() {
			return 0;
		}

		@Override
		public int powering(int channel) {
			return 0;
		}

		@Override
		public void inputChanged() {
		}
	}

	// ---- what waits to go out ----

	/** Puts a stack behind all that waits. {@link #drain} sends it. */
	public void queue(ItemStack stack, int colour) {
		change(() -> buffer.add(stack, colour), stack);
	}

	/** Puts the drops of a block before all that waits; the last one leaves first. */
	public void queueDrops(List<ItemStack> drops) {
		List<ItemStack> some = drops.stream().filter(drop -> !drop.isEmpty()).toList();
		if (!some.isEmpty()) {
			change(() -> buffer.addDrops(some), some.getFirst());
		}
	}

	private void change(Runnable change, ItemStack stack) {
		if (stack.isEmpty()) {
			return;
		}
		if (meanwhile != null) {
			meanwhile.add(change);
		} else {
			change.run();
		}
		setChanged();
	}

	/** Sends what can leave now: all of it, or one stack while it is plugged. */
	public void drain() {
		whileSending(() -> {
			buffer.drain(this::putOut);
			return MachineBuffer.REST;
		});
	}

	/** What comes for the queue meanwhile is added afterwards, and leaves with the next tick. */
	private int whileSending(IntSupplier sending) {
		if (meanwhile != null) {
			return MachineBuffer.PLUGGED_DELAY;
		}
		meanwhile = new ArrayList<>();
		try {
			int next;
			do {
				wentFirst = false;
				next = sending.getAsInt();
			} while (wentFirst && !buffer.isEmpty());
			return next;
		} finally {
			List<Runnable> came = meanwhile;
			meanwhile = null;
			came.forEach(Runnable::run);
			if (!came.isEmpty()) {
				schedule(MachineBuffer.EMPTIED_DELAY);
			}
			setChanged();
		}
	}

	private ItemStack putOut(ItemStack stack, int colour) {
		ItemStack left = work.putFirst(this, stack);
		wentFirst = left.isEmpty();
		return wentFirst ? left : work.putOut(this, left, colour);
	}

	public boolean isWaiting() {
		return !buffer.isEmpty();
	}

	/** The last thing sent was refused, or came back. */
	public boolean isPlugged() {
		return buffer.plugged();
	}

	/**
	 * Sends a stack out by the output face: to a tube, to an inventory or into the air.
	 *
	 * @param colour 0 for none, 1-16 for painted
	 * @return what is left of it; empty when it was sent
	 */
	public ItemStack send(ItemStack stack, int colour) {
		return MachineOutput.send(new Front(server()), worldPosition, rotation(), stack, colour);
	}

	/** The cell in front of the output. In a chunk that is not there it is a solid block. */
	private record Front(ServerLevel level) implements MachineWorld<BlockPos, ItemStack> {
		private @Nullable BlockPos there(BlockPos cell, int side) {
			BlockPos front = cell.relative(Direction.from3DDataValue(side));
			return LoadedLevel.isThere(level, front) ? front : null;
		}

		@Override
		public boolean isEmpty(ItemStack stack) {
			return stack.isEmpty();
		}

		@Override
		public ItemStack nothing() {
			return ItemStack.EMPTY;
		}

		@Override
		public ItemStack enterTube(BlockPos cell, int side, ItemStack stack, int colour) {
			BlockPos front = there(cell, side);
			TubePort port = front == null ? null : TubePort.LOOKUP.find(level, front, null);
			if (port == null) {
				return stack;
			}
			Travel travel = new Travel();
			travel.stack = stack;
			travel.colour = colour;
			travel.mode = SEEKING;
			return port.hasRoute(side ^ 1, travel) && port.enter(side ^ 1, PUSHED, travel) ? ItemStack.EMPTY : travel.stack;
		}

		@Override
		public ItemStack insert(BlockPos cell, int side, ItemStack stack) {
			BlockPos front = there(cell, side);
			Storage<ItemVariant> storage = front == null ? null : ItemStorage.SIDED.find(level, front, Direction.from3DDataValue(side ^ 1));
			return MachineBlockEntity.insert(storage, stack);
		}

		@Override
		public boolean holdsItems(BlockPos cell, int side) {
			BlockPos front = there(cell, side);
			return front != null && MachineBlockEntity.holdsItems(level, front, Direction.from3DDataValue(side ^ 1));
		}

		@Override
		public boolean isSolid(BlockPos cell, int side) {
			BlockPos front = there(cell, side);
			return front == null || level.getBlockState(front).isFaceSturdy(level, front, Direction.from3DDataValue(side ^ 1));
		}

		@Override
		public void throwOut(BlockPos cell, int side, ItemStack stack, double speed, int pickupDelay) {
			Direction out = Direction.from3DDataValue(side);
			Vec3 at = Vec3.atCenterOf(cell.relative(out));
			ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, stack, out.getStepX() * speed, out.getStepY() * speed, out.getStepZ() * speed);
			item.setPickUpDelay(pickupDelay);
			level.addFreshEntity(item);
		}
	}

	/** Fills the stacks that are there first, and then the empty slots; two stacks that differ in any data are never one. Answers what is left. */
	static ItemStack insert(@Nullable Storage<ItemVariant> storage, ItemStack stack) {
		if (storage == null || stack.isEmpty()) {
			return stack;
		}
		try (Transaction transaction = Transaction.openOuter()) {
			long moved = StorageUtil.tryInsertStacking(storage, ItemVariant.of(stack), stack.getCount(), transaction);
			transaction.commit();
			return stack.copyWithCount(stack.getCount() - (int) moved);
		}
	}

	/** Whether a block that is there is a tube, a machine that tubes join or an inventory, even one that shows nothing by this face. */
	static boolean holdsItems(ServerLevel level, BlockPos pos, Direction face) {
		return TubePort.LOOKUP.find(level, pos, null) != null || ItemStorage.SIDED.find(level, pos, face) != null
				|| level.getBlockEntity(pos) instanceof Container;
	}

	/**
	 * The box before one of its faces.
	 *
	 * @param aside how far it goes to each side of the middle of the face
	 * @param from  how far outside the face it begins, and {@code to} where it ends
	 */
	public AABB before(Direction face, double aside, double from, double to) {
		Vec3 out = face.getUnitVec3();
		Vec3 middle = Vec3.atCenterOf(worldPosition).add(out.scale(0.5));
		Vec3 wide = new Vec3(face.getStepX() == 0 ? aside : 0, face.getStepY() == 0 ? aside : 0, face.getStepZ() == 0 ? aside : 0);
		return new AABB(middle.add(out.scale(from)).subtract(wide), middle.add(out.scale(to)).add(wide));
	}

	// ---- tubes ----

	@Override
	public int sides() {
		return work.tubeSides(this);
	}

	@Override
	public int tubeClass() {
		return 0;
	}

	@Override
	public boolean routes() {
		return false;
	}

	private boolean isReturn(int side, int mode) {
		return side == rotation() && mode == RETURNING;
	}

	@Override
	public boolean canEnter(int side, int mode, Travel item) {
		return isReturn(side, mode) || work.canEnter(this, side, mode, item);
	}

	@Override
	public boolean enter(int side, int mode, Travel item) {
		if (!isReturn(side, mode)) {
			return work.enter(this, side, mode, item);
		}
		change(() -> buffer.addReturned(item.stack, item.colour), item.stack);
		set(Flag.ACTIVE, true);
		schedule(MachineBuffer.EMPTIED_DELAY);
		return true;
	}

	@Override
	public int weight(int side, int mode) {
		return isReturn(side, mode) ? buffer.size() : 0;
	}

	// ---- the slots ----

	/** Its slots, as many as {@link MachineWork#slots}. */
	public SimpleContainer inventory() {
		return inventory;
	}

	/** What a face shows to what moves items; null for a machine with no slot. */
	@Nullable Storage<ItemVariant> storage(@Nullable Direction side) {
		return inventory.getContainerSize() == 0 ? null : ContainerStorage.of(inventory, side);
	}

	private final class Inventory extends SimpleContainer implements WorldlyContainer {
		private Inventory(int size) {
			super(size);
		}

		@Override
		public void setChanged() {
			super.setChanged();
			MachineBlockEntity.this.setChanged();
		}

		@Override
		public boolean stillValid(Player player) {
			return !isRemoved() && player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= REACH_SQR;
		}

		@Override
		public int[] getSlotsForFace(Direction side) {
			return work.slotsOf(MachineBlockEntity.this, side.get3DDataValue());
		}

		@Override
		public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
			return true;
		}

		@Override
		public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
			return true;
		}
	}

	// ---- the screen ----

	@Override
	public Component getDisplayName() {
		return getBlockState().getBlock().getName();
	}

	/** Null for a machine with no screen. */
	@Override
	public @Nullable AbstractContainerMenu createMenu(int containerId, net.minecraft.world.entity.player.Inventory inventory, Player player) {
		return work.layout() == null ? null : MachineMenu.server(containerId, inventory, this, work);
	}

	@Override
	public MachineKind getScreenOpeningData(ServerPlayer player) {
		return kind;
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		buffer.waiting().forEach(waiting -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), waiting.stack()));
		Containers.dropContents(level, pos, inventory);
	}

	// ---- the save ----

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		int bits = 0;
		for (Flag flag : flags) {
			bits |= 1 << flag.ordinal();
		}
		output.putInt(FLAGS, bits);
		output.putLong(DUE, due);
		ValueOutput.TypedOutputList<MachineBuffer.Waiting<ItemStack>> waiting = output.list(WAITING, WAITING_CODEC);
		buffer.waiting().forEach(waiting::add);
		output.putBoolean(PLUGGED, buffer.plugged());
		ContainerHelper.saveAllItems(output, inventory.getItems(), false);
		work.save(output.child(WORK));
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		int bits = input.getIntOr(FLAGS, 0);
		flags.clear();
		for (Flag flag : Flag.values()) {
			if ((bits >> flag.ordinal() & 1) != 0) {
				flags.add(flag);
			}
		}
		due = input.getLongOr(DUE, NOT_SCHEDULED);
		buffer.restore(input.listOrEmpty(WAITING, WAITING_CODEC).stream().toList(), input.getBooleanOr(PLUGGED, false));
		inventory.getItems().clear();
		ContainerHelper.loadAllItems(input, inventory.getItems());
		work.load(input.childOrEmpty(WORK));
	}
}
