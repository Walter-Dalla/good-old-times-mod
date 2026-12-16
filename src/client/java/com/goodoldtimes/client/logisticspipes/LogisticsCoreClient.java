package com.goodoldtimes.client.logisticspipes;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** Client registration of Logistics Pipes: the pipe renderer and the item sink screen. */
public final class LogisticsCoreClient {
	private LogisticsCoreClient() {
	}

	/** Called from {@code LogisticsPipesClient.register()}. */
	public static void register() {
		RouteDisplayClient.register();
		RoutingStatsScreen.register();
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), LogisticsBlocks.PIPE, LogisticsPipeRenderer::new);
		MenuScreens.register(ClientRegistries.menuScreens(), LogisticsBlocks.ITEM_SINK_MENU, ItemSinkScreen::new);
	}
}
