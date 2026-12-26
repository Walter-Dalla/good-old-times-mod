package com.goodoldtimes.redpower;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.control.DisplayRule;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** The open screen of the monitor: what the server shows on it and the keys typed, both by the number of the menu. */
public final class DisplayPayloads {
	private DisplayPayloads() {
	}

	/** The characters of one row of the screen. */
	public record Row(int row, byte[] characters) {
		static final StreamCodec<ByteBuf, Row> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Row::row, ByteBufCodecs.byteArray(DisplayRule.COLUMNS), Row::characters, Row::new);
	}

	/**
	 * The cursor and the rows that changed since the last one; id {@code good-old-times:redpower_monitor_rows}, server to
	 * client.
	 */
	public record Rows(int containerId, int cursorColumn, int cursorRow, int cursorMode, List<Row> rows) implements CustomPacketPayload {
		public static final Type<Rows> TYPE = new Type<>(GoodOldTimes.id("redpower_monitor_rows"));
		public static final StreamCodec<ByteBuf, Rows> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Rows::containerId, ByteBufCodecs.VAR_INT, Rows::cursorColumn, ByteBufCodecs.VAR_INT, Rows::cursorRow,
				ByteBufCodecs.VAR_INT, Rows::cursorMode, Row.CODEC.apply(ByteBufCodecs.list(DisplayRule.ROWS)), Rows::rows, Rows::new);

		@Override
		public Type<Rows> type() {
			return TYPE;
		}
	}

	/** A key typed on the screen; id {@code good-old-times:redpower_monitor_key}, client to server. */
	public record Key(int containerId, byte key) implements CustomPacketPayload {
		public static final Type<Key> TYPE = new Type<>(GoodOldTimes.id("redpower_monitor_key"));
		public static final StreamCodec<ByteBuf, Key> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Key::containerId, ByteBufCodecs.BYTE, Key::key, Key::new);

		@Override
		public Type<Key> type() {
			return TYPE;
		}
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Rows.TYPE, Rows.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Key.TYPE, Key.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Key.TYPE, DisplayPayloads::key);
	}

	/**
	 * Receiver of {@link Key}. Dropped from a spectator, from who has not this menu open now, and once the monitor is gone
	 * or out of reach: the key may arrive after any of it.
	 */
	public static void key(Key payload, ServerPlayNetworking.Context context) {
		ServerPlayer player = context.player();
		if (!player.isSpectator() && player.containerMenu instanceof DisplayMenu menu && menu.containerId == payload.containerId()
				&& menu.stillValid(player)) {
			menu.type(payload.key());
		}
	}
}
