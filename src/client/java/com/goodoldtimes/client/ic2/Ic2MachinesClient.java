package com.goodoldtimes.client.ic2;

import com.goodoldtimes.ic2.Ic2Machines;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.WritableRegistry;

/**
 * Client registration of the IndustrialCraft 2 processing machines, called from
 * {@link Ic2Client#register()}: one screen constructor object per menu type (a client registry
 * refuses the same object twice).
 */
public final class Ic2MachinesClient {
	private Ic2MachinesClient() {
	}

	@SuppressWarnings("unchecked")
	public static void register() {
		// The vanilla helper takes a WritableRegistry; the client registry is declared as Registry.
		WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> screens =
				(WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN;
		MenuScreens.register(screens, Ic2Machines.ELECTRIC_MACHINE_MENU, ElectricMachineScreen::new);
		MenuScreens.register(screens, Ic2Machines.IRON_FURNACE_MENU, IronFurnaceScreen::new);
		MenuScreens.register(screens, Ic2Machines.INDUCTION_FURNACE_MENU, SpecialMachineScreen::new);
		MenuScreens.register(screens, Ic2Machines.CANNING_MACHINE_MENU, SpecialMachineScreen::new);
		MenuScreens.register(screens, Ic2Machines.ELECTROLYZER_MENU, SpecialMachineScreen::new);
		MenuScreens.register(screens, Ic2Machines.MASS_FABRICATOR_MENU, SpecialMachineScreen::new);
	}
}
