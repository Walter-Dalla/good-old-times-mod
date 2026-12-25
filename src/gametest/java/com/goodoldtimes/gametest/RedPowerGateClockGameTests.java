package com.goodoldtimes.gametest;

import java.util.function.Consumer;

import com.goodoldtimes.redpower.RedPowerClock;
import com.goodoldtimes.redpower.RedPowerClock.Jumps;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.clock.WorldClock;

/** The clock the logic gates of RedPower count by, and the gates that show it. */
public class RedPowerGateClockGameTests {
	private static final int TICKS = 10;

	/** One per tick, plus only the jumps; and a tick that passes is no jump. */
	@GameTest
	public void gateClockFollowsGameTime(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		RedPowerClock.observe(level.getServer());
		long start = RedPowerClock.now(level);
		long[] jumps = new long[TICKS + 1];
		jumps[0] = RedPowerClock.jumps(level);
		for (int tick = 1; tick <= TICKS; tick++) {
			int passed = tick;
			helper.runAfterDelay(tick, () -> {
				RedPowerClock.observe(level.getServer());
				jumps[passed] = RedPowerClock.jumps(level);
				helper.assertValueEqual(RedPowerClock.now(level) - start, passed + jumps[passed] - jumps[0], "the time that passed");
			});
		}
		helper.runAfterDelay(TICKS + 1, () -> {
			// The day is one for every test: another may move it meanwhile, but not in each of the ticks.
			boolean still = false;
			for (int tick = 1; tick <= TICKS; tick++) {
				still |= jumps[tick] == jumps[tick - 1];
			}
			helper.assertTrue(still, "every tick counted as a jump");

			CompoundTag saved = (CompoundTag) Jumps.CODEC.encodeStart(NbtOps.INSTANCE, new Jumps(12_345_678_901L)).getOrThrow();
			helper.assertValueEqual(saved.getLongOr("jumps", 0), 12_345_678_901L, "the saved jumps");
			helper.assertValueEqual(Jumps.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().sum(), 12_345_678_901L, "the jumps read back");
			helper.assertValueEqual(Jumps.CODEC.parse(NbtOps.INSTANCE, new CompoundTag()).getOrThrow().sum(), 0L, "the jumps of a new world");
			helper.succeed();
		});
	}

	/** What the game does to the clock when the players have slept, down to the marker. */
	@GameTest
	public void gateClockJumpsOnWaking(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		withClock(level, clock -> {
			long now = RedPowerClock.now(level);
			long day = RedPowerClock.dayTime(level);
			level.clockManager().moveToTimeMarker(clock, ClockTimeMarkers.WAKE_UP_FROM_SLEEP);
			RedPowerClock.observe(level.getServer());
			long slept = RedPowerClock.dayTime(level) - day;
			helper.assertTrue(slept > 0, "waking moved the day by " + slept);
			helper.assertValueEqual(RedPowerClock.now(level) - now, slept, "the jump of the gate clock");
			RedPowerClock.observe(level.getServer());
			helper.assertValueEqual(RedPowerClock.now(level) - now, slept, "the jump, looked at twice");
		});
		helper.succeed();
	}

	@GameTest
	public void gateClockIgnoresAClockSetBack(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		withClock(level, clock -> {
			level.clockManager().addTicks(clock, 5000);
			RedPowerClock.observe(level.getServer());
			long now = RedPowerClock.now(level);
			level.clockManager().setTotalTicks(clock, RedPowerClock.dayTime(level) - 3000);
			RedPowerClock.observe(level.getServer());
			helper.assertValueEqual(RedPowerClock.now(level), now, "the gate clock after the day was set back");
			level.clockManager().addTicks(clock, 100);
			RedPowerClock.observe(level.getServer());
			helper.assertValueEqual(RedPowerClock.now(level), now + 100, "a jump after the day was set back");
		});
		helper.succeed();
	}

	/** Another world opened in the same session has its own day, far from that of the last one. */
	@GameTest
	public void gateClockStartsCleanOnANewServer(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		withClock(level, clock -> {
			long now = RedPowerClock.now(level);
			level.clockManager().addTicks(clock, 5000);
			RedPowerClock.forget();
			RedPowerClock.observe(level.getServer());
			helper.assertValueEqual(RedPowerClock.now(level), now, "the gate clock at the first look");
			level.clockManager().addTicks(clock, 100);
			RedPowerClock.observe(level.getServer());
			helper.assertValueEqual(RedPowerClock.now(level), now + 100, "a jump after the first look");
		});
		helper.succeed();
	}

	/** Lets a test move the day, and puts the day and the jumps back in the same tick: every other gate counts by them. */
	private static void withClock(ServerLevel level, Consumer<Holder<WorldClock>> test) {
		Holder<WorldClock> clock = level.getServer().overworld().dimensionType().defaultClock().orElseThrow();
		RedPowerClock.observe(level.getServer());
		long day = level.clockManager().getInstance(clock).totalTicks();
		long jumps = RedPowerClock.jumps(level);
		try {
			test.accept(clock);
		} finally {
			level.clockManager().setTotalTicks(clock, day);
			Jumps before = new Jumps(jumps);
			before.setDirty();
			level.getServer().overworld().getDataStorage().set(Jumps.TYPE, before);
			RedPowerClock.forget();
			RedPowerClock.observe(level.getServer());
		}
	}
}
