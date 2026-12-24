package com.goodoldtimes.client.redpower;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.redpower.RedPowerBench;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client side of the project table. */
public final class RedPowerBenchClient {
	private RedPowerBenchClient() {
	}

	/** Called once from {@link RedPowerClient#register}. */
	public static void register() {
		MenuScreens.register(ClientRegistries.menuScreens(), RedPowerBench.PROJECT_TABLE_MENU, ProjectTableScreen::new);
	}
}
