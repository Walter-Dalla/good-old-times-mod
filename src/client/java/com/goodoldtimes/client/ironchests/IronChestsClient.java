package com.goodoldtimes.client.ironchests;

import com.goodoldtimes.ironchests.ChestVariant;
import com.goodoldtimes.ironchests.IronChestMenu;
import com.goodoldtimes.ironchests.IronChests;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.core.WritableRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Client registration of Iron Chests, called once from {@code GoodOldTimesClient.onInitializeClient}. */
public final class IronChestsClient {
	private IronChestsClient() {
	}

	@SuppressWarnings("unchecked")
	public static void register() {
		// The vanilla helpers take a WritableRegistry; the client registries are declared as Registry.
		WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> screens =
				(WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN;
		for (ChestVariant variant : ChestVariant.values()) {
			MenuScreens.register(screens, IronChests.menuType(variant), new ScreenFactory(variant));
		}
		BlockEntityRenderers.register(
				(WritableRegistry<BlockEntityRendererProvider<?, ?>>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
				IronChests.BLOCK_ENTITY_TYPE, IronChestRenderer::new);
	}

	/**
	 * One screen constructor per menu type. A registry refuses the same value twice, and
	 * {@code IronChestScreen::new} is one shared instance, so each variant gets its own object.
	 */
	private record ScreenFactory(ChestVariant variant) implements MenuScreens.ScreenConstructor<IronChestMenu, IronChestScreen> {
		@Override
		public IronChestScreen create(IronChestMenu menu, Inventory inventory, Component title) {
			return new IronChestScreen(menu, inventory, title);
		}
	}
}
