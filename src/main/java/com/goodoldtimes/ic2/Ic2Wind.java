package com.goodoldtimes.ic2;

import java.util.HashMap;
import java.util.Map;

import com.goodoldtimes.ic2.generator.Wind;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;

/**
 * The wind of the wind mills: one {@link Wind} per running server, made on first use, stepped
 * once per server tick and dropped when the server stops. Never saved: as in 1.2.5, each launch
 * draws a new strength.
 */
public final class Ic2Wind {
	private static final Map<MinecraftServer, Wind> WINDS = new HashMap<>();

	private Ic2Wind() {
	}

	/** Called once from {@code Ic2Generators.register()}. */
	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> wind(server).tick());
		ServerLifecycleEvents.SERVER_STOPPED.register(WINDS::remove);
	}

	/** The wind of {@code server}, made on first use with a random source of its own. */
	public static Wind wind(MinecraftServer server) {
		return WINDS.computeIfAbsent(server, key -> {
			RandomSource random = RandomSource.create();
			return new Wind(random::nextInt);
		});
	}
}
