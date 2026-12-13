package com.goodoldtimes.client.buildcraft;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.BuildCraftFactory;
import com.goodoldtimes.buildcraft.BuildCraftFactoryMachines;
import com.goodoldtimes.buildcraft.BuildCraftFluids;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.EngineKind;
import com.goodoldtimes.buildcraft.EngineMenu;

import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.WritableRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;

/**
 * Client registration of BuildCraft: the models of the oil and the fuel, the engines' renderer and
 * screens, the renderers of what travels inside the pipes, the diamond pipe's filter screen and the
 * renderers and the screens of the factory machines.
 */
public final class BuildCraftClient {
	private BuildCraftClient() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	public static void register() {
		fluid(BuildCraftFluids.OIL, "oil");
		// The fuel is never in the world, but the combustion engine's gauge draws its sprite.
		fluid(BuildCraftFluids.FUEL, "fuel");
		WritableRegistry<BlockEntityRendererProvider<?, ?>> renderers = renderers();
		BlockEntityRenderers.register(renderers, BuildCraftEnergy.BLOCK_ENTITY, EngineRenderer::new);
		BlockEntityRenderers.register(renderers, BuildCraftTransport.ITEM_PIPE, ItemPipeRenderer::new);
		BlockEntityRenderers.register(renderers, BuildCraftTransport.FLUID_PIPE, FluidPipeRenderer::new);
		BlockEntityRenderers.register(renderers, BuildCraftTransport.POWER_PIPE, PowerPipeRenderer::new);
		BlockEntityRenderers.register(renderers, BuildCraftFactoryMachines.TANK_BLOCK_ENTITY, TankRenderer::new);
		BlockEntityRenderers.register(renderers, BuildCraftFactoryMachines.PUMP_BLOCK_ENTITY, FactoryPumpRenderer::new);
		BlockEntityRenderers.register(renderers, BuildCraftFactory.QUARRY_BLOCK_ENTITY, QuarryRenderer::new);
		BlockEntityRenderers.register(renderers, BuildCraftFactoryMachines.REFINERY_BLOCK_ENTITY, RefineryRenderer::new);
		WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> screens = screens();
		for (EngineKind kind : EngineKind.values()) {
			if (kind.hasMenu()) {
				MenuScreens.register(screens, BuildCraftEnergy.menuType(kind), new ScreenFactory(kind));
			}
		}
		MenuScreens.register(screens, BuildCraftTransport.diamondPipeMenu(), DiamondPipeScreen::new);
		MenuScreens.register(screens, BuildCraftFactoryMachines.autoWorkbenchMenu(), AutoWorkbenchScreen::new);
		MenuScreens.register(screens, BuildCraftFactoryMachines.refineryMenu(), RefineryScreen::new);
		BuildCraftBuildersClient.register();
		BuildCraftBlueprintsClient.register();
		BuildCraftSiliconClient.register();
		BuildCraftGatesClient.register();
	}

	/** The vanilla helper takes a WritableRegistry; the client registry is declared as Registry. */
	@SuppressWarnings("unchecked")
	static WritableRegistry<BlockEntityRendererProvider<?, ?>> renderers() {
		return (WritableRegistry<BlockEntityRendererProvider<?, ?>>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER;
	}

	/** Same cast for the screen registry. */
	@SuppressWarnings("unchecked")
	static WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> screens() {
		return (WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN;
	}

	/**
	 * One screen constructor per menu type. A registry refuses the same value twice, and
	 * {@code EngineScreen::new} is one shared instance, so each kind gets its own object.
	 */
	private record ScreenFactory(EngineKind kind) implements MenuScreens.ScreenConstructor<EngineMenu, EngineScreen> {
		@Override
		public EngineScreen create(EngineMenu menu, Inventory inventory, Component title) {
			return new EngineScreen(menu, inventory, title);
		}
	}

	/** {@code block/<name>_still} and {@code block/<name>_flow}, no overlay and no tint. */
	private static void fluid(Fluid fluid, String name) {
		FluidRenderingRegistry.register(fluid, new FluidModel.Unbaked(
				new Material(GoodOldTimes.id("block/" + name + "_still")),
				new Material(GoodOldTimes.id("block/" + name + "_flow")),
				null, null));
	}
}
