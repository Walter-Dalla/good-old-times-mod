package com.goodoldtimes.client.forestry;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.client.forestry.FactoryMachineGeometry.Tanks;
import com.goodoldtimes.forestry.ForestryBrewing;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** Client registration of the Forestry brewing area: fermenter, still and squeezer. */
final class ForestryBrewingClient {
	private ForestryBrewingClient() {
	}

	static void register() {
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), ForestryBrewing.FERMENTER_ENTITY,
				context -> new FactoryMachineRenderer(ForestryBrewing.FERMENTER_ID, Tanks.BOTH));
		MenuScreens.register(ClientRegistries.menuScreens(), ForestryBrewing.FERMENTER_MENU, FermenterScreen::new);
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), ForestryBrewing.STILL_ENTITY,
				context -> new FactoryMachineRenderer(ForestryBrewing.STILL_ID, Tanks.BOTH));
		MenuScreens.register(ClientRegistries.menuScreens(), ForestryBrewing.STILL_MENU, StillScreen::new);
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), ForestryBrewing.SQUEEZER_ENTITY,
				context -> new FactoryMachineRenderer(ForestryBrewing.SQUEEZER_ID, Tanks.PRODUCT));
		MenuScreens.register(ClientRegistries.menuScreens(), ForestryBrewing.SQUEEZER_MENU, SqueezerScreen::new);
	}
}
