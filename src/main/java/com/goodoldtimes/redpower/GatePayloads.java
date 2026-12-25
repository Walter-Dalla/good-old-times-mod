package com.goodoldtimes.redpower;

import java.util.Arrays;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.logic.GateSettings;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;

/**
 * The screen of the timer, the sequencer, the state cell and the counter: what the server tells it and what it asks,
 * both by the position of the gate. The order and the meaning of the values are those of {@link GateSettings}.
 */
public final class GatePayloads {
	/** No gate has more values than the counter: a longer array is refused while it is read. */
	private static final StreamCodec<ByteBuf, int[]> VALUES = ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(GateSettings.COUNTER_VALUES))
			.map(GatePayloads::array, values -> Arrays.stream(values).boxed().toList());

	private GatePayloads() {
	}

	/** A block entity whose settings the screen changes. */
	public interface Target {
		/** The values as the screen shows them, the caller's to keep; empty when the gate has no screen. */
		int[] settings();

		/** Puts these values in force: as many as {@link #settings} gives, within bounds; called on the server only. */
		void settings(int[] values);
	}

	/**
	 * Open the screen of the gate at {@code pos}, which has these values; id {@code good-old-times:redpower_gate_open},
	 * server to client.
	 */
	public record Open(BlockPos pos, int[] values) implements CustomPacketPayload {
		public static final Type<Open> TYPE = new Type<>(GoodOldTimes.id("redpower_gate_open"));
		public static final StreamCodec<ByteBuf, Open> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, Open::pos, VALUES, Open::values, Open::new);

		@Override
		public Type<Open> type() {
			return TYPE;
		}
	}

	/** Put these values in the gate at {@code pos}; id {@code good-old-times:redpower_gate_set}, client to server. */
	public record Set(BlockPos pos, int[] values) implements CustomPacketPayload {
		public static final Type<Set> TYPE = new Type<>(GoodOldTimes.id("redpower_gate_set"));
		public static final StreamCodec<ByteBuf, Set> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, Set::pos, VALUES, Set::values, Set::new);

		@Override
		public Type<Set> type() {
			return TYPE;
		}
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Open.TYPE, Open.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Set.TYPE, Set.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Set.TYPE, GatePayloads::set);
	}

	/**
	 * Opens the screen of the gate at {@code pos}, when the connection of {@code player} accepts it. False, sending
	 * nothing, when what is there is no {@link Target} or has no screen.
	 */
	public static boolean open(ServerPlayer player, BlockPos pos) {
		Target gate = target(player, pos);
		if (gate == null) {
			return false;
		}
		int[] values = gate.settings();
		if (!GateSettings.hasScreen(values.length)) {
			return false;
		}
		if (ServerPlayNetworking.canSend(player, Open.TYPE)) {
			ServerPlayNetworking.send(player, new Open(pos, values));
		}
		return true;
	}

	/**
	 * Receiver of {@link Set}. Refused from a spectator, for a gate out of reach, with the slack the game gives to the
	 * screen of a chest, for a chunk that is not loaded, for what is no {@link Target} and for a number of values that
	 * is not the gate's; a value out of bounds is brought to the nearest one within. The original checked none of it.
	 */
	public static void set(Set payload, ServerPlayNetworking.Context context) {
		ServerPlayer player = context.player();
		if (player.isSpectator() || !player.isWithinBlockInteractionRange(payload.pos(), Container.DEFAULT_DISTANCE_BUFFER)) {
			return;
		}
		Target gate = target(player, payload.pos());
		int length = payload.values().length;
		if (gate != null && GateSettings.hasScreen(length) && gate.settings().length == length) {
			gate.settings(GateSettings.bounded(payload.values()));
		}
	}

	/** The gate at {@code pos} in the level of the player, or null when there is none or its chunk is not loaded. */
	private static @Nullable Target target(ServerPlayer player, BlockPos pos) {
		return LoadedLevel.isThere(player.level(), pos) && player.level().getBlockEntity(pos) instanceof Target gate ? gate : null;
	}

	private static int[] array(List<Integer> values) {
		return values.stream().mapToInt(Integer::intValue).toArray();
	}
}
