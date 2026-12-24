package com.goodoldtimes.client.buildcraft;

import com.goodoldtimes.buildcraft.builders.BuildRobot;

/**
 * The energy laser of BuildCraft 3.1.5, as the assembly laser, the builder's robot and the quarry's
 * robot draw it: the power a robot's queue gives it, the texture its mean power picks and the place
 * of the texture that runs along the beam.
 */
final class RobotBeamGeometry {
	/** Places of the box's texture start along the sheet, from {@link #STAGES} pixels in down to 1. */
	static final int STAGES = 40;
	/** Ticks each place lasts. */
	static final int STAGE_TICKS = 3;

	private RobotBeamGeometry() {
	}

	/** The laser's power in a tick with {@code queued} actions: the queue's fill times four. */
	static float power(int queued) {
		return (float) queued / BuildRobot.MAX_QUEUED * 4.0F;
	}

	/** Texture number, 1 (weakest) to 4, for the mean power a tick. */
	static int level(float mean) {
		if (mean <= 1.0F) {
			return 1;
		}
		if (mean <= 2.0F) {
			return 2;
		}
		return mean <= 3.0F ? 3 : 4;
	}

	/** Index of the beam box shown at {@code time} ticks, 0 to {@link #STAGES} - 1. */
	static int stage(double time) {
		return (int) Math.floorMod((long) Math.floor(time / STAGE_TICKS), (long) STAGES);
	}
}
