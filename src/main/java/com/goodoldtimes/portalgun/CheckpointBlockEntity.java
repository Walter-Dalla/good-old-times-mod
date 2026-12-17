package com.goodoldtimes.portalgun;

import java.util.List;
import java.util.Locale;

import com.goodoldtimes.portalgun.rule.CheckpointRule;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Options;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Restore;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Trigger;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A checkpoint's options ({@link Options}) and its redstone pulse. Saved keys, never renamed:
 * {@code enabled}, {@code restore}, {@code portals}, {@code devices}, {@code message},
 * {@code trigger}, {@code powering} and {@code power_timeout}; {@code restore} and {@code trigger}
 * hold the lower-case names of {@link Restore} and {@link Trigger}.
 */
public class CheckpointBlockEntity extends BlockEntity {
	private static final String ENABLED = "enabled";
	private static final String RESTORE = "restore";
	private static final String PORTALS = "portals";
	private static final String DEVICES = "devices";
	private static final String MESSAGE = "message";
	private static final String TRIGGER = "trigger";
	private static final String POWERING = "powering";
	private static final String POWER_TIMEOUT = "power_timeout";

	/** An answer counts only from a player this close to the block's centre. */
	private static final double ANSWER_WITHIN_SQR = 8.0 * 8.0;
	/** Where a new checkpoint looks for one to copy, in order. */
	private static final List<Direction> COPY_FROM = List.of(Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH);

	private Options options = Options.DEFAULT;
	private boolean powering;
	/** Ticks the signal still lasts. */
	private int powerTimeout;

	public CheckpointBlockEntity(BlockPos pos, BlockState state) {
		super(PortalGunFixtures.TEST_CHECKPOINT_BLOCK_ENTITY, pos, state);
	}

	public Options options() {
		return options;
	}

	public void setOptions(Options options) {
		this.options = options;
		setChanged();
	}

	/** Takes the options of the first checkpoint beside it, if there is one. */
	void copyNeighbour(Level level) {
		for (Direction side : COPY_FROM) {
			if (level.getBlockEntity(worldPosition.relative(side)) instanceof CheckpointBlockEntity neighbour) {
				setOptions(neighbour.options);
				return;
			}
		}
	}

	/** Opens the options' screen for {@code player}, when its connection accepts it. */
	void openOptions(ServerPlayer player) {
		if (ServerPlayNetworking.canSend(player, FixturePayloads.CheckpointOpen.TYPE)) {
			ServerPlayNetworking.send(player, new FixturePayloads.CheckpointOpen(worldPosition, options.enabled(), options.restore().ordinal(),
					options.portals(), options.devices(), options.message(), options.trigger().ordinal()));
		}
	}

	/**
	 * The receiver of {@link FixturePayloads.CheckpointSet}: writes the options. Ignored whole from a
	 * dead, spectating or distant player, with an ordinal that names nothing, or where there is no
	 * checkpoint.
	 */
	public static void answer(FixturePayloads.CheckpointSet payload, ServerPlayNetworking.Context context) {
		ServerPlayer player = context.player();
		// The distance goes before the block: a far position must not load its chunk.
		if (!PortalGunActions.canAct(player) || player.distanceToSqr(Vec3.atCenterOf(payload.pos())) > ANSWER_WITHIN_SQR
				|| !names(Restore.values(), payload.restore()) || !names(Trigger.values(), payload.trigger())
				|| !(player.level().getBlockEntity(payload.pos()) instanceof CheckpointBlockEntity checkpoint)) {
			return;
		}
		checkpoint.setOptions(new Options(payload.enabled(), Restore.values()[payload.restore()], payload.portals(), payload.devices(),
				payload.message(), Trigger.values()[payload.trigger()]));
	}

	private static boolean names(Enum<?>[] values, int ordinal) {
		return ordinal >= 0 && ordinal < values.length;
	}

	/** However the block goes, by a creative player too, its item drops. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level != null) {
			RemovalDrop.drop(level, pos, PortalGunFixtures.TEST_CHECKPOINT_ITEM);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		Options defaults = Options.DEFAULT;
		options = new Options(input.getBooleanOr(ENABLED, defaults.enabled()),
				named(Restore.values(), input.getStringOr(RESTORE, ""), defaults.restore()),
				input.getBooleanOr(PORTALS, defaults.portals()), input.getBooleanOr(DEVICES, defaults.devices()),
				input.getBooleanOr(MESSAGE, defaults.message()),
				named(Trigger.values(), input.getStringOr(TRIGGER, ""), defaults.trigger()));
		powerTimeout = Math.clamp(input.getIntOr(POWER_TIMEOUT, 0), 0, CheckpointRule.POWER_TICKS);
		powering = input.getBooleanOr(POWERING, false) && powerTimeout > 0;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean(ENABLED, options.enabled());
		output.putString(RESTORE, name(options.restore()));
		output.putBoolean(PORTALS, options.portals());
		output.putBoolean(DEVICES, options.devices());
		output.putBoolean(MESSAGE, options.message());
		output.putString(TRIGGER, name(options.trigger()));
		output.putBoolean(POWERING, powering);
		output.putInt(POWER_TIMEOUT, powerTimeout);
	}

	private static String name(Enum<?> value) {
		return value.name().toLowerCase(Locale.ROOT);
	}

	/** The value saved as {@code name}, or {@code fallback} for an unknown one. */
	private static <E extends Enum<E>> E named(E[] values, String name, E fallback) {
		for (E value : values) {
			if (name(value).equals(name)) {
				return value;
			}
		}
		return fallback;
	}
}
