package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.factory.DigKind;
import com.goodoldtimes.buildcraft.factory.MachineOutput;
import com.goodoldtimes.buildcraft.factory.QuarryArea;
import com.goodoldtimes.buildcraft.factory.QuarryArea.Cell;
import com.goodoldtimes.buildcraft.factory.QuarryArm;
import com.goodoldtimes.buildcraft.factory.QuarryFrameBuild;
import com.goodoldtimes.buildcraft.factory.QuarryScan;
import com.goodoldtimes.buildcraft.gate.GateMachine;
import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The quarry in the world: one MJ store, found by the MJ lookup on every face, and the four rules
 * of the quarry run over the level. On its first server tick the quarry takes the default box
 * behind its front; in the {@link Phase#FRAME} phase the store runs {@link QuarryFrameBuild} and
 * the queued action is carried out; once the frame is done the store takes the digging values and
 * the {@link Phase#DIG} phase runs {@link QuarryScan} and {@link QuarryArm}. It works only on ticks
 * when every chunk of its box is loaded and waits otherwise, so no cell is ever passed over for
 * being out of reach. A quarry loaded in the dig phase with a piece of its frame missing goes
 * through the frame phase again, its arm and its scan kept as they were.
 *
 * <p>The client gets the phase, the box, the head, the target and the cell at the head of the
 * frame queue, for drawing.
 */
public class QuarryBlockEntity extends BlockEntity implements GateMachine {
	/**
	 * The radius of the chunk tickets: level 31, entity ticking, the level of the game's own forced
	 * chunks; the rings around come loaded too.
	 */
	public static final int TICKET_RADIUS = 2;
	/** World ticks between two renewals of the tickets of a working quarry. */
	static final int TICKET_RENEW_PERIOD = 100;
	/** Server ticks in a row with no MJ received and no work done after which a quarry lets its chunks go: 5 minutes. */
	public static final int IDLE_RELEASE_TICKS = 6000;
	/** World ticks between two syncs of a moving head. */
	static final int HEAD_SYNC_PERIOD = 2;

	private static final String BOX_TAG = "box";
	private static final String PHASE_TAG = "phase";
	private static final String FRAME_CLEAR_TAG = "frameClear";
	private static final String FRAME_BUILD_TAG = "frameBuild";
	private static final String FRAME_WAIT_TAG = "frameWait";
	private static final String FRAME_QUEUE_TAG = "frameQueue";
	private static final String SCAN_LAYER_TAG = "scanLayer";
	private static final String SCAN_INDEX_TAG = "scanIndex";
	private static final String SCAN_BLOCKED_TAG = "scanBlocked";
	private static final String HEAD_X_TAG = "headX";
	private static final String HEAD_Y_TAG = "headY";
	private static final String HEAD_Z_TAG = "headZ";
	private static final String AIM_X_TAG = "aimX";
	private static final String AIM_Y_TAG = "aimY";
	private static final String AIM_Z_TAG = "aimZ";
	private static final String ANGLE_TAG = "angle";
	private static final String MOVING_XZ_TAG = "movingXZ";
	private static final String MOVING_Y_TAG = "movingY";
	private static final String DIGGING_TAG = "digging";
	private static final String IN_PROCESS_TAG = "inProcess";
	private static final String TARGET_TAG = "target";
	private static final String QUEUED_TAG = "queued";
	/** Update tag only: how many actions the frame queue holds; absent outside the frame phase. */
	private static final String QUEUE_SIZE_TAG = "queue_size";
	/** Values saved per queued frame action: kind, x, y, z. */
	private static final int QUEUE_STRIDE = 4;
	private static final Codec<List<Long>> LONGS = Codec.LONG.listOf();

	/** The two phases of the quarry's work. */
	public enum Phase {
		/** Emptying the box and standing the frame. */
		FRAME,
		/** Digging inside the frame. */
		DIG
	}

	private final MjBuffer buffer = new MjBuffer(QuarryArm.BUILD_MIN_RECEIVED, QuarryArm.BUILD_MAX_RECEIVED,
			QuarryArm.BUILD_ACTIVATION, QuarryArm.CAPACITY);
	private final MjReceiver receiver = FactoryMachine.receiver(buffer, this::powerRequest);

	private @Nullable QuarryArea box;
	private Phase phase = Phase.FRAME;
	private @Nullable QuarryFrameBuild frame;
	private @Nullable QuarryScan scan;
	private @Nullable QuarryArm arm;
	/** A scan read from the save, built on the first server tick, when the world's height is known. */
	private @Nullable LoadedScan loadedScan;
	/** Loaded in the dig phase, the frame not looked at yet: done on the first tick the box is loaded. */
	private boolean frameUnchecked;

	/** What the client draws; on the server, what was last sent. */
	private double headX;
	private double headY;
	private double headZ;
	private @Nullable Cell target;
	private @Nullable Cell queuedCell;
	private int queuedCount;
	private long lastHeadSync;
	private @Nullable Phase syncedPhase;
	private @Nullable QuarryArea syncedBox;
	/** Whether this load of the block entity already set its tickets once. */
	private boolean ticketsSet;
	private boolean ticketsHeld;
	/** Ticks in a row with no MJ received and no work done. Never saved: a load starts from 0. */
	private int idleTicks;
	/** How many of them let the tickets go. Never saved. */
	private int idleReleaseTicks = IDLE_RELEASE_TICKS;
	/** What the store held at the end of the last tick: more than that at the start of the next one was received. */
	private float storedAfterTick;

	private record LoadedScan(int layer, int index, long[] blocked) {
	}

	public QuarryBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftFactory.QUARRY_BLOCK_ENTITY, pos, state);
	}

	/** What the MJ lookup finds on every face: the store, asking power pipes for MJ only while the quarry works. */
	public MjReceiver mjReceiver() {
		return receiver;
	}

	public MjBuffer buffer() {
		return buffer;
	}

	/** The box, or null before the first server tick. */
	public @Nullable QuarryArea box() {
		return box;
	}

	public Phase phase() {
		return phase;
	}

	/** The arm's head, in the dig phase. */
	public double headX() {
		return headX;
	}

	public double headY() {
		return headY;
	}

	public double headZ() {
		return headZ;
	}

	/** The cell the arm is going to dig, or null. */
	public @Nullable Cell target() {
		return target;
	}

	/** The cell of the action at the head of the frame queue, or null. */
	public @Nullable Cell queuedCell() {
		return queuedCell;
	}

	/** How many actions the frame queue holds, as last sent: 0 to {@link QuarryFrameBuild#MAX_QUEUED}, 0 outside the frame phase. */
	public int queuedCount() {
		return queuedCount;
	}

	/** Whether the quarry has work left: the frame phase, or digging with blocks left to find. */
	public boolean working() {
		return phase == Phase.FRAME || (arm != null && arm.digging());
	}

	/** The machine triggers read {@link #working()}: the frame phase counts, as in the original. */
	@Override
	public boolean gateActive() {
		return working();
	}

	/** Whether the quarry holds its chunk tickets now (server). */
	public boolean ticketsHeld() {
		return ticketsHeld;
	}

	/** Only the gametests use this: a shorter wait than {@link #IDLE_RELEASE_TICKS} for this quarry. Never saved nor synced. */
	public void setIdleReleaseTicks(int ticks) {
		this.idleReleaseTicks = ticks;
	}

	/** The store's maximum while working, nothing once the quarry is done. */
	private int powerRequest() {
		return working() ? buffer.maxReceived() : 0;
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, QuarryBlockEntity quarry) {
		if (level instanceof ServerLevel serverLevel) {
			quarry.tick(serverLevel, state);
		}
	}

	private void tick(ServerLevel level, BlockState state) {
		if (box == null) {
			// the marks beside the quarry give the box; they leave the world even when too small for it
			Direction looking = state.getValue(QuarryBlock.FACING).getOpposite();
			// a quarry outside a loaded chunk asks no neighbour: reading one would load its chunk
			AreaProvider marks = level.isLoaded(worldPosition) ? AreaProvider.nearby(level, worldPosition) : null;
			box = QuarryArea.fromMarks(marks == null ? null : marks.box(), worldPosition.getX(), worldPosition.getY(),
					worldPosition.getZ(), QuarryArea.Looking.of(looking.getStepX(), looking.getStepZ()));
			if (marks != null) {
				marks.removeFromWorld();
			}
			phase = Phase.FRAME;
			frame = new QuarryFrameBuild(box);
			setChanged();
		}
		if (phase == Phase.FRAME && frame == null) {
			frame = new QuarryFrameBuild(box);
		}
		if (phase == Phase.DIG) {
			ensureDigRules(level);
		}
		float storedBefore = buffer.stored();
		boolean active = storedBefore > storedAfterTick;
		boolean loaded = boxLoaded(level);
		if (loaded) {
			WorldCells cells = new WorldCells(level);
			if (frameUnchecked) {
				frameUnchecked = false;
				if (QuarryFrameBuild.pieceMissing(box, cells)) {
					mendFrame();
				}
			}
			boolean[] worked = new boolean[1];
			buffer.tick(level.getGameTime(), () -> worked[0] = work(level, cells));
			active |= worked[0];
			if (phase == Phase.FRAME) {
				// the queue empties without MJ: still work
				active |= frame.head() != null;
				QuarryFrameBuild.Action action = frame.tick(cells);
				if (action != null) {
					carryOut(level, action);
				}
			} else {
				float storedBeforeMove = buffer.stored();
				Cell reached = arm.tick(buffer);
				active |= buffer.stored() < storedBeforeMove;
				if (reached != null) {
					dig(level, reached);
				}
			}
		} else {
			// waits, without passing over a cell it cannot read; the store only fills and loses
			buffer.tick(level.getGameTime());
		}
		if (buffer.stored() != storedBefore) {
			setChanged();
		}
		storedAfterTick = buffer.stored();
		idleTicks = active ? 0 : Math.min(idleTicks + 1, idleReleaseTicks);
		updateTickets(level, loaded);
		sync(level, state);
	}

	/**
	 * Whether every chunk of the box, and the quarry's own, is loaded. The frame lists and the scan
	 * are walked once and saved, so a cell read in a chunk that is not there would be passed over
	 * (or its column closed) for good: the quarry works only when this holds.
	 */
	boolean boxLoaded(ServerLevel level) {
		for (QuarryArea.Chunk chunk : box.chunks(worldPosition.getX(), worldPosition.getZ())) {
			if (!level.hasChunk(chunk.x(), chunk.z())) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Whether the quarry has a use for its chunks: while it works, and until the head is home once it
	 * is done. Without energy it lets them go all the same, see {@link #updateTickets}.
	 */
	public boolean holdsChunks() {
		return phase == Phase.FRAME || (arm != null && (arm.digging() || arm.inProcess()));
	}

	/**
	 * The first tick of a load adds the tickets when the quarry holds its chunks and removes them
	 * otherwise; then a holding quarry adds them again every {@link #TICKET_RENEW_PERIOD} ticks, and
	 * at once on a tick it finds a chunk of its box not loaded (a neighbour quarry that finished
	 * or was broken may have taken a shared ticket); a quarry that stops holding removes them. After
	 * {@link #IDLE_RELEASE_TICKS} ticks with no MJ received and no work done it stops holding, its
	 * work left as it is, and the first tick with MJ again adds them back.
	 */
	private void updateTickets(ServerLevel level, boolean boxLoaded) {
		boolean hold = holdsChunks() && idleTicks < idleReleaseTicks;
		if (!ticketsSet) {
			ticketsSet = true;
			setTickets(level, hold);
		} else if (hold && (!ticketsHeld || !boxLoaded || level.getGameTime() % TICKET_RENEW_PERIOD == 0)) {
			setTickets(level, true);
		} else if (!hold && ticketsHeld) {
			setTickets(level, false);
		}
	}

	private void setTickets(ServerLevel level, boolean held) {
		for (QuarryArea.Chunk chunk : box.chunks(worldPosition.getX(), worldPosition.getZ())) {
			ChunkPos pos = new ChunkPos(chunk.x(), chunk.z());
			if (held) {
				level.getChunkSource().addTicketWithRadius(BuildCraftFactory.QUARRY_TICKET, pos, TICKET_RADIUS);
			} else {
				level.getChunkSource().removeTicketWithRadius(BuildCraftFactory.QUARRY_TICKET, pos, TICKET_RADIUS);
			}
		}
		ticketsHeld = held;
	}

	/**
	 * The quarry is broken: it lets its chunks go; the frame stays. Not in {@code setRemoved},
	 * which also runs when the chunk unloads.
	 */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level instanceof ServerLevel serverLevel && box != null) {
			setTickets(serverLevel, false);
		}
	}

	/** The work of one working tick of the store; whether anything was done. */
	private boolean work(ServerLevel level, WorldCells cells) {
		if (phase == Phase.FRAME) {
			if (!frame.done()) {
				return frame.work(buffer, cells);
			}
			startDigging(level);
		}
		return arm.work(scan, cells);
	}

	/** Back to the frame phase, with its store values; the arm and the scan wait as they are. */
	private void mendFrame() {
		phase = Phase.FRAME;
		frame = new QuarryFrameBuild(box);
		buffer.reconfigure(QuarryArm.BUILD_MIN_RECEIVED, QuarryArm.BUILD_MAX_RECEIVED, QuarryArm.BUILD_ACTIVATION);
		setChanged();
	}

	/** The frame is done: the store takes the digging values and the arm starts, or goes on after a mend. */
	private void startDigging(ServerLevel level) {
		phase = Phase.DIG;
		frame = null;
		buffer.reconfigure(QuarryArm.DIG_MIN_RECEIVED, QuarryArm.DIG_MAX_RECEIVED, QuarryArm.DIG_ACTIVATION);
		ensureDigRules(level);
		setChanged();
	}

	private void ensureDigRules(ServerLevel level) {
		if (arm == null) {
			arm = new QuarryArm(box, worldPosition.getY());
			arm.start();
		}
		if (scan == null) {
			scan = loadedScan == null ? new QuarryScan(box, worldPosition.getY(), level.getMinY())
					: new QuarryScan(box, level.getMinY(), loadedScan.layer(), loadedScan.index(), loadedScan.blocked());
			loadedScan = null;
		}
	}

	/**
	 * A frame action: a clearing or an emptying makes the cell air with no drops (a fluid too,
	 * which {@code removeBlock} would leave); a placing puts the frame.
	 */
	private void carryOut(ServerLevel level, QuarryFrameBuild.Action action) {
		BlockPos pos = new BlockPos(action.x(), action.y(), action.z());
		if (!level.isLoaded(pos)) {
			return;
		}
		BlockState placed = action.kind() == QuarryFrameBuild.Kind.PLACE_FRAME ? BuildCraftFactory.FRAME.defaultBlockState()
				: Blocks.AIR.defaultBlockState();
		level.setBlock(pos, placed, Block.UPDATE_ALL);
		setChanged();
	}

	/** The head reached {@code cell}: a solid block is dug and handed out; a blocking one closes its column. */
	private void dig(ServerLevel level, Cell cell) {
		BlockPos pos = new BlockPos(cell.x(), cell.y(), cell.z());
		DigKind kind = FactoryMachine.digKind(level, pos);
		if (kind == DigKind.BLOCKING) {
			scan.markBlocking(cell.x(), cell.z());
		} else if (kind == DigKind.SOLID) {
			List<ItemStack> drops = FactoryMachine.drops(level, pos);
			MachineOutput<ItemStack> output = FactoryMachine.output(level);
			MachineOutput.Site<ItemStack> site = FactoryMachine.site(level, worldPosition);
			for (ItemStack stack : drops) {
				if (!stack.isEmpty()) {
					output.deliver(site, stack);
				}
			}
			level.removeBlock(pos, false);
		}
		setChanged();
	}

	/**
	 * Sends the drawn state when it changed: at once for the phase, the box, the target, the
	 * queued cell and the queue's size, at most every {@link #HEAD_SYNC_PERIOD} ticks for a moving head.
	 */
	private void sync(ServerLevel level, BlockState state) {
		double newHeadX = arm == null ? 0 : arm.headX();
		double newHeadY = arm == null ? 0 : arm.headY();
		double newHeadZ = arm == null ? 0 : arm.headZ();
		Cell newTarget = arm == null ? null : arm.target();
		Cell newQueued = frame == null ? null : cellOf(frame.head());
		int newQueuedCount = phase == Phase.FRAME && frame != null ? frame.queued().size() : 0;
		boolean headMoved = newHeadX != headX || newHeadY != headY || newHeadZ != headZ;
		boolean changed = !Objects.equals(newTarget, target) || !Objects.equals(newQueued, queuedCell)
				|| newQueuedCount != queuedCount || phase != syncedPhase || box != syncedBox;
		long time = level.getGameTime();
		if (!changed && !(headMoved && time - lastHeadSync >= HEAD_SYNC_PERIOD)) {
			return;
		}
		headX = newHeadX;
		headY = newHeadY;
		headZ = newHeadZ;
		target = newTarget;
		queuedCell = newQueued;
		queuedCount = newQueuedCount;
		syncedPhase = phase;
		syncedBox = box;
		lastHeadSync = time;
		level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		box = input.getIntArray(BOX_TAG).filter(values -> values.length == 6)
				.map(v -> new QuarryArea(v[0], v[1], v[2], v[3], v[4], v[5])).orElse(null);
		phase = "DIG".equals(input.getStringOr(PHASE_TAG, "FRAME")) ? Phase.DIG : Phase.FRAME;
		headX = input.getDoubleOr(HEAD_X_TAG, 0);
		headY = input.getDoubleOr(HEAD_Y_TAG, 0);
		headZ = input.getDoubleOr(HEAD_Z_TAG, 0);
		target = cell(input.getIntArray(TARGET_TAG).orElse(null));
		queuedCell = cell(input.getIntArray(QUEUED_TAG).orElse(null));
		queuedCount = input.getIntOr(QUEUE_SIZE_TAG, 0);
		if (box == null || Float.isNaN(input.getFloatOr(FactoryMachine.MJ_TAG, Float.NaN))) {
			// nothing worked yet, or the client's update, which holds the drawn state only
			return;
		}
		if (phase == Phase.FRAME) {
			frame = new QuarryFrameBuild(box, input.getIntOr(FRAME_CLEAR_TAG, 0), input.getIntOr(FRAME_BUILD_TAG, 0),
					queue(input.getIntArray(FRAME_QUEUE_TAG).orElse(new int[0])), input.getIntOr(FRAME_WAIT_TAG, 0));
		} else {
			buffer.reconfigure(QuarryArm.DIG_MIN_RECEIVED, QuarryArm.DIG_MAX_RECEIVED, QuarryArm.DIG_ACTIVATION);
			frameUnchecked = true;
		}
		// a frame phase saved with an arm is a mend: the arm waits for its end
		if (phase == Phase.DIG || !Double.isNaN(input.getDoubleOr(AIM_X_TAG, Double.NaN))) {
			arm = new QuarryArm(box, worldPosition.getY(), new QuarryArm.Saved(headX, headY, headZ,
					input.getDoubleOr(AIM_X_TAG, headX), input.getDoubleOr(AIM_Y_TAG, headY), input.getDoubleOr(AIM_Z_TAG, headZ),
					input.getDoubleOr(ANGLE_TAG, 0), input.getBooleanOr(MOVING_XZ_TAG, false), input.getBooleanOr(MOVING_Y_TAG, false),
					input.getBooleanOr(DIGGING_TAG, false), input.getBooleanOr(IN_PROCESS_TAG, false), target));
			input.getInt(SCAN_LAYER_TAG).ifPresent(layer -> loadedScan = new LoadedScan(layer, input.getIntOr(SCAN_INDEX_TAG, 0),
					input.read(SCAN_BLOCKED_TAG, LONGS).orElse(List.of()).stream().mapToLong(Long::longValue).toArray()));
		}
		FactoryMachine.loadMj(input, buffer);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		FactoryMachine.saveMj(output, buffer);
		if (box == null) {
			return;
		}
		QuarryFrameBuild.Action head = frame == null ? null : frame.head();
		if (arm == null) {
			writeDrawn(output, 0, 0, 0, null, cellOf(head));
		} else {
			writeDrawn(output, arm.headX(), arm.headY(), arm.headZ(), arm.target(), cellOf(head));
		}
		if (frame != null) {
			output.putInt(FRAME_CLEAR_TAG, frame.clearIndex());
			output.putInt(FRAME_BUILD_TAG, frame.buildIndex());
			output.putInt(FRAME_WAIT_TAG, frame.waitTicks());
			output.putIntArray(FRAME_QUEUE_TAG, queueValues(frame.queued()));
		}
		if (arm != null) {
			QuarryArm.Saved saved = arm.saved();
			output.putDouble(AIM_X_TAG, saved.targetX());
			output.putDouble(AIM_Y_TAG, saved.targetY());
			output.putDouble(AIM_Z_TAG, saved.targetZ());
			output.putDouble(ANGLE_TAG, saved.angle());
			output.putBoolean(MOVING_XZ_TAG, saved.movingXZ());
			output.putBoolean(MOVING_Y_TAG, saved.movingY());
			output.putBoolean(DIGGING_TAG, saved.digging());
			output.putBoolean(IN_PROCESS_TAG, saved.inProcess());
		}
		if (scan != null) {
			output.putInt(SCAN_LAYER_TAG, scan.layer());
			output.putInt(SCAN_INDEX_TAG, scan.index());
			output.store(SCAN_BLOCKED_TAG, LONGS, Arrays.stream(scan.blockedColumns()).boxed().toList());
		} else if (loadedScan != null) {
			output.putInt(SCAN_LAYER_TAG, loadedScan.layer());
			output.putInt(SCAN_INDEX_TAG, loadedScan.index());
			output.store(SCAN_BLOCKED_TAG, LONGS, Arrays.stream(loadedScan.blocked()).boxed().toList());
		}
	}

	/** The box, the phase, the head, the target and the queued cell, as the client reads them. */
	private void writeDrawn(ValueOutput output, double x, double y, double z, @Nullable Cell drawnTarget, @Nullable Cell queued) {
		output.putIntArray(BOX_TAG, new int[] {box.xMin(), box.yMin(), box.zMin(), box.xMax(), box.yMax(), box.zMax()});
		output.putString(PHASE_TAG, phase.name());
		output.putDouble(HEAD_X_TAG, x);
		output.putDouble(HEAD_Y_TAG, y);
		output.putDouble(HEAD_Z_TAG, z);
		if (drawnTarget != null) {
			output.putIntArray(TARGET_TAG, values(drawnTarget));
		}
		if (queued != null) {
			output.putIntArray(QUEUED_TAG, values(queued));
		}
	}

	private static @Nullable Cell cellOf(QuarryFrameBuild.@Nullable Action action) {
		return action == null ? null : new Cell(action.x(), action.y(), action.z());
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			if (box != null) {
				writeDrawn(output, headX, headY, headZ, target, queuedCell);
				if (phase == Phase.FRAME) {
					output.putInt(QUEUE_SIZE_TAG, queuedCount);
				}
			}
			return output.buildResult();
		}
	}

	private static int[] values(Cell cell) {
		return new int[] {cell.x(), cell.y(), cell.z()};
	}

	private static @Nullable Cell cell(int @Nullable [] values) {
		return values == null || values.length != 3 ? null : new Cell(values[0], values[1], values[2]);
	}

	private static int[] queueValues(List<QuarryFrameBuild.Action> queued) {
		int[] values = new int[queued.size() * QUEUE_STRIDE];
		for (int i = 0; i < queued.size(); i++) {
			QuarryFrameBuild.Action action = queued.get(i);
			values[i * QUEUE_STRIDE] = action.kind().ordinal();
			values[i * QUEUE_STRIDE + 1] = action.x();
			values[i * QUEUE_STRIDE + 2] = action.y();
			values[i * QUEUE_STRIDE + 3] = action.z();
		}
		return values;
	}

	private static List<QuarryFrameBuild.Action> queue(int[] values) {
		QuarryFrameBuild.Kind[] kinds = QuarryFrameBuild.Kind.values();
		List<QuarryFrameBuild.Action> queued = new ArrayList<>();
		for (int i = 0; i + QUEUE_STRIDE <= values.length; i += QUEUE_STRIDE) {
			int kind = values[i];
			if (kind >= 0 && kind < kinds.length) {
				queued.add(new QuarryFrameBuild.Action(kinds[kind], values[i + 1], values[i + 2], values[i + 3]));
			}
		}
		return queued;
	}

	/** The level's cells as the rules read them; read only while {@link #boxLoaded} holds. */
	private record WorldCells(ServerLevel level) implements QuarryFrameBuild.Cells, QuarryScan.Cells {
		/**
		 * Above the build height (a quarry near the top: the search starts three above it) is
		 * empty sky, not a block that would close the column; every other cell is in a loaded
		 * chunk of the box.
		 */
		@Override
		public DigKind kind(int x, int y, int z) {
			if (level.isOutsideBuildHeight(y)) {
				return DigKind.SOFT;
			}
			return FactoryMachine.digKind(level, new BlockPos(x, y, z));
		}

		@Override
		public boolean isFrame(int x, int y, int z) {
			BlockPos pos = new BlockPos(x, y, z);
			return level.getBlockState(pos).is(BuildCraftFactory.FRAME);
		}

		@Override
		public boolean isAir(int x, int y, int z) {
			BlockPos pos = new BlockPos(x, y, z);
			return level.getBlockState(pos).isAir();
		}
	}
}
