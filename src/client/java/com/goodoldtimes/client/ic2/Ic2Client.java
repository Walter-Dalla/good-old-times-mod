package com.goodoldtimes.client.ic2;

import com.goodoldtimes.ic2.Ic2;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.WritableRegistry;

/** Client registration of IndustrialCraft 2: the storage screen, the areas and the block loop sounds. */
public final class Ic2Client {
	private Ic2Client() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	@SuppressWarnings("unchecked")
	public static void register() {
		// The vanilla helper takes a WritableRegistry; the client registry is declared as Registry.
		MenuScreens.register((WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN,
				Ic2.EU_STORAGE_MENU, EuStorageScreen::new);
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
