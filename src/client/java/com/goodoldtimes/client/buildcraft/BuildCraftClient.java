package com.goodoldtimes.client.buildcraft;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.BuildCraftFluids;

import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.core.WritableRegistry;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.world.level.material.Fluid;

/** Client registration of BuildCraft: the models of the oil and the fuel, the engines' renderer. */
public final class BuildCraftClient {
	private BuildCraftClient() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	@SuppressWarnings("unchecked")
	public static void register() {
		fluid(BuildCraftFluids.OIL, "oil");
		// The fuel is never in the world, but the combustion engine's gauge draws its sprite.
		fluid(BuildCraftFluids.FUEL, "fuel");
		// The vanilla helper takes a WritableRegistry; the client registry is declared as Registry.
		BlockEntityRenderers.register(
				(WritableRegistry<BlockEntityRendererProvider<?, ?>>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
				BuildCraftEnergy.BLOCK_ENTITY, EngineRenderer::new);
	}

	/** {@code block/<name>_still} and {@code block/<name>_flow}, no overlay and no tint. */
	private static void fluid(Fluid fluid, String name) {
		FluidRenderingRegistry.register(fluid, new FluidModel.Unbaked(
				new Material(GoodOldTimes.id("block/" + name + "_still")),
				new Material(GoodOldTimes.id("block/" + name + "_flow")),
				null, null));
	}
}
