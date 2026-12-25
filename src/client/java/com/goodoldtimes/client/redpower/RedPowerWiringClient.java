package com.goodoldtimes.client.redpower;

import com.goodoldtimes.redpower.RedPowerWiring;

/** Client side of RedPower 2's wires and cables. */
public final class RedPowerWiringClient {
	private RedPowerWiringClient() {
	}

	static void register() {
		MicroModels.registerCore(RedPowerWiring.WIRE_BLOCK, new WireDraw());
		WireItemModel.register();
	}
}
