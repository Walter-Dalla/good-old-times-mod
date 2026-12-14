package com.goodoldtimes.buildcraft;

import java.util.Objects;
import java.util.random.RandomGenerator;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.transport.FluidPipeRule;
import com.goodoldtimes.buildcraft.transport.PipeMaterial;
import com.goodoldtimes.buildcraft.transport.PipeTarget;
import com.goodoldtimes.buildcraft.transport.WoodFluidExtraction;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The block entity of the pipes that carry liquids, {@code good-old-times:fluid_pipe}: carries one
 * {@link FluidPipeRule} and ties it to the level. Liquid comes in through the fluid lookup on each
 * face with a working connection ({@link #fluidStorage}) and goes out to the neighbour pipes' face
 * sections and to the fluid storages beside the pipe. The rule counts thousandths of a bucket; at
 * the Fabric edge a unit is {@link #DROPLETS_PER_UNIT} droplets, rounded down.
 * <p>
 * The wooden pipe pulls, with MJ from an engine, from the storage its {@link GenericPipeBlock#TARGET}
 * points at; the iron pipe lets liquid out only through its {@code TARGET}, turned by the wrench and
 * by each change of its redstone signal.
 * <p>
 * Saves one compound per section, {@code down} … {@code east} and {@code centre}, each with
 * {@code amount}, {@code ready}, {@code arriving}, {@code leaving}, {@code fluid} (absent while the
 * section never held any) and {@code emptyTicks}, the faces also {@code input}; the wooden pipe also
 * {@code credit} and its store under {@code mj}. The client gets each section's {@code amount} and
 * {@code fluid}, at most every {@link #SYNC_PERIOD} ticks and only when they changed.
 */
public class FluidPipeBlockEntity extends GenericPipeBlockEntity {
	/** Droplets in one unit of the rule (1000 units to the bucket). */
	public static final long DROPLETS_PER_UNIT = FluidConstants.BUCKET / 1000;
	/** Fewest world ticks between two syncs. */
	static final int SYNC_PERIOD = 20;
	private static final String[] FACE_TAGS = {"down", "up", "north", "south", "west", "east"};
	private static final String CENTRE_TAG = "centre";
	private static final String AMOUNT_TAG = "amount";
	private static final String READY_TAG = "ready";
	private static final String ARRIVING_TAG = "arriving";
	private static final String LEAVING_TAG = "leaving";
	private static final String FLUID_TAG = "fluid";
	private static final String EMPTY_TAG = "emptyTicks";
	private static final String INPUT_TAG = "input";
	private static final String CREDIT_TAG = "credit";
	private static final String MJ_TAG = "mj";
	private static final MjSide[] SIDES = MjSide.values();

	private final FluidPipeRule<FluidVariant> rule;
	private final @Nullable WoodFluidExtraction<FluidVariant> extraction;
	private final Inlets inlets = new Inlets();
	private final Inlet[] faceInlets = new Inlet[SIDES.length];
	private final Contents contents = new Contents();
	private boolean started;
	/** The iron pipe's last redstone signal; null until read from the world, so loading never turns it. */
	private @Nullable Boolean lastSignal;
	/** World time of the last sync; one period before 0 so the first change is sent at once. */
	private long lastSync = -SYNC_PERIOD;
	private int syncedDigest;

	public FluidPipeBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftTransport.FLUID_PIPE, pos, state);
		// The world's random source, asked when the rule draws its face order.
		RandomGenerator random = () -> level != null ? level.getRandom().nextLong() : 0L;
		this.rule = new FluidPipeRule<>(kind(), random);
		this.extraction = kind().material() == PipeMaterial.WOOD ? new WoodFluidExtraction<>(rule) : null;
		for (MjSide side : SIDES) {
			faceInlets[side.ordinal()] = new Inlet(side);
		}
	}

	/** What the pipe holds, read only: the server's rule, or on the client what the last sync said. */
	public Contents contents() {
		return contents;
	}

	/** World time of the last sync sent to the clients; negative before any. */
	public long lastSyncTime() {
		return lastSync;
	}

	/**
	 * What the fluid lookup finds on {@code side}: on a face with a working connection, a storage
	 * that only inserts, into the section of that face; null elsewhere.
	 */
	public @Nullable Storage<FluidVariant> fluidStorage(@Nullable Direction side) {
		if (side == null || level == null || !GenericPipeBlock.connects(level, worldPosition, kind(), side)) {
			return null;
		}
		return faceInlets[side.ordinal()];
	}

	/** The wooden pipe takes MJ into its pulling store; the others take none. */
	@Override
	public @Nullable MjReceiver mjReceiver() {
		return extraction != null ? extraction.buffer() : null;
	}

	@Override
	public void serverTick() {
		if (!(level instanceof ServerLevel)) {
			return;
		}
		if (!started) {
			started = true;
			start();
		}
		long time = level.getGameTime();
		WorldOutlet outlet = new WorldOutlet(time);
		if (extraction != null) {
			Direction sourceFace = target();
			extraction.tick(time, sourceFace != null ? side(sourceFace) : null, sourceFace != null ? source(sourceFace) : null, outlet);
		} else {
			rule.tick(time, outlet);
		}
		int digest = digest();
		if (rule.totalUnits() != 0 || digest != syncedDigest) {
			setChanged();
		}
		if (digest != syncedDigest && time - lastSync >= SYNC_PERIOD) {
			lastSync = time;
			syncedDigest = digest;
			sync();
		}
	}

	/** First server tick: the wooden pipe checks its source; the iron pipe, just placed, picks its exit and reads its signal. */
	private void start() {
		if (kind().material() == PipeMaterial.WOOD) {
			setTarget(PipeTarget.woodKeep(pipeTarget(), this::validSource));
		} else if (kind().material() == PipeMaterial.IRON) {
			if (target() == null) {
				setTarget(PipeTarget.ironPlaced(this::validExit));
			}
			lastSignal = level.hasNeighborSignal(worldPosition);
		}
	}

	/** A face that lost its connection loses what its section held; wood re-checks its source, iron turns on a signal change. */
	@Override
	public void neighbourChanged() {
		if (!(level instanceof ServerLevel)) {
			return;
		}
		for (Direction direction : Direction.values()) {
			if (!GenericPipeBlock.connects(level, worldPosition, kind(), direction)) {
				rule.reset(side(direction));
			}
		}
		if (kind().material() == PipeMaterial.WOOD) {
			setTarget(PipeTarget.woodKeep(pipeTarget(), this::validSource));
		} else if (kind().material() == PipeMaterial.IRON) {
			boolean signal = level.hasNeighborSignal(worldPosition);
			if (lastSignal != null && signal != lastSignal) {
				setTarget(PipeTarget.ironNext(pipeTarget(), this::validExit));
			}
			lastSignal = signal;
		}
	}

	/** The wrench turns the wooden pipe's source and the iron pipe's exit. */
	@Override
	public boolean wrenched() {
		if (kind().material() == PipeMaterial.WOOD) {
			setTarget(PipeTarget.woodNext(pipeTarget(), this::validSource));
			return true;
		}
		if (kind().material() == PipeMaterial.IRON) {
			setTarget(PipeTarget.ironNext(pipeTarget(), this::validExit));
			return true;
		}
		return false;
	}

	/** The face {@code TARGET} points at, or null (also for the kinds without it). */
	private @Nullable Direction target() {
		BlockState state = getBlockState();
		return state.hasProperty(GenericPipeBlock.TARGET) ? state.getValue(GenericPipeBlock.TARGET).direction() : null;
	}

	private PipeTarget pipeTarget() {
		Direction target = target();
		return target == null ? PipeTarget.NONE : PipeTarget.of(side(target));
	}

	private void setTarget(PipeTarget target) {
		BlockState state = getBlockState();
		if (level == null || !state.hasProperty(GenericPipeBlock.TARGET)) {
			return;
		}
		GenericPipeBlock.Target value = target.side() == null ? GenericPipeBlock.Target.NONE : GenericPipeBlock.Target.of(direction(target.side()));
		if (state.getValue(GenericPipeBlock.TARGET) != value) {
			level.setBlock(worldPosition, state.setValue(GenericPipeBlock.TARGET, value), Block.UPDATE_CLIENTS);
		}
	}

	/** A wooden pipe's source: a block that is not a pipe and has a fluid storage on the face that looks at the pipe. */
	private boolean validSource(MjSide side) {
		Direction direction = direction(side);
		BlockPos neighbour = worldPosition.relative(direction);
		return !(level.getBlockState(neighbour).getBlock() instanceof GenericPipeBlock)
				&& FluidStorage.SIDED.find(level, neighbour, direction.getOpposite()) != null;
	}

	/** An iron pipe's exit: something that takes liquid is joined there, and it is not a wooden pipe. */
	private boolean validExit(MjSide side) {
		Direction direction = direction(side);
		return takesLiquid(direction)
				&& !(level.getBlockState(worldPosition.relative(direction)).getBlock() instanceof GenericPipeBlock pipe
						&& pipe.kind().material() == PipeMaterial.WOOD);
	}

	/** A working connection to a fluid pipe or to a block with a fluid storage. */
	private boolean takesLiquid(Direction direction) {
		if (!GenericPipeBlock.connects(level, worldPosition, kind(), direction)) {
			return false;
		}
		BlockPos neighbour = worldPosition.relative(direction);
		return !(level.getBlockState(neighbour).getBlock() instanceof GenericPipeBlock) || level.getBlockEntity(neighbour) instanceof FluidPipeBlockEntity;
	}

	/** The wooden pipe's container on {@code direction}: what the fluid lookup gives there, drained in whole units. */
	private WoodFluidExtraction.@Nullable Source<FluidVariant> source(Direction direction) {
		if (!validSource(side(direction))) {
			return null;
		}
		Storage<FluidVariant> storage = FluidStorage.SIDED.find(level, worldPosition.relative(direction), direction.getOpposite());
		return new WoodFluidExtraction.Source<>() {
			@Override
			public @Nullable FluidVariant fluid() {
				try (Transaction transaction = Transaction.openOuter()) {
					FluidVariant found = StorageUtil.findExtractableResource(storage, transaction);
					return found == null || found.isBlank() ? null : found;
				}
			}

			@Override
			public int drain(int units, boolean doDrain) {
				FluidVariant fluid = fluid();
				if (fluid == null) {
					return 0;
				}
				return moveWhole(units, doDrain, (droplets, transaction) -> storage.extract(fluid, droplets, transaction));
			}
		};
	}

	/** Moves of droplets the storages answer, inside a transaction. */
	private interface Move {
		long apply(long droplets, TransactionContext transaction);
	}

	/**
	 * Moves at most {@code units} whole units in one transaction, committed only when {@code commit}:
	 * when the other side takes a part of a unit, the move is made again for the whole units only.
	 *
	 * @return the whole units moved (or that would be)
	 */
	private static int moveWhole(int units, boolean commit, Move move) {
		if (units <= 0) {
			return 0;
		}
		int whole;
		try (Transaction transaction = Transaction.openOuter()) {
			long moved = move.apply(units * DROPLETS_PER_UNIT, transaction);
			whole = (int) (moved / DROPLETS_PER_UNIT);
			if (moved == whole * DROPLETS_PER_UNIT) {
				if (commit) {
					transaction.commit();
				}
				return whole;
			}
		}
		if (whole == 0) {
			return 0;
		}
		try (Transaction transaction = Transaction.openOuter()) {
			if (move.apply(whole * DROPLETS_PER_UNIT, transaction) != whole * DROPLETS_PER_UNIT) {
				return 0;
			}
			if (commit) {
				transaction.commit();
			}
			return whole;
		}
	}

	/** The faces open to the rule and what lies beyond them, in this tick. */
	private final class WorldOutlet implements FluidPipeRule.Outlet<FluidVariant> {
		private final long time;

		WorldOutlet(long time) {
			this.time = time;
		}

		@Override
		public boolean open(MjSide face) {
			Direction direction = direction(face);
			if (kind().material() == PipeMaterial.IRON && target() != direction) {
				return false;
			}
			return takesLiquid(direction);
		}

		@Override
		public int accept(MjSide face, int units, FluidVariant fluid) {
			if (fluid == null || fluid.isBlank()) {
				return 0;
			}
			Direction direction = direction(face);
			BlockPos neighbour = worldPosition.relative(direction);
			if (level.getBlockEntity(neighbour) instanceof FluidPipeBlockEntity pipe) {
				return pipe.rule.fill(face.opposite(), units, fluid, true, time);
			}
			Storage<FluidVariant> storage = FluidStorage.SIDED.find(level, neighbour, direction.getOpposite());
			if (storage == null) {
				return 0;
			}
			return moveWhole(units, true, (droplets, transaction) -> storage.insert(fluid, droplets, transaction));
		}
	}

	/** One face's storage: insert only, into the section of that face. */
	private final class Inlet implements InsertionOnlyStorage<FluidVariant> {
		private final MjSide face;

		Inlet(MjSide face) {
			this.face = face;
		}

		@Override
		public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			StoragePreconditions.notBlankNotNegative(resource, maxAmount);
			return inlets.insert(face, resource, maxAmount, transaction);
		}
	}

	/** What the open transactions put in each face, not yet handed to the rule. */
	private record Pending(int[] units, @Nullable FluidVariant[] fluids, boolean[] touched) {
		Pending copy() {
			return new Pending(units.clone(), fluids.clone(), touched.clone());
		}
	}

	/**
	 * The inserts of the six faces under the transactions: kept aside and handed to the rule only when
	 * the outermost transaction commits, so an aborted or simulated insert changes nothing in the pipe,
	 * not even the input mark of the face.
	 */
	private final class Inlets extends SnapshotParticipant<Pending> {
		private Pending pending = new Pending(new int[SIDES.length], new FluidVariant[SIDES.length], new boolean[SIDES.length]);

		long insert(MjSide face, FluidVariant resource, long maxAmount, TransactionContext transaction) {
			int i = face.ordinal();
			int wanted = (int) Math.min(maxAmount / DROPLETS_PER_UNIT, Integer.MAX_VALUE);
			int room;
			if (pending.units()[i] > 0 && !resource.equals(pending.fluids()[i])) {
				room = 0;
			} else {
				room = rule.room(face, resource) - pending.units()[i];
			}
			int taken = Math.max(0, Math.min(wanted, room));
			updateSnapshots(transaction);
			pending.touched()[i] = true;
			if (taken > 0) {
				pending.units()[i] += taken;
				pending.fluids()[i] = resource;
			}
			return taken * DROPLETS_PER_UNIT;
		}

		@Override
		protected Pending createSnapshot() {
			return pending.copy();
		}

		@Override
		protected void readSnapshot(Pending snapshot) {
			pending = snapshot;
		}

		@Override
		protected void onFinalCommit() {
			long time = level != null ? level.getGameTime() : 0L;
			Pending done = pending;
			pending = new Pending(new int[SIDES.length], new FluidVariant[SIDES.length], new boolean[SIDES.length]);
			for (MjSide face : SIDES) {
				int i = face.ordinal();
				if (done.touched()[i]) {
					// Any committed insert marks the face an input, even one that took nothing.
					rule.fill(face, done.units()[i], done.fluids()[i], true, time);
				}
			}
			setChanged();
		}
	}

	/** What the pipe holds, read only, for the renderer and the tests. */
	public final class Contents {
		private Contents() {
		}

		/** Units in the section of {@code face}. */
		public int units(Direction face) {
			return rule.units(side(face));
		}

		/** The liquid of the section of {@code face}, or null. */
		public @Nullable FluidVariant fluid(Direction face) {
			return rule.fluid(side(face));
		}

		public int centreUnits() {
			return rule.centreUnits();
		}

		public @Nullable FluidVariant centreFluid() {
			return rule.centreFluid();
		}

		/** How full the section of {@code face} looks, 0 to 1: its units averaged over the last ticks. */
		public float level(Direction face) {
			return rule.level(side(face));
		}

		/** Units in the whole pipe. */
		public int totalUnits() {
			return rule.totalUnits();
		}

		/** Whether liquid came in through {@code face} lately (server side). */
		public boolean isInput(Direction face) {
			return rule.isInput(side(face));
		}

		/** The wooden pipe's pulling credit, in units; 0 for the other kinds. */
		public int credit() {
			return extraction != null ? extraction.credit() : 0;
		}
	}

	/** A digest of what the client is sent: each section's amount and liquid. */
	private int digest() {
		int digest = Objects.hash(rule.centreUnits(), rule.centreFluid());
		for (MjSide side : SIDES) {
			digest = 31 * digest + Objects.hash(rule.units(side), rule.fluid(side));
		}
		return digest;
	}

	private static MjSide side(Direction direction) {
		return SIDES[direction.ordinal()];
	}

	private static Direction direction(MjSide side) {
		return Direction.values()[side.ordinal()];
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		for (MjSide side : SIDES) {
			ValueInput section = input.childOrEmpty(FACE_TAGS[side.ordinal()]);
			rule.loadSection(side, readSection(section));
			rule.setInput(side, section.getBooleanOr(INPUT_TAG, false));
		}
		rule.loadCentre(readSection(input.childOrEmpty(CENTRE_TAG)));
		if (extraction != null) {
			extraction.setCredit(input.getIntOr(CREDIT_TAG, 0));
			extraction.buffer().setStored(input.getFloatOr(MJ_TAG, 0.0F));
		}
	}

	private static FluidPipeRule.SectionState<FluidVariant> readSection(ValueInput section) {
		FluidVariant fluid = section.read(FLUID_TAG, FluidVariant.CODEC).filter(variant -> !variant.isBlank()).orElse(null);
		return new FluidPipeRule.SectionState<>(section.getIntOr(AMOUNT_TAG, 0), section.getIntOr(READY_TAG, 0),
				section.getIntArray(ARRIVING_TAG).orElse(new int[0]), section.getIntArray(LEAVING_TAG).orElse(new int[0]), fluid,
				section.getIntOr(EMPTY_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		for (MjSide side : SIDES) {
			ValueOutput section = output.child(FACE_TAGS[side.ordinal()]);
			writeSection(section, rule.section(side));
			section.putBoolean(INPUT_TAG, rule.isInput(side));
		}
		writeSection(output.child(CENTRE_TAG), rule.centreSection());
		if (extraction != null) {
			output.putInt(CREDIT_TAG, extraction.credit());
			// The wooden pipe's store is the extraction's: it takes the place of the base store under the same key.
			output.putFloat(MJ_TAG, extraction.buffer().stored());
		}
	}

	private static void writeSection(ValueOutput section, FluidPipeRule.SectionState<FluidVariant> state) {
		section.putInt(AMOUNT_TAG, state.amount());
		section.putInt(READY_TAG, state.ready());
		section.putIntArray(ARRIVING_TAG, state.arriving());
		section.putIntArray(LEAVING_TAG, state.leaving());
		if (state.fluid() != null) {
			section.store(FLUID_TAG, FluidVariant.CODEC, state.fluid());
		}
		section.putInt(EMPTY_TAG, state.emptyTicks());
	}

	/** Each section's amount and liquid, and the wires and the gate. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			for (MjSide side : SIDES) {
				writeSynced(output.child(FACE_TAGS[side.ordinal()]), rule.units(side), rule.fluid(side));
			}
			writeSynced(output.child(CENTRE_TAG), rule.centreUnits(), rule.centreFluid());
			saveGateForClient(output);
			return output.buildResult();
		}
	}

	private static void writeSynced(ValueOutput section, int amount, @Nullable FluidVariant fluid) {
		section.putInt(AMOUNT_TAG, amount);
		if (fluid != null) {
			section.store(FLUID_TAG, FluidVariant.CODEC, fluid);
		}
	}
}
