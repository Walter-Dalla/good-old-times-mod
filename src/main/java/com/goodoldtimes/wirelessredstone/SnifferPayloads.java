package com.goodoldtimes.wirelessredstone;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.wirelessredstone.ether.Ether;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * What the screen of a sniffer receives. Opening it sends the state of every frequency, then each
 * change as it happens, until the screen closes or the player dies or leaves. A jammed player is told
 * so and hears nothing; when the jam ends the whole state goes again. The spec is the section
 * "Farejadores" of {@code docs/modpack/wireless-redstone.md}.
 */
public final class SnifferPayloads {
	/** A player with the screen open; {@code jammed} is what the client was last told. */
	private static final class Watcher {
		private final ServerPlayer player;
		private final Consumer<CustomPacketPayload> connection;
		private boolean jammed;

		private Watcher(ServerPlayer player, Consumer<CustomPacketPayload> connection) {
			this.player = player;
			this.connection = connection;
		}

		private void tellAll(Ether ether) {
			jammed = JamServer.isJammed(player);
			connection.accept(jammed ? Jammed.INSTANCE : State.of(ether));
		}
	}

	private static final Map<UUID, Watcher> WATCHERS = new HashMap<>();
	private static final Ether.FrequencyListener LISTENER = SnifferPayloads::changed;
	/** The ether {@link #LISTENER} is in; null while nobody watches. */
	private static @Nullable Ether heard;

	private SnifferPayloads() {
	}

	/** Open the screen of a sniffer; id {@code good-old-times:wireless_sniffer_open}, server to client. */
	public record Open(boolean isPrivate) implements CustomPacketPayload {
		public static final Type<Open> TYPE = new Type<>(GoodOldTimes.id("wireless_sniffer_open"));
		public static final StreamCodec<ByteBuf, Open> CODEC = ByteBufCodecs.BOOL.map(Open::new, Open::isPrivate);

		@Override
		public Type<Open> type() {
			return TYPE;
		}
	}

	/**
	 * Which frequencies are on, one bit each from frequency 1 at the lowest bit of the first byte; id
	 * {@code good-old-times:wireless_sniffer_state}, server to client. The player is not jammed.
	 */
	public record State(byte[] bits) implements CustomPacketPayload {
		/** Bytes that hold every frequency. */
		public static final int BYTES = Ether.MAX_FREQUENCY / Byte.SIZE;
		public static final Type<State> TYPE = new Type<>(GoodOldTimes.id("wireless_sniffer_state"));
		public static final StreamCodec<ByteBuf, State> CODEC = ByteBufCodecs.fixedSizeByteArray(BYTES).map(State::new, State::bits);

		static State of(Ether ether) {
			byte[] bits = new byte[BYTES];
			for (int index = 0; index < Ether.MAX_FREQUENCY; index++) {
				if (ether.isOn(index + 1)) {
					bits[index / Byte.SIZE] |= (byte) (1 << index % Byte.SIZE);
				}
			}
			return new State(bits);
		}

		public boolean isOn(int frequency) {
			int index = frequency - 1;
			return (bits[index / Byte.SIZE] & 1 << index % Byte.SIZE) != 0;
		}

		@Override
		public Type<State> type() {
			return TYPE;
		}
	}

	/** One frequency went on or off; id {@code good-old-times:wireless_sniffer_change}, server to client. */
	public record Change(int frequency, boolean on) implements CustomPacketPayload {
		public static final Type<Change> TYPE = new Type<>(GoodOldTimes.id("wireless_sniffer_change"));
		public static final StreamCodec<ByteBuf, Change> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Change::frequency, ByteBufCodecs.BOOL, Change::on, Change::new);

