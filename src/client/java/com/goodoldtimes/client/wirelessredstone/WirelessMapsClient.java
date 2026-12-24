package com.goodoldtimes.client.wirelessredstone;

/** Client side of the wireless map. */
public final class WirelessMapsClient {
	private WirelessMapsClient() {
	}

	public static void register() {
		MapOverlay.register();
	}
}
