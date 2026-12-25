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
	private static final float FAST = 3.5F;
	private static final int FAST_TICKS = 5;

	/** One per tick, in each of the ticks; only one in which another test moved the day, which is everyone's, is let go. */
	@GameTest
	public void gateClockFollowsGameTime(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		RedPowerClock.observe(level.getServer());
		long[] now = new long[TICKS + 1];
		long[] day = new long[TICKS + 1];
		now[0] = RedPowerClock.now(level);
		day[0] = RedPowerClock.dayTime(level);
		for (int tick = 1; tick <= TICKS; tick++) {
			int passed = tick;
			helper.runAfterDelay(tick, () -> {
				RedPowerClock.observe(level.getServer());
				now[passed] = RedPowerClock.now(level);
				day[passed] = RedPowerClock.dayTime(level);
				if (day[passed] - day[passed - 1] <= 1) {
					helper.assertValueEqual(now[passed] - now[passed - 1], 1L, "the gate clock in the tick " + passed);
				}
			});
		}
		helper.runAfterDelay(TICKS + 1, () -> {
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

	/** A day of three and a half ticks in each tick: the gates keep their pace, and a jump is still one. */
	@GameTest
	public void gateClockIgnoresAFasterDay(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Holder<WorldClock> clock = overworldClock(level);
		float before = level.clockManager().getInstance(clock).rate();
		helper.runBeforeTestEnd(() -> level.clockManager().setRate(clock, before));
		level.clockManager().setRate(clock, FAST);
		RedPowerClock.observe(level.getServer());
		long[] now = {RedPowerClock.now(level)};
		long[] day = {RedPowerClock.dayTime(level)};
		int[] fast = {0};
		for (int tick = 1; tick <= FAST_TICKS; tick++) {
			helper.runAfterDelay(tick, () -> {
				RedPowerClock.observe(level.getServer());
				long passed = RedPowerClock.dayTime(level) - day[0];
				if (passed <= Math.ceil(FAST)) {
					helper.assertValueEqual(RedPowerClock.now(level) - now[0], 1L, "the gate clock in a tick of a faster day");
				}
				fast[0] += passed > 1 ? 1 : 0;
				now[0] = RedPowerClock.now(level);
				day[0] = RedPowerClock.dayTime(level);
			});
		}
		helper.runAfterDelay(FAST_TICKS + 1, () -> {
			helper.assertTrue(fast[0] > 0, "the day did not run faster");
			withClock(level, same -> {
				long start = RedPowerClock.now(level);
				level.clockManager().addTicks(same, 5000);
				RedPowerClock.observe(level.getServer());
				helper.assertValueEqual(RedPowerClock.now(level) - start, 5000L, "the jump of a faster day");
			});
			helper.succeed();
		});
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
		Holder<WorldClock> clock = overworldClock(level);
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

	private static Holder<WorldClock> overworldClock(ServerLevel level) {
		return level.getServer().overworld().dimensionType().defaultClock().orElseThrow();
	}
}
