package com.goodoldtimes.ic2;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.goodoldtimes.ic2.item.QuantumRule;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * The quantum suit's per-player state on the server ({@link QuantumRule.State}: the leggings'
 * counter, the boots' jump charge and fall reserve), kept while the player is on the server and
 * dropped when the player leaves or dies. Registered from {@link Ic2Armor#register()}.
 */
public final class Ic2Quantum {
	private static final Map<UUID, QuantumRule.State> STATES = new ConcurrentHashMap<>();

	private Ic2Quantum() {
	}

	static void register() {
		ServerPlayConnectionEvents.DISCONNECT.register(Ic2Quantum::onDisconnect);
		ServerLivingEntityEvents.AFTER_DEATH.register(Ic2Quantum::onDeath);
	}

	/** The player's state, a new one for a player who has none. */
	public static QuantumRule.State state(Player player) {
		return STATES.computeIfAbsent(player.getUUID(), id -> new QuantumRule.State());
	}

	/** Whether the server keeps a state for the player. */
	public static boolean has(Player player) {
		return STATES.containsKey(player.getUUID());
	}

	/** A player who leaves starts over when back. */
	public static void onDisconnect(ServerGamePacketListenerImpl handler, MinecraftServer server) {
		STATES.remove(handler.getPlayer().getUUID());
	}

	/** A player who dies starts over on respawn. */
	public static void onDeath(LivingEntity entity, DamageSource source) {
		if (entity instanceof Player player) {
			STATES.remove(player.getUUID());
		}
	}
}
