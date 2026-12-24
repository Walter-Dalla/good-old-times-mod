package com.goodoldtimes.client.wirelessredstone;

/** Client side of the ether in the world: the bolts. */
public final class WirelessWorldClient {
	private WirelessWorldClient() {
	}

	public static void register() {
		BoltRenderer.register();
	}
}
