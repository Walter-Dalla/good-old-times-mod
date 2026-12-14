package com.goodoldtimes.client.buildcraft;

import com.goodoldtimes.buildcraft.BuildCraftBlueprints;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/**
 * Client registration of the Blueprints area of BuildCraft: the architect table's screen, and the
 * builder's screen and renderer. Called from {@link BuildCraftClient#register()}.
 */
final class BuildCraftBlueprintsClient {
	private BuildCraftBlueprintsClient() {
	}

	static void register() {
		MenuScreens.register(BuildCraftClient.screens(), BuildCraftBlueprints.architectTableMenu(), ArchitectScreen::new);
		MenuScreens.register(BuildCraftClient.screens(), BuildCraftBlueprints.builderMenu(), BuilderScreen::new);
		BlockEntityRenderers.register(BuildCraftClient.renderers(), BuildCraftBlueprints.BUILDER_BLOCK_ENTITY, BuilderRenderer::new);
	}
}
