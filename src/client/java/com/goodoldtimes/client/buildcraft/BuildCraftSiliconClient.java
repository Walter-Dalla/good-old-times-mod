package com.goodoldtimes.client.buildcraft;

import com.goodoldtimes.buildcraft.BuildCraftSilicon;

import net.minecraft.client.gui.screens.MenuScreens;

/**
 * Client registration of the Silicon area of BuildCraft: the assembly table's screen. Called from
 * {@link BuildCraftClient#register()}.
 */
final class BuildCraftSiliconClient {
	private BuildCraftSiliconClient() {
	}

	static void register() {
		MenuScreens.register(BuildCraftClient.screens(), BuildCraftSilicon.assemblyTableMenu(), AssemblyTableScreen::new);
	}
}
