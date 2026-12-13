package com.goodoldtimes.buildcraft;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.transport.PipeMaterial;
import com.goodoldtimes.buildcraft.transport.PipeTarget;
import com.goodoldtimes.buildcraft.transport.PowerPipeRule;
import com.goodoldtimes.buildcraft.transport.WoodPowerPipeRule;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The block entity of the pipes that carry MJ, {@code good-old-times:power_pipe}: carries one
 * {@link PowerPipeRule} and ties it to the level. On each face with a working connection the
 * neighbour is a power pipe, reached through its rule, or a block with an MJ receiver, which asks
 * its {@link MjReceiver#powerRequest()} and takes what the rule hands it. An overload is an
 * explosion of radius {@link PowerPipeRule#OVERLOAD_RADIUS} at the pipe.
 * <p>
 * The wooden pipe is the only one an engine feeds: its store, under {@link WoodPowerPipeRule}, sends
 * a slice to each joined power pipe every tick.
 * <p>
 * Saves one compound per face, {@code down} … {@code east}, each with {@code request},
 * {@code nextRequest}, {@code power} and {@code nextPower}; the wooden pipe also its store under
 * {@code mj}. The client gets the display power of
 * each face, {@code displayPower}, at most every {@link #SYNC_PERIOD} ticks and only when the stage
 * of a face changed.
 */
public class PowerPipeBlockEntity extends GenericPipeBlockEntity {
	/** Fewest world ticks between two syncs. */
	static final int SYNC_PERIOD = 20;
	private static final String[] FACE_TAGS = {"down", "up", "north", "south", "west", "east"};
	private static final String REQUEST_TAG = "request";
	private static final String NEXT_REQUEST_TAG = "nextRequest";
	private static final String POWER_TAG = "power";
	private static final String NEXT_POWER_TAG = "nextPower";
	private static final String DISPLAY_TAG = "displayPower";
	private static final String MJ_TAG = "mj";
	private static final MjSide[] SIDES = MjSide.values();

	private final PowerPipeRule rule;
	private final @Nullable WoodPowerPipeRule wood;
	private boolean started;
	/** Client side: the display power of each face, as the last sync said. */
	private int[] syncedDisplay = new int[SIDES.length];
	/** Server side: the stages the last sync sent. */
	private final int[] sentStages = {-1, -1, -1, -1, -1, -1};
	/** World time of the last sync; one period before 0 so the first change is sent at once. */
	private long lastSync = -SYNC_PERIOD;

	public PowerPipeBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftTransport.POWER_PIPE, pos, state);
		this.rule = new PowerPipeRule(kind(), this::overload);
		this.wood = kind().material() == PipeMaterial.WOOD ? new WoodPowerPipeRule(rule) : null;
	}

	/** The wooden pipe takes MJ from an engine into its store; the stone and golden pipes take none. */
	@Override
	public @Nullable MjReceiver mjReceiver() {
		return wood != null ? wood.buffer() : null;
	}

	/** The pipe's rule: neighbour pipes hand it power and requests through it. */
	public PowerPipeRule rule() {
		return rule;
	}

	/** World time of the last sync sent to the clients; negative before any. */
	public long lastSyncTime() {
		return lastSync;
	}

	/**
	 * The size the renderer draws the power of {@code face} in, 0 to
	 * {@link PowerPipeRule#DISPLAY_STAGES} - 1, or -1 for nothing: the rule's on the server, the last
	 * synced one on the client.
	 */
	public int displayStage(Direction face) {
		return PowerPipeRule.displayStage(displayPower(face));
	}

	/** The power the renderer shows on {@code face}: the rule's on the server, the last synced one on the client. */
	public int displayPower(Direction face) {
		if (level != null && level.isClientSide()) {
			return syncedDisplay[face.ordinal()];
		}
		return rule.displayPower(side(face));
	}

	@Override
	public void serverTick() {
		if (!(level instanceof ServerLevel)) {
			return;
		}
		if (!started) {
			started = true;
			turnTarget(false);
		}
		long time = level.getGameTime();
		if (wood != null) {
			wood.tick(time, new WorldNeighbours());
		} else {
			rule.tick(time, new WorldNeighbours());
		}
		if (isRemoved()) {
			// it blew up
			return;
		}
		if (holdsSomething()) {
			setChanged();
		}
		if (time - lastSync >= SYNC_PERIOD && stagesChanged()) {
			lastSync = time;
			for (MjSide side : SIDES) {
				sentStages[side.ordinal()] = PowerPipeRule.displayStage(rule.displayPower(side));
			}
			sync();
		}
	}

	@Override
	public void neighbourChanged() {
		if (level instanceof ServerLevel) {
			turnTarget(false);
		}
	}

	/** The wrench turns the wooden pipe's {@code TARGET}. */
	@Override
	public boolean wrenched() {
		if (wood == null) {
			return false;
		}
		turnTarget(true);
		return true;
	}

	/**
	 * The wooden pipe's {@code TARGET}, which only picks its texture: it points at a neighbour that is
	 * not a pipe, is joined to the pipe and holds items or liquid (an engine), chosen as the wooden
	 * liquid pipe chooses its source. The pipe sends to every joined power pipe whatever it points at.
	 *
	 * @param wrench true turns to the next valid face; false keeps the current one while it is valid
	 */
	private void turnTarget(boolean wrench) {
		BlockState state = getBlockState();
		if (wood == null || level == null || !state.hasProperty(GenericPipeBlock.TARGET)) {
			return;
		}
		Direction current = state.getValue(GenericPipeBlock.TARGET).direction();
		PipeTarget from = current == null ? PipeTarget.NONE : PipeTarget.of(side(current));
		PipeTarget next = wrench ? PipeTarget.woodNext(from, this::validTarget) : PipeTarget.woodKeep(from, this::validTarget);
		GenericPipeBlock.Target value = next.side() == null ? GenericPipeBlock.Target.NONE
				: GenericPipeBlock.Target.of(Direction.values()[next.side().ordinal()]);
		if (state.getValue(GenericPipeBlock.TARGET) != value) {
			level.setBlock(worldPosition, state.setValue(GenericPipeBlock.TARGET, value), Block.UPDATE_CLIENTS);
		}
	}

	private boolean validTarget(MjSide side) {
		Direction direction = Direction.values()[side.ordinal()];
		BlockPos neighbour = worldPosition.relative(direction);
		Direction face = direction.getOpposite();
		return !(level.getBlockState(neighbour).getBlock() instanceof GenericPipeBlock)
				&& GenericPipeBlock.connects(level, worldPosition, kind(), direction)
				&& (ItemStorage.SIDED.find(level, neighbour, face) != null || FluidStorage.SIDED.find(level, neighbour, face) != null);
	}

	private boolean holdsSomething() {
		if (wood != null && wood.buffer().stored() > 0) {
			return true;
		}
		for (MjSide side : SIDES) {
			if (rule.request(side) != 0 || rule.nextRequest(side) != 0 || rule.power(side) != 0 || rule.nextPower(side) != 0) {
				return true;
			}
		}
		return false;
	}

	private boolean stagesChanged() {
		for (MjSide side : SIDES) {
			if (PowerPipeRule.displayStage(rule.displayPower(side)) != sentStages[side.ordinal()]) {
				return true;
			}
		}
		return false;
	}

	/** The rule's overload: an explosion at the pipe's centre, breaking blocks (the pipe with them). */
	private void overload() {
		if (level instanceof ServerLevel serverLevel && !isRemoved()) {
			serverLevel.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
					PowerPipeRule.OVERLOAD_RADIUS, Level.ExplosionInteraction.BLOCK);
		}
	}

	/** The pipe's neighbours, worked out once per tick. */
	private final class WorldNeighbours implements PowerPipeRule.Neighbours {
		private final @Nullable PowerPipeRule[] pipes = new PowerPipeRule[SIDES.length];
		private final @Nullable MjReceiver[] receivers = new MjReceiver[SIDES.length];

		WorldNeighbours() {
			for (Direction direction : Direction.values()) {
				if (!GenericPipeBlock.connects(level, worldPosition, kind(), direction)) {
					continue;
				}
				BlockPos neighbour = worldPosition.relative(direction);
				if (level.getBlockState(neighbour).getBlock() instanceof GenericPipeBlock) {
					if (level.getBlockEntity(neighbour) instanceof PowerPipeBlockEntity pipe) {
						pipes[direction.ordinal()] = pipe.rule;
					}
				} else {
					receivers[direction.ordinal()] = BuildCraftEnergy.MJ.find(level, neighbour, null);
				}
			}
		}

		@Override
		public @Nullable PowerPipeRule pipe(MjSide face) {
			return pipes[face.ordinal()];
		}

		@Override
		public @Nullable MjReceiver receiver(MjSide face) {
			return receivers[face.ordinal()];
		}
	}

	private static MjSide side(Direction direction) {
		return SIDES[direction.ordinal()];
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		for (MjSide side : SIDES) {
			ValueInput face = input.childOrEmpty(FACE_TAGS[side.ordinal()]);
			rule.load(side, face.getIntOr(REQUEST_TAG, 0), face.getIntOr(NEXT_REQUEST_TAG, 0), face.getDoubleOr(POWER_TAG, 0.0),
					face.getDoubleOr(NEXT_POWER_TAG, 0.0));
		}
		if (wood != null) {
			wood.buffer().setStored(input.getFloatOr(MJ_TAG, 0.0F));
		}
		// only in the update tag
		input.getIntArray(DISPLAY_TAG).filter(display -> display.length == SIDES.length).ifPresent(display -> syncedDisplay = display);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		for (MjSide side : SIDES) {
			ValueOutput face = output.child(FACE_TAGS[side.ordinal()]);
			face.putInt(REQUEST_TAG, rule.request(side));
			face.putInt(NEXT_REQUEST_TAG, rule.nextRequest(side));
			face.putDouble(POWER_TAG, rule.power(side));
			face.putDouble(NEXT_POWER_TAG, rule.nextPower(side));
		}
		if (wood != null) {
			// The wooden pipe's store is its rule's: it takes the place of the base store under the same key.
			output.putFloat(MJ_TAG, wood.buffer().stored());
		}
	}

	/** The display power of each face, and the wires and the gate. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(problemPath(), GoodOldTimes.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			int[] display = new int[SIDES.length];
			for (MjSide side : SIDES) {
				display[side.ordinal()] = rule.displayPower(side);
			}
			output.putIntArray(DISPLAY_TAG, display);
			saveGateForClient(output);
			return output.buildResult();
		}
	}
}
