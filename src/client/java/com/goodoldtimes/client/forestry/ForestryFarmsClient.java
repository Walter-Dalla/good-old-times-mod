package com.goodoldtimes.client.forestry;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.forestry.ForestryMills;
import com.goodoldtimes.forestry.ForestryPlanters;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.core.WritableRegistry;

/** Client registration of the Forestry farms: the planters and the mills. */
final class ForestryFarmsClient {
	private ForestryFarmsClient() {
	}

	static void register() {
		WritableRegistry<BlockEntityRendererProvider<?, ?>> renderers = ClientRegistries.blockEntityRenderers();
		BlockEntityRenderers.register(renderers, ForestryPlanters.BLOCK_ENTITY, context -> new PlanterRenderer());
		// One lambda for each mill: a registry refuses the same value twice.
		BlockEntityRenderers.register(renderers, ForestryMills.FORESTER_ENTITY, context -> new MillRenderer());
		BlockEntityRenderers.register(renderers, ForestryMills.RAINMAKER_ENTITY, context -> new MillRenderer());
		BlockEntityRenderers.register(renderers, ForestryMills.TREETAP_ENTITY, context -> new MillRenderer());
		WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> screens = ClientRegistries.menuScreens();
		MenuScreens.register(screens, ForestryPlanters.MENU, PlanterScreen::new);
		MenuScreens.register(screens, ForestryMills.FORESTER_MENU, ForesterScreen::new);
	}
}
