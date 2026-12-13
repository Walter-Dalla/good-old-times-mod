package com.goodoldtimes.client.advancedmachines;

import com.goodoldtimes.advancedmachines.AdvancedKind;
import com.goodoldtimes.advancedmachines.AdvancedMachines;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.WritableRegistry;

/**
 * Client registration of Advanced Machines: {@link AdvancedMachineScreen} for the menu type of each
 * machine, one screen constructor object per menu type (a client registry refuses the same object
 * twice).
 */
public final class AdvancedMachinesClient {
	private AdvancedMachinesClient() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	@SuppressWarnings("unchecked")
	public static void register() {
		// The vanilla helper takes a WritableRegistry; the client registry is declared as Registry.
		WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> screens =
				(WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN;
		// Three call sites: a method reference in a loop is one cached object.
		MenuScreens.register(screens, AdvancedMachines.menuType(AdvancedKind.ROTARY_MACERATOR), AdvancedMachineScreen::new);
		MenuScreens.register(screens, AdvancedMachines.menuType(AdvancedKind.SINGULARITY_COMPRESSOR), AdvancedMachineScreen::new);
		MenuScreens.register(screens, AdvancedMachines.menuType(AdvancedKind.CENTRIFUGE_EXTRACTOR), AdvancedMachineScreen::new);
	}
}
