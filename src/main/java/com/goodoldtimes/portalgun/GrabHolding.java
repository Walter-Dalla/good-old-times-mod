package com.goodoldtimes.portalgun;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.Nullable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Which player holds which entity with the grab key, on the server. */
public final class GrabHolding {
	private record Held(ServerPlayer player, Entity entity) {
	}

	private static final Map<UUID, Held> HELD = new ConcurrentHashMap<>();

	private GrabHolding() {
	}

	/** Whether a player holds {@code entity}. */
	public static boolean isHeld(Entity entity) {
		return holderOf(entity) != null;
	}

	/** The player who holds {@code entity}, or null. */
	public static @Nullable ServerPlayer holderOf(Entity entity) {
		for (Held held : HELD.values()) {
			if (held.entity() == entity) {
				return held.player();
			}
		}
		return null;
	}
}
