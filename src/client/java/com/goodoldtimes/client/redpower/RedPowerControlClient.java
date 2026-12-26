package com.goodoldtimes.client.redpower;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.redpower.DisplayMenu;
import com.goodoldtimes.redpower.DisplayPayloads;
import com.goodoldtimes.redpower.RedPowerControl;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client side of RedPower 2's computer and its peripherals. */
public final class RedPowerControlClient {
	private RedPowerControlClient() {
	}

	public static void register() {
		ExpanderModel.register();
		MenuScreens.register(ClientRegistries.menuScreens(), RedPowerControl.CPU_MENU, CpuScreen::new);
		MenuScreens.register(ClientRegistries.menuScreens(), RedPowerControl.MONITOR_MENU, DisplayScreen::new);
		MenuScreens.register(ClientRegistries.menuScreens(), RedPowerControl.BUS_ID_MENU, BusIdScreen::new);
		ClientPlayNetworking.registerGlobalReceiver(DisplayPayloads.Rows.TYPE, (payload, context) -> {
			if (context.player().containerMenu instanceof DisplayMenu menu && menu.containerId == payload.containerId()) {
				menu.show(payload);
			}
		});
	}
}
