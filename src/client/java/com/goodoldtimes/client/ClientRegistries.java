package com.goodoldtimes.client;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.WritableRegistry;

/**
 * The two client registries as the vanilla register helpers want them. The helpers take a
 * {@link WritableRegistry}; the registries are declared as {@code Registry}, so the cast lives here once.
 */
public final class ClientRegistries {
	private ClientRegistries() {
	}

	/** The block entity renderer registry, writable. */
	@SuppressWarnings("unchecked")
	public static WritableRegistry<BlockEntityRendererProvider<?, ?>> blockEntityRenderers() {
		return (WritableRegistry<BlockEntityRendererProvider<?, ?>>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER;
	}

	/** The menu screen registry, writable. */
	@SuppressWarnings("unchecked")
	public static WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> menuScreens() {
		return (WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN;
	}
}