		@Override
		public Type<Change> type() {
			return TYPE;
		}
	}

	/** The player is jammed, until the next {@link State}; id {@code good-old-times:wireless_sniffer_jammed}, server to client. */
	public record Jammed() implements CustomPacketPayload {
		public static final Jammed INSTANCE = new Jammed();
		public static final Type<Jammed> TYPE = new Type<>(GoodOldTimes.id("wireless_sniffer_jammed"));
		public static final StreamCodec<ByteBuf, Jammed> CODEC = StreamCodec.unit(INSTANCE);

		@Override
		public Type<Jammed> type() {
			return TYPE;
		}
	}

	/** The screen closed; id {@code good-old-times:wireless_sniffer_closed}, client to server. */
	public record Closed() implements CustomPacketPayload {
		public static final Closed INSTANCE = new Closed();
		public static final Type<Closed> TYPE = new Type<>(GoodOldTimes.id("wireless_sniffer_closed"));
		public static final StreamCodec<ByteBuf, Closed> CODEC = StreamCodec.unit(INSTANCE);

		@Override
		public Type<Closed> type() {
			return TYPE;
		}
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Open.TYPE, Open.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(State.TYPE, State.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Change.TYPE, Change.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Jammed.TYPE, Jammed.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Closed.TYPE, Closed.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Closed.TYPE, SnifferPayloads::closed);
		ServerTickEvents.END_SERVER_TICK.register(SnifferPayloads::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			WATCHERS.clear();
			forgetIfAlone();
		});
	}

	/** Opens the screen of a sniffer for {@code player} and keeps it up to date. */
	static void open(ServerPlayer player, boolean isPrivate) {
		open(player, isPrivate, payload -> {
			if (ServerPlayNetworking.canSend(player, payload.type())) {
				ServerPlayNetworking.send(player, payload);
			}
		});
	}

	/**
	 * As {@link #open(ServerPlayer, boolean)}, giving what is sent to {@code connection}: a player of the
	 * gametests has none that accepts it. Nothing happens while the screen is taken to be open: over a slow
	 * connection the button held uses the item again before the screen shows, and the {@link Closed} of the
	 * first screen would silence a second one.
	 */
	public static void open(ServerPlayer player, boolean isPrivate, Consumer<CustomPacketPayload> connection) {
		Watcher old = WATCHERS.get(player.getUUID());
		if (old != null && old.player == player) {
			return;
		}
		if (heard == null) {
			heard = EtherState.get(player.level().getServer()).ether();
			heard.addFrequencyListener(LISTENER);
		}
		Watcher watcher = new Watcher(player, connection);
		WATCHERS.put(player.getUUID(), watcher);
		connection.accept(new Open(isPrivate));
		watcher.tellAll(heard);
	}

	/** Receiver of {@link Closed}. */
	public static void closed(Closed payload, ServerPlayNetworking.Context context) {
		WATCHERS.remove(context.player().getUUID());
		forgetIfAlone();
	}

	/** Whether the server takes the player to have the screen of a sniffer open. */
	public static boolean isWatching(Player player) {
		return WATCHERS.containsKey(player.getUUID());
	}

	private static void changed(int frequency, boolean on) {
		Change change = new Change(frequency, on);
		for (Watcher watcher : List.copyOf(WATCHERS.values())) {
			if (!watcher.jammed) {
				watcher.connection.accept(change);
			}
		}
	}

	/** Drops who died or left, and tells who was jammed or freed. */
	private static void tick(MinecraftServer server) {
		if (heard == null) {
			return;
		}
		// Leaving takes the player out of the world, and one out of the world is not alive.
		WATCHERS.values().removeIf(watcher -> !watcher.player.isAlive());
		for (Watcher watcher : WATCHERS.values()) {
			if (watcher.jammed != JamServer.isJammed(watcher.player)) {
				watcher.tellAll(heard);
			}
		}
		forgetIfAlone();
	}

	/** Stops listening when nobody watches. */
	private static void forgetIfAlone() {
		if (heard != null && WATCHERS.isEmpty()) {
			heard.removeFrequencyListener(LISTENER);
			heard = null;
		}
	}
}
