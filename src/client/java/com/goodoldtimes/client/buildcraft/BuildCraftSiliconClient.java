package com.goodoldtimes.client.buildcraft;

import com.goodoldtimes.buildcraft.BuildCraftSilicon;
import com.goodoldtimes.client.ClientRegistries;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/**
 * Client registration of the Silicon area of BuildCraft: the assembly table's screen and the
 * laser's beam. Called from {@link BuildCraftClient#register()}.
 */
final class BuildCraftSiliconClient {
	private BuildCraftSiliconClient() {
	}

	static void register() {
		MenuScreens.register(ClientRegistries.menuScreens(), BuildCraftSilicon.assemblyTableMenu(), AssemblyTableScreen::new);
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), BuildCraftSilicon.LASER_BLOCK_ENTITY, LaserRenderer::new);
	}
}
