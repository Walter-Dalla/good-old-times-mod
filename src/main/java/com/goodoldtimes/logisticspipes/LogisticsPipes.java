package com.goodoldtimes.logisticspipes;

/** Registration of Logistics Pipes, split by area. */
public final class LogisticsPipes {
	private LogisticsPipes() {
	}

	/** Called once from {@code GoodOldTimes.onInitialize}. */
	public static void register() {
		LogisticsBlocks.register();
		LogisticsItems.register();
		LogisticsRequesting.register();
		LogisticsCrafting.register();
		LogisticsSupplying.register();
		LogisticsChassis.register();
		LogisticsGates.register();
	}
}
