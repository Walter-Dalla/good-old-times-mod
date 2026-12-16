package com.goodoldtimes.client.advancedmachines;

import com.goodoldtimes.advancedmachines.AdvancedKind;
import com.goodoldtimes.advancedmachines.AdvancedMachines;
import com.goodoldtimes.client.ClientRegistries;

import net.minecraft.client.gui.screens.MenuScreens;

/**
 * Client registration of Advanced Machines: {@link AdvancedMachineScreen} for the menu type of each
 * machine, one screen constructor object per menu type (a client registry refuses the same object
 * twice).
 */
public final class AdvancedMachinesClient {
	private AdvancedMachinesClient() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	public static void register() {
		var screens = ClientRegistries.menuScreens();
		// Three call sites: a method reference in a loop is one cached object.
		MenuScreens.register(screens, AdvancedMachines.menuType(AdvancedKind.ROTARY_MACERATOR), AdvancedMachineScreen::new);
		MenuScreens.register(screens, AdvancedMachines.menuType(AdvancedKind.SINGULARITY_COMPRESSOR), AdvancedMachineScreen::new);
		MenuScreens.register(screens, AdvancedMachines.menuType(AdvancedKind.CENTRIFUGE_EXTRACTOR), AdvancedMachineScreen::new);
	}
}
