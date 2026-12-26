package com.goodoldtimes.redpower;

/** Registration of RedPower 2, divided by area like IndustrialCraft 2. */
public final class RedPower {
	private RedPower() {
	}

	/** Called once from {@code GoodOldTimes.onInitialize}. */
	public static void register() {
		RedPowerMaterials.register();
		RedPowerOres.register();
		RedPowerStone.register();
		RedPowerPlants.register();
		RedPowerTools.register();
		RedPowerPaint.register();
		RedPowerAlloy.register();
		RedPowerLighting.register();
		RedPowerMicro.register();
		RedPowerSaws.register();
		RedPowerCutting.register();
		RedPowerHandTools.register();
		RedPowerBench.register();
		RedPowerLogicParts.register();
		RedPowerWiring.register();
		RedPowerLogic.register();
		RedPowerTubes.register();
		RedPowerMachines.register();
		RedPowerControl.register();
	}
}
