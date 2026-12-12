package com.goodoldtimes.ic2;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.goodoldtimes.GoodOldTimes;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.player.Player;

/**
 * The IndustrialCraft 2 item keys as the server sees them. The original read the keyboard
 * directly, which only works in single player; here each client sends one byte of flags when they
 * change ({@link KeysPayload}), and the server keeps the last byte per player until the player
 * leaves. Called from {@link Ic2#register()}.
 */
public final class Ic2Keys {
	/** The keys an item may ask about; the order is the bit of each in the payload. */
	public enum Key {
		ALT, BOOST, MODE_SWITCH, JUMP, FORWARD;

		/** This key's bit in the flags byte. */
		public int bit() {
			return 1 << ordinal();
		}
	}

	/** The keys of one client, one bit per {@link Key}; id {@code good-old-times:keys}, client to server. */
	public record KeysPayload(byte flags) implements CustomPacketPayload {
		public static final Type<KeysPayload> TYPE = new Type<>(GoodOldTimes.id("keys"));
		public static final StreamCodec<ByteBuf, KeysPayload> CODEC = ByteBufCodecs.BYTE.map(KeysPayload::new, KeysPayload::flags);

		/** The payload of the keys held down. */
		public static KeysPayload of(Key... down) {
			int flags = 0;
			for (Key key : down) {
				flags |= key.bit();
			}
			return new KeysPayload((byte) flags);
		}

		@Override
		public Type<KeysPayload> type() {
			return TYPE;
		}
	}

	/** Server side: the last flags each player's client sent. */
	private static final Map<UUID, Byte> SENT = new ConcurrentHashMap<>();
	/** Client side: the local player's flags, written each client tick. */
	private static volatile byte local;

	private Ic2Keys() {
	}

	/**
	 * Whether {@code key} is down for {@code player}: on the server, as the player's client last
	 * said (up when it never said anything); on the client, the local keyboard.
	 */
	public static boolean isDown(Player player, Key key) {
		int flags = player.level().isClientSide() ? local : SENT.getOrDefault(player.getUUID(), (byte) 0);
		return (flags & key.bit()) != 0;
	}

	/** Client side: the flags of the local keyboard, read by {@link #isDown} on the client. */
	public static void setLocal(byte flags) {
		local = flags;
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(KeysPayload.TYPE, KeysPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(KeysPayload.TYPE, Ic2Keys::receive);
		ServerPlayConnectionEvents.DISCONNECT.register(Ic2Keys::onDisconnect);
	}

	/** The receiver of {@link KeysPayload}: the payload replaces what the player's client said before. */
	public static void receive(KeysPayload payload, ServerPlayNetworking.Context context) {
		SENT.put(context.player().getUUID(), payload.flags());
	}

	/** A player who leaves has no keys down any more. */
	public static void onDisconnect(ServerGamePacketListenerImpl handler, MinecraftServer server) {
		SENT.remove(handler.getPlayer().getUUID());
	}
}
