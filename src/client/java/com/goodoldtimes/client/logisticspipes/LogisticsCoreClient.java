package com.goodoldtimes.client.logisticspipes;

import com.goodoldtimes.logisticspipes.LogisticsBlocks;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.core.WritableRegistry;

/** Client registration of Logistics Pipes: the pipe renderer and the registry helpers the other areas share. */
public final class LogisticsCoreClient {
	private LogisticsCoreClient() {
	}

	/** Called from {@code LogisticsPipesClient.register()}. */
	public static void register() {
		RouteDisplayClient.register();
		RoutingStatsScreen.register();
		BlockEntityRenderers.register(renderers(), LogisticsBlocks.PIPE, LogisticsPipeRenderer::new);
		MenuScreens.register(screens(), LogisticsBlocks.ITEM_SINK_MENU, ItemSinkScreen::new);
	}

	/** The vanilla helper takes a WritableRegistry; the client registry is declared as Registry. */
	@SuppressWarnings("unchecked")
	public static WritableRegistry<BlockEntityRendererProvider<?, ?>> renderers() {
		return (WritableRegistry<BlockEntityRendererProvider<?, ?>>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER;
	}

	/** Same cast for the screen registry. */
	@SuppressWarnings("unchecked")
	public static WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> screens() {
		return (WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN;
	}
}
