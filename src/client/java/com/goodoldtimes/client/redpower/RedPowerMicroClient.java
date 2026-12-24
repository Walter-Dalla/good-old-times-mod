package com.goodoldtimes.client.redpower;

/** Client side of the microblocks. */
public final class RedPowerMicroClient {
	private RedPowerMicroClient() {
	}

	public static void register() {
		MicroModels.register();
		MicroHighlight.register();
	}
}
