package com.goodoldtimes.client.ic2;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.ic2.Ic2Machines;

import net.minecraft.client.gui.screens.MenuScreens;

/**
 * Client registration of the IndustrialCraft 2 processing machines, called from
 * {@link Ic2Client#register()}: one screen constructor object per menu type (a client registry
 * refuses the same object twice).
 */
public final class Ic2MachinesClient {
	private Ic2MachinesClient() {
	}

	public static void register() {
		var screens = ClientRegistries.menuScreens();
		MenuScreens.register(screens, Ic2Machines.ELECTRIC_MACHINE_MENU, ElectricMachineScreen::new);
		MenuScreens.register(screens, Ic2Machines.IRON_FURNACE_MENU, IronFurnaceScreen::new);
		MenuScreens.register(screens, Ic2Machines.INDUCTION_FURNACE_MENU, SpecialMachineScreen::new);
		MenuScreens.register(screens, Ic2Machines.CANNING_MACHINE_MENU, SpecialMachineScreen::new);
		MenuScreens.register(screens, Ic2Machines.ELECTROLYZER_MENU, SpecialMachineScreen::new);
		MenuScreens.register(screens, Ic2Machines.MASS_FABRICATOR_MENU, SpecialMachineScreen::new);
	}
}
