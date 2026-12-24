package com.goodoldtimes.client.ee2;

/** Client registration of Equivalent Exchange 2, one class per area. */
public final class Ee2Client {
	private Ee2Client() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	public static void register() {
		Ee2EmcClient.register();
		Ee2PowerClient.register();
		Ee2TabletClient.register();
		Ee2StoneClient.register();
		Ee2ChestClient.register();
		Ee2BagClient.register();
	}
}
