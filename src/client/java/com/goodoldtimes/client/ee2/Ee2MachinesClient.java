package com.goodoldtimes.client.ee2;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.ee2.Ee2Machines;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** Client side of the machines of Equivalent Exchange 2. */
public final class Ee2MachinesClient {
	private Ee2MachinesClient() {
	}

	static void register() {
		MenuScreens.register(ClientRegistries.menuScreens(), Ee2Machines.CONDENSER_MENU, CondenserScreen::new);
		MenuScreens.register(ClientRegistries.menuScreens(), Ee2Machines.MATTER_FURNACE_MENU, MatterFurnaceScreen::new);
		BlockEntityRenderers.register(
				ClientRegistries.blockEntityRenderers(), Ee2Machines.ENERGY_CONDENSER_BLOCK_ENTITY, CondenserRenderer::new);
	}
}
