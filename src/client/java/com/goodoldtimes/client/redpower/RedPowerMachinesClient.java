package com.goodoldtimes.client.redpower;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.redpower.RedPowerMachines;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client side of RedPower 2's item machines. */
public final class RedPowerMachinesClient {
	private RedPowerMachinesClient() {
	}

	public static void register() {
		MenuScreens.register(ClientRegistries.menuScreens(), RedPowerMachines.MACHINE_MENU, MachineScreen::new);
	}
}
