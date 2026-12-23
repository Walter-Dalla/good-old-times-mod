package com.goodoldtimes.forestry;

/** Registration of Forestry: the world resources, the parts, the fluids, the engines and the bio generator. */
public final class Forestry {
	private Forestry() {
	}

	/** Called once from {@code GoodOldTimes.onInitialize}. */
	public static void register() {
		ForestryResources.register();
		ForestryItems.register();
		ForestryFluids.register();
		ForestryEnergy.register();
		ForestryGenerator.register();
		ForestryContainers.register();
		ForestryRecipes.register();
		ForestryBottling.register();
		ForestryBrewing.register();
		ForestryWorkshop.register();
		ForestrySoil.register();
		ForestryPlanters.register();
		ForestryHarvesters.register();
		ForestryMills.register();
		ForestryBeeProducts.register();
		ForestryBees.register();
		ForestryApiary.register();
		ForestryApiarist.register();
		ForestryBackpacks.register();
		ForestryCrates.register();
		ForestryGear.register();
	}
}
