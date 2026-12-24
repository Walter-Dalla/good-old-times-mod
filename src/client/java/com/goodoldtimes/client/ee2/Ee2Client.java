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
		Ee2EnergyClient.register();
		Ee2MachinesClient.register();
		Ee2PedestalClient.register();
		Ee2TorchClient.register();
		Ee2NovaClient.register();
		Ee2ToolsClient.register();
		Ee2ArmorClient.register();
		Ee2ElementsClient.register();
		Ee2RingsClient.register();
		Ee2DevicesClient.register();
	}
}
