package com.goodoldtimes.client.redpower;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.redpower.RedPowerAlloy;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client registration of RedPower 2. */
public final class RedPowerClient {
	private RedPowerClient() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	public static void register() {
		var screens = ClientRegistries.menuScreens();
		MenuScreens.register(screens, RedPowerAlloy.ALLOY_FURNACE_MENU, AlloyFurnaceScreen::new);
		RedPowerMicroClient.register();
		RedPowerBenchClient.register();
		RedPowerLogicClient.register();
		RedPowerWiringClient.register();
		RedPowerTubesClient.register();
		RedPowerMachinesClient.register();
		RedPowerControlClient.register();
	}
}
