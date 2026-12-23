package com.goodoldtimes.client.forestry;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.forestry.ForestryEnergy;
import com.goodoldtimes.forestry.ForestryFluids;
import com.goodoldtimes.forestry.ForestryGenerator;

import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.WritableRegistry;
import net.minecraft.world.level.material.Fluid;

/**
 * Client registration of Forestry: the models of the liquids, the engines' and
 * the bio generator's renderers and the screens of the peat-fired engine, the biogas engine and
 * the bio generator.
 */
public final class ForestryClient {
	private ForestryClient() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	public static void register() {
		// No liquid is ever in the world, but the tank gauges of the machines draw its sprite.
		fluid(ForestryFluids.BIOMASS, "biomass");
		fluid(ForestryFluids.BIOFUEL, "biofuel");
		fluid(ForestryFluids.SEED_OIL, "seed_oil");
		fluid(ForestryFluids.APPLE_JUICE, "apple_juice");
		fluid(ForestryFluids.HONEY, "honey");
		fluid(ForestryFluids.MEAD, "mead");
		fluid(ForestryFluids.MILK, "milk");
		WritableRegistry<BlockEntityRendererProvider<?, ?>> renderers = ClientRegistries.blockEntityRenderers();
		// Two method references, two providers: a registry refuses the same value twice.
		BlockEntityRenderers.register(renderers, ForestryEnergy.ENGINE_BLOCK_ENTITY, ForestryEngineRenderer::new);
		BlockEntityRenderers.register(renderers, ForestryEnergy.ELECTRICAL_ENGINE_BLOCK_ENTITY, ForestryEngineRenderer::new);
		BlockEntityRenderers.register(renderers, ForestryGenerator.BLOCK_ENTITY, BioGeneratorRenderer::new);
		WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> screens = ClientRegistries.menuScreens();
		MenuScreens.register(screens, ForestryEnergy.PEAT_ENGINE_MENU, PeatEngineScreen::new);
		MenuScreens.register(screens, ForestryEnergy.BIOGAS_ENGINE_MENU, BiogasEngineScreen::new);
		MenuScreens.register(screens, ForestryGenerator.MENU, BioGeneratorScreen::new);
		ForestryBottlingClient.register();
		ForestryBrewingClient.register();
		ForestryWorkshopClient.register();
		ForestryFarmsClient.register();
		ForestryBeesClient.register();
		ForestryApiaristClient.register();
		ForestryStorageClient.register();
	}

	/** {@code block/<name>_still} and {@code block/<name>_flow}, no overlay and no tint. */
	static void fluid(Fluid fluid, String name) {
		FluidRenderingRegistry.register(fluid, new FluidModel.Unbaked(
				new Material(GoodOldTimes.id("block/" + name + "_still")),
				new Material(GoodOldTimes.id("block/" + name + "_flow")),
				null, null));
	}
}
