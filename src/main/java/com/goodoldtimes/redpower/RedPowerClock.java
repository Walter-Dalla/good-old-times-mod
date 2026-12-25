package com.goodoldtimes.redpower;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The clock the logic gates count by.
 *
 * <p>In 1.2.5 the world had a single clock: it moved one per tick and jumped to the morning when the players slept, so
 * every gate that waited for a tick was due on waking. Today the time of the game never jumps and the time of day is
 * apart, so this clock is the time of the game plus every jump the day made: what the overworld's clock advanced
 * beyond the ticks that ran. A command that moves the day forward is such a jump too, as it was then; one that makes the
 * day run faster, which 1.2.5 did not have, is none, and the gates keep their pace.
 */
public final class RedPowerClock {
	/** The jumps of a world, saved as {@code {jumps}} in {@code good-old-times:redpower_clock}. */
	public static final class Jumps extends SavedData {
		public static final Codec<Jumps> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.LONG.optionalFieldOf("jumps", 0L).forGetter(Jumps::sum)).apply(instance, Jumps::new));
		/** No data fixer, as {@code EtherState}. */
		public static final SavedDataType<Jumps> TYPE = new SavedDataType<>(
				GoodOldTimes.id("redpower_clock"), () -> new Jumps(0), CODEC, null);

		private long sum;

		public Jumps(long sum) {
			this.sum = sum;
		}

		public long sum() {
			return sum;
		}

		private void add(long ticks) {
			sum += ticks;
			setDirty();
		}
	}

	/** Both clocks when {@link #observe} last looked, the day with its part of a tick, and how much of it runs in a tick. */
	private record Reading(long game, double day, float rate) {
	}

	/** Null until the first look at a server. */
	private static @Nullable Reading last;

	private RedPowerClock() {
	}

	/** Watches the clocks of every server from now on. */
	public static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> forget());
		ServerTickEvents.END_SERVER_TICK.register(RedPowerClock::observe);
	}

	/** The time a gate counts by. */
	public static long now(ServerLevel level) {
		return level.getGameTime() + jumps(level);
	}

	/** How far {@link #now} is ahead of the time of the game. */
	public static long jumps(ServerLevel level) {
		return saved(level.getServer()).sum();
	}

	/** The time of day, which the sequencer points at. */
	public static long dayTime(ServerLevel level) {
		return level.getOverworldClockTime();
	}

	/** Adds what the day advanced beyond the game since the last look; a day set back or standing still adds nothing. */
	public static void observe(MinecraftServer server) {
		Reading reading = server.registryAccess().get(WorldClocks.OVERWORLD).map(clock -> server.clockManager().getInstance(clock))
				.map(day -> new Reading(server.overworld().getGameTime(), (double) day.totalTicks() + day.partialTick(), day.rate()))
				.orElse(null);
		if (last != null && reading != null) {
			float rate = Math.max(last.rate(), reading.rate());
			long jump = Math.round(reading.day() - last.day() - (reading.game() - last.game()) * (double) rate);
			if (jump > 0) {
				saved(server).add(jump);
			}
		}
		last = reading;
	}

	/** Forgets the last look: the clocks of another world are no jump of this one. */
	public static void forget() {
		last = null;
	}

	private static Jumps saved(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(Jumps.TYPE);
	}
}
