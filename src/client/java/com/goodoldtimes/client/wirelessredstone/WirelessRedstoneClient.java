package com.goodoldtimes.client.wirelessredstone;

/** Client registration of Wireless Redstone, divided by area. */
public final class WirelessRedstoneClient {
	private WirelessRedstoneClient() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	public static void register() {
		WirelessFrequencyClient.register();
		WirelessWorldClient.register();
		WirelessDevicesClient.register();
		WirelessSniffersClient.register();
		WirelessMapsClient.register();
		WirelessEntitiesClient.register();
		WirelessPartsClient.register();
	}
}
