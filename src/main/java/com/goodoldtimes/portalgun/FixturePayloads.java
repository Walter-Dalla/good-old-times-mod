package com.goodoldtimes.portalgun;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.rule.PlateRule;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * The payloads of the screens of the launch plate and of the test checkpoint. The original's screens
 * wrote the block's data straight from the client; here the client answers and the server decides.
 */
public final class FixturePayloads {
	/** An answer counts only from a player this close to the block's centre. */
	private static final double ANSWER_WITHIN_SQR = 8.0 * 8.0;

	private FixturePayloads() {
	}

	/**
	 * Open the options of the plate with a cell at {@code pos}; id {@code good-old-times:launch_plate_open},
	 * server to client. {@code set} is that of {@link com.goodoldtimes.portalgun.rule.PortalPlane}.
	 */
	public record PlateOpen(BlockPos pos, int set, int horizontal, int vertical, boolean needsPower) implements CustomPacketPayload {
		public static final Type<PlateOpen> TYPE = new Type<>(GoodOldTimes.id("launch_plate_open"));
		public static final StreamCodec<ByteBuf, PlateOpen> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, PlateOpen::pos, ByteBufCodecs.VAR_INT, PlateOpen::set, ByteBufCodecs.VAR_INT, PlateOpen::horizontal,
				ByteBufCodecs.VAR_INT, PlateOpen::vertical, ByteBufCodecs.BOOL, PlateOpen::needsPower, PlateOpen::new);

		@Override
		public Type<PlateOpen> type() {
			return TYPE;
		}
	}

	/** The options chosen for the plate with a cell at {@code pos}; id {@code good-old-times:launch_plate_set}, client to server. */
	public record PlateSet(BlockPos pos, int horizontal, int vertical, boolean needsPower) implements CustomPacketPayload {
		public static final Type<PlateSet> TYPE = new Type<>(GoodOldTimes.id("launch_plate_set"));
		public static final StreamCodec<ByteBuf, PlateSet> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, PlateSet::pos, ByteBufCodecs.VAR_INT, PlateSet::horizontal, ByteBufCodecs.VAR_INT, PlateSet::vertical,
				ByteBufCodecs.BOOL, PlateSet::needsPower, PlateSet::new);

		@Override
		public Type<PlateSet> type() {
			return TYPE;
		}
	}

	/**
	 * Open the options of the checkpoint at {@code pos}; id {@code good-old-times:test_checkpoint_open},
	 * server to client. {@code restore} and {@code trigger} are the ordinals of
	 * {@link com.goodoldtimes.portalgun.rule.CheckpointRule.Restore} and
	 * {@link com.goodoldtimes.portalgun.rule.CheckpointRule.Trigger}.
	 */
	public record CheckpointOpen(BlockPos pos, boolean enabled, int restore, boolean portals, boolean devices, boolean message, int trigger)
			implements CustomPacketPayload {
		public static final Type<CheckpointOpen> TYPE = new Type<>(GoodOldTimes.id("test_checkpoint_open"));
		public static final StreamCodec<ByteBuf, CheckpointOpen> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, CheckpointOpen::pos, ByteBufCodecs.BOOL, CheckpointOpen::enabled,
				ByteBufCodecs.VAR_INT, CheckpointOpen::restore, ByteBufCodecs.BOOL, CheckpointOpen::portals,
				ByteBufCodecs.BOOL, CheckpointOpen::devices, ByteBufCodecs.BOOL, CheckpointOpen::message,
				ByteBufCodecs.VAR_INT, CheckpointOpen::trigger, CheckpointOpen::new);

		@Override
		public Type<CheckpointOpen> type() {
			return TYPE;
		}
	}

	/**
	 * The options chosen for the checkpoint at {@code pos}, with the fields of {@link CheckpointOpen};
	 * id {@code good-old-times:test_checkpoint_set}, client to server.
	 */
	public record CheckpointSet(BlockPos pos, boolean enabled, int restore, boolean portals, boolean devices, boolean message, int trigger)
			implements CustomPacketPayload {
		public static final Type<CheckpointSet> TYPE = new Type<>(GoodOldTimes.id("test_checkpoint_set"));
		public static final StreamCodec<ByteBuf, CheckpointSet> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, CheckpointSet::pos, ByteBufCodecs.BOOL, CheckpointSet::enabled,
				ByteBufCodecs.VAR_INT, CheckpointSet::restore, ByteBufCodecs.BOOL, CheckpointSet::portals,
				ByteBufCodecs.BOOL, CheckpointSet::devices, ByteBufCodecs.BOOL, CheckpointSet::message,
				ByteBufCodecs.VAR_INT, CheckpointSet::trigger, CheckpointSet::new);

		@Override
		public Type<CheckpointSet> type() {
			return TYPE;
		}
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(PlateOpen.TYPE, PlateOpen.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(PlateSet.TYPE, PlateSet.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(CheckpointOpen.TYPE, CheckpointOpen.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(CheckpointSet.TYPE, CheckpointSet.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(PlateSet.TYPE, FixturePayloads::setPlate);
	}

	/** Sends {@link PlateOpen} to {@code player}, when its connection accepts it. */
	static void openPlate(ServerPlayer player, LaunchPlateBlockEntity plate) {
		if (ServerPlayNetworking.canSend(player, PlateOpen.TYPE)) {
			ServerPlayNetworking.send(player, new PlateOpen(plate.getBlockPos(), plate.plane().set(), plate.horizontal(), plate.vertical(),
					plate.needsPower()));
		}
	}

	/**
	 * The receiver of {@link PlateSet}: writes the options in both cells. Ignored whole from a dead,
	 * spectating or distant player, where there is no plate, or with a strength outside 0 to
	 * {@link PlateRule#MAX}; a strength the plate does not offer ({@link PlateRule#allowsStrength})
	 * keeps its old value and the rest is written.
	 */
	public static void setPlate(PlateSet payload, ServerPlayNetworking.Context context) {
		ServerPlayer player = context.player();
		if (!PortalGunActions.canAct(player) || player.distanceToSqr(Vec3.atCenterOf(payload.pos())) > ANSWER_WITHIN_SQR
				|| !player.mayBuild() || !player.level().mayInteract(player, payload.pos())
				|| !inRange(payload.horizontal()) || !inRange(payload.vertical())
				|| !(player.level().getBlockEntity(payload.pos()) instanceof LaunchPlateBlockEntity plate)) {
			return;
		}
		int set = plate.plane().set();
		int horizontal = PlateRule.allowsStrength(set, true, payload.horizontal()) ? payload.horizontal() : plate.horizontal();
		int vertical = PlateRule.allowsStrength(set, false, payload.vertical()) ? payload.vertical() : plate.vertical();
		plate.setOptions(horizontal, vertical, payload.needsPower());
		LaunchPlateBlockEntity other = plate.other();
		if (other != null) {
			other.setOptions(horizontal, vertical, payload.needsPower());
		}
	}

	private static boolean inRange(int strength) {
		return strength >= 0 && strength <= PlateRule.MAX;
	}
}
