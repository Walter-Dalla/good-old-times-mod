package com.goodoldtimes.client.ic2;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.ic2.Ic2;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client registration of IndustrialCraft 2: the storage screen, the areas and the block loop sounds. */
public final class Ic2Client {
	private Ic2Client() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	public static void register() {
		MenuScreens.register(ClientRegistries.menuScreens(), Ic2.EU_STORAGE_MENU, EuStorageScreen::new);
		Ic2MachinesClient.register();
		Ic2GeneratorsClient.register();
		Ic2ItemsClient.register();
		Ic2ExplosivesClient.register();
		Ic2MiningClient.register();
		Ic2PersonalClient.register();
		Ic2ReactorClient.register();
		Ic2CropsClient.register();
		Ic2BlockLoopSounds.register();
	}
}
