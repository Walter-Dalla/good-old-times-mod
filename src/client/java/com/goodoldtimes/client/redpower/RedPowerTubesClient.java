package com.goodoldtimes.client.redpower;

import com.goodoldtimes.redpower.RedPowerTubes;

/** Client side of RedPower 2's pneumatic tubes. */
public final class RedPowerTubesClient {
	private RedPowerTubesClient() {
	}

	public static void register() {
		MicroModels.registerCore(RedPowerTubes.TUBE_BLOCK, new TubeDraw());
	}
}
