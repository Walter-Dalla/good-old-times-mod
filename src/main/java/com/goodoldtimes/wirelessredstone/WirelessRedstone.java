package com.goodoldtimes.wirelessredstone;

/** Registration of Wireless Redstone, divided by area. */
public final class WirelessRedstone {
	private WirelessRedstone() {
	}

	/** Called once from {@code GoodOldTimes.onInitialize}. */
	public static void register() {
		WirelessItems.register();
		WirelessFrequency.register();
		WirelessWorld.register();
		WirelessDevices.register();
		WirelessSniffers.register();
		WirelessMaps.register();
		WirelessEntities.register();
		WirelessParts.register();
	}
}
