package com.goodoldtimes.client.buildcraft;

import com.goodoldtimes.buildcraft.BuildCraftBuilders;
import com.goodoldtimes.client.ClientRegistries;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/**
 * Client registration of the Builders area of BuildCraft: the renderers of the land mark's and the
 * path mark's lines, and the filler's box and screen. Called from {@link BuildCraftClient#register()}.
 */
final class BuildCraftBuildersClient {
	private BuildCraftBuildersClient() {
	}

	static void register() {
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), BuildCraftBuilders.LAND_MARK_BLOCK_ENTITY, MarkRenderer::new);
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), BuildCraftBuilders.PATH_MARK_BLOCK_ENTITY, PathMarkRenderer::new);
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), BuildCraftBuilders.FILLER_BLOCK_ENTITY, FillerRenderer::new);
		MenuScreens.register(ClientRegistries.menuScreens(), BuildCraftBuilders.fillerMenu(), FillerScreen::new);
	}
}
