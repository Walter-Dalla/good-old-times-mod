package com.goodoldtimes.client.buildcraft;

import com.goodoldtimes.buildcraft.BuildCraftBlueprints;

import net.minecraft.client.gui.screens.MenuScreens;

/**
 * Client registration of the Blueprints area of BuildCraft: the architect table's screen. Called
 * from {@link BuildCraftClient#register()}.
 */
final class BuildCraftBlueprintsClient {
	private BuildCraftBlueprintsClient() {
	}

	static void register() {
		MenuScreens.register(BuildCraftClient.screens(), BuildCraftBlueprints.architectTableMenu(), ArchitectScreen::new);
	}
}
