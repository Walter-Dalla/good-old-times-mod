package com.goodoldtimes.forestry;

/** Registration of Forestry: the world resources, the parts, the fluids and the engines. */
public final class Forestry {
	private Forestry() {
	}

	/** Called once from {@code GoodOldTimes.onInitialize}. */
	public static void register() {
		ForestryResources.register();
		ForestryItems.register();
		ForestryFluids.register();
		ForestryEnergy.register();
	}
}
