package com.goodoldtimes.client.ic2;

import com.goodoldtimes.ic2.GeneratorMenu;
import com.goodoldtimes.ic2.Ic2Generators;
import com.goodoldtimes.ic2.generator.GeneratorKind;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.WritableRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Client registration of the IndustrialCraft 2 generators: one screen per kind; called from {@link Ic2Client#register()}. */
public final class Ic2GeneratorsClient {
	private Ic2GeneratorsClient() {
	}

	@SuppressWarnings("unchecked")
	public static void register() {
		// The vanilla helper takes a WritableRegistry; the client registry is declared as Registry.
		WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> screens =
				(WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN;
		for (GeneratorKind kind : Ic2Generators.kinds()) {
			MenuScreens.register(screens, Ic2Generators.menuType(kind), new ScreenFactory(kind));
		}
	}

	/**
	 * One screen constructor per menu type. A registry refuses the same value twice, and
	 * {@code GeneratorScreen::new} is one shared instance, so each kind gets its own object.
	 */
	private record ScreenFactory(GeneratorKind kind) implements MenuScreens.ScreenConstructor<GeneratorMenu, GeneratorScreen> {
		@Override
		public GeneratorScreen create(GeneratorMenu menu, Inventory inventory, Component title) {
			return new GeneratorScreen(menu, inventory, title);
		}
	}
}
