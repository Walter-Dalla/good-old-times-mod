package com.goodoldtimes.gametest;

import com.goodoldtimes.redpower.RedPowerClock;
import com.goodoldtimes.redpower.RedPowerClock.Jumps;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;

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
}
