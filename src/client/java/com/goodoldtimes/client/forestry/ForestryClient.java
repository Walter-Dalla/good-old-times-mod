package com.goodoldtimes.client.forestry;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.ForestryEnergy;
import com.goodoldtimes.forestry.ForestryFluids;

import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.WritableRegistry;
import net.minecraft.world.level.material.Fluid;

/**
 * Client registration of Forestry: the models of the biomass and the biofuel and the engines'
 * renderer.
 */
public final class ForestryClient {
	private ForestryClient() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	public static void register() {
		// Neither liquid is ever in the world, but the biogas engine's gauge draws its sprite.
		fluid(ForestryFluids.BIOMASS, "biomass");
		fluid(ForestryFluids.BIOFUEL, "biofuel");
		WritableRegistry<BlockEntityRendererProvider<?, ?>> renderers = renderers();
		// Two method references, two providers: a registry refuses the same value twice.
		BlockEntityRenderers.register(renderers, ForestryEnergy.ENGINE_BLOCK_ENTITY, ForestryEngineRenderer::new);
		BlockEntityRenderers.register(renderers, ForestryEnergy.ELECTRICAL_ENGINE_BLOCK_ENTITY, ForestryEngineRenderer::new);
	}

	/** The vanilla helper takes a WritableRegistry; the client registry is declared as Registry. */
	@SuppressWarnings("unchecked")
	private static WritableRegistry<BlockEntityRendererProvider<?, ?>> renderers() {
		return (WritableRegistry<BlockEntityRendererProvider<?, ?>>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER;
	}

	/** {@code block/<name>_still} and {@code block/<name>_flow}, no overlay and no tint. */
	private static void fluid(Fluid fluid, String name) {
		FluidRenderingRegistry.register(fluid, new FluidModel.Unbaked(
				new Material(GoodOldTimes.id("block/" + name + "_still")),
				new Material(GoodOldTimes.id("block/" + name + "_flow")),
				null, null));
	}
}
