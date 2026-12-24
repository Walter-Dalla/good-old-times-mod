package com.goodoldtimes.wirelessredstone;

import java.util.Optional;

import com.goodoldtimes.GoodOldTimes;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** What the server tells a client about the devices it carries, and what the client tells of their use. */
public final class DevicePayloads {
	private DevicePayloads() {
	}

	/**
	 * What the needle of a triangulator follows.
	 *
	 * @param isOn whether the needle is drawn: the frequency is on and the player is not jammed
	 * @param direction the direction of the world it is pulled to, as {@code NeedleRule.direction}
	 *                  gives it; empty when there is none, and an on needle then spins
	 */
	public record Reading(boolean isOn, Optional<Double> direction) {
		public static final Reading OFF = new Reading(false, Optional.empty());
		public static final Reading SPINNING = new Reading(true, Optional.empty());

		private static final StreamCodec<ByteBuf, Reading> CODEC = StreamCodec.composite(
				ByteBufCodecs.BOOL, Reading::isOn, ByteBufCodecs.optional(ByteBufCodecs.DOUBLE), Reading::direction, Reading::new);

		static Reading towards(double direction) {
			return new Reading(true, Optional.of(direction));
		}
	}

	/** The new reading of a frequency the player carries in a triangulator; id {@code good-old-times:wireless_needle}, server to client. */
	public record NeedlePayload(int frequency, Reading reading) implements CustomPacketPayload {
		public static final Type<NeedlePayload> TYPE = new Type<>(GoodOldTimes.id("wireless_needle"));
		public static final StreamCodec<ByteBuf, NeedlePayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, NeedlePayload::frequency, Reading.CODEC, NeedlePayload::reading, NeedlePayload::new);

		@Override
		public Type<NeedlePayload> type() {
			return TYPE;
		}
	}

	/**
	 * The player let go of the button that keeps its remote on, or opened a screen that turns it off; id
	 * {@code good-old-times:wireless_remote_release}, client to server.
	 */
	public record ReleasePayload() implements CustomPacketPayload {
		public static final Type<ReleasePayload> TYPE = new Type<>(GoodOldTimes.id("wireless_remote_release"));
		public static final StreamCodec<ByteBuf, ReleasePayload> CODEC = StreamCodec.unit(new ReleasePayload());

		@Override
		public Type<ReleasePayload> type() {
			return TYPE;
		}
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(ReleasePayload.TYPE, ReleasePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ReleasePayload.TYPE, (payload, context) -> RemoteItem.release(context.player()));
		PayloadTypeRegistry.clientboundPlay().register(NeedlePayload.TYPE, NeedlePayload.CODEC);
	}
}
