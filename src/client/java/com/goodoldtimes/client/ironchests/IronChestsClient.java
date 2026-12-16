package com.goodoldtimes.client.ironchests;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.ironchests.ChestVariant;
import com.goodoldtimes.ironchests.IronChestMenu;
import com.goodoldtimes.ironchests.IronChests;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Client registration of Iron Chests, called once from {@code GoodOldTimesClient.onInitializeClient}. */
public final class IronChestsClient {
	private IronChestsClient() {
	}

	public static void register() {
		var screens = ClientRegistries.menuScreens();
		for (ChestVariant variant : ChestVariant.values()) {
			MenuScreens.register(screens, IronChests.menuType(variant), new ScreenFactory(variant));
		}
		BlockEntityRenderers.register(
				ClientRegistries.blockEntityRenderers(), IronChests.BLOCK_ENTITY_TYPE, IronChestRenderer::new);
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
