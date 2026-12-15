package com.goodoldtimes.enderstorage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/**
 * Whether anyone has a frequency open ({@code docs/modpack/enderstorage.md} § Bolsa): the pouch is
 * drawn open while its frequency's inventory is open by anyone, anywhere. The server tells every
 * player when a frequency's open count leaves 0 ({@code open = true}) and when it gets back to 0
 * ({@code open = false}), and tells a player who joins which frequencies are open at that moment.
 * Id {@code good-old-times:ender_open}, server to client.
 */
public record EnderOpenPayload(int frequency, boolean open) implements CustomPacketPayload {
	public static final Type<EnderOpenPayload> TYPE = new Type<>(GoodOldTimes.id("ender_open"));
	public static final StreamCodec<RegistryFriendlyByteBuf, EnderOpenPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, EnderOpenPayload::frequency,
			ByteBufCodecs.BOOL, EnderOpenPayload::open,
			EnderOpenPayload::new);

	/** Every broadcast, once each whatever the number of players it reached; read by the gametests. */
	public static final List<EnderOpenPayload> SENT = Collections.synchronizedList(new ArrayList<>());

	/** The frequencies open right now on the running server, for the players who join. */
	private static final Set<Integer> OPEN = ConcurrentHashMap.newKeySet();
	private static volatile @Nullable MinecraftServer server;

	@Override
	public Type<EnderOpenPayload> type() {
		return TYPE;
	}

	/**
	 * Called once from {@link EnderStorage#register()}, which also makes {@link #broadcast} the
	 * open listener of {@link EnderStorageState}.
	 */
	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
		// The open counts live in the running server's saved data: forget them with that server.
		ServerLifecycleEvents.SERVER_STARTED.register(started -> {
			OPEN.clear();
			server = started;
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(stopped -> {
			server = null;
			OPEN.clear();
		});
		ServerPlayConnectionEvents.JOIN.register(EnderOpenPayload::onJoin);
	}

	/** Tells every player who can hear it that {@code frequency} was opened or closed, and records it in {@link #SENT}. */
	public static void broadcast(int frequency, boolean open) {
		if (open) {
			OPEN.add(frequency);
		} else {
			OPEN.remove(frequency);
		}
		EnderOpenPayload payload = new EnderOpenPayload(frequency, open);
		SENT.add(payload);
		MinecraftServer running = server;
		if (running == null) {
			return;
		}
		for (ServerPlayer player : PlayerLookup.all(running)) {
			if (ServerPlayNetworking.canSend(player, TYPE)) {
				ServerPlayNetworking.send(player, payload);
			}
		}
	}

	/** A player who joins hears of every frequency open at that moment. */
	private static void onJoin(ServerGamePacketListenerImpl handler, PacketSender sender, MinecraftServer joined) {
		ServerPlayer player = handler.getPlayer();
		if (!ServerPlayNetworking.canSend(player, TYPE)) {
			return;
		}
		EnderStorageState state = EnderStorageState.get(joined);
		for (int frequency : OPEN) {
			if (state.inventory(frequency).openCount() > 0) {
				ServerPlayNetworking.send(player, new EnderOpenPayload(frequency, true));
			}
		}
	}
}
