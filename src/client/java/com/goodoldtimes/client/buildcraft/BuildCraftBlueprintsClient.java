package com.goodoldtimes.client.buildcraft;

import com.goodoldtimes.buildcraft.BlueprintLibraryMenu;
import com.goodoldtimes.buildcraft.BuildCraftBlueprints;
import com.goodoldtimes.client.ClientRegistries;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/**
 * Client registration of the Blueprints area of BuildCraft: the architect table's screen, the
 * builder's screen and renderer, and the blueprint library's screen with the receiver of the page
 * the server sends it. Called from {@link BuildCraftClient#register()}.
 */
final class BuildCraftBlueprintsClient {
	private BuildCraftBlueprintsClient() {
	}

	static void register() {
		MenuScreens.register(ClientRegistries.menuScreens(), BuildCraftBlueprints.architectTableMenu(), ArchitectScreen::new);
		MenuScreens.register(ClientRegistries.menuScreens(), BuildCraftBlueprints.builderMenu(), BuilderScreen::new);
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), BuildCraftBlueprints.BUILDER_BLOCK_ENTITY, BuilderRenderer::new);
		MenuScreens.register(ClientRegistries.menuScreens(), BuildCraftBlueprints.blueprintLibraryMenu(), BlueprintLibraryScreen::new);
		ClientPlayNetworking.registerGlobalReceiver(BlueprintLibraryMenu.PagePayload.TYPE, (payload, context) -> {
			if (context.player().containerMenu instanceof BlueprintLibraryMenu menu) {
				menu.acceptPage(payload);
			}
		});
	}
}
