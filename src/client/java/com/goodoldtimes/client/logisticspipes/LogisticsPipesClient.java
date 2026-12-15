package com.goodoldtimes.client.logisticspipes;

/** Client registration of Logistics Pipes; delegates to one class per area. */
public final class LogisticsPipesClient {
	private LogisticsPipesClient() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	public static void register() {
		LogisticsCoreClient.register();
		LogisticsRequestingClient.register();
		LogisticsCraftingClient.register();
		LogisticsSupplyingClient.register();
		LogisticsChassisClient.register();
	}
}
