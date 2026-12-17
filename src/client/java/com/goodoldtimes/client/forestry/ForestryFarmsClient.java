package com.goodoldtimes.client.forestry;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.forestry.ForestryPlanters;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** Client registration of the Forestry farms: the planters. */
final class ForestryFarmsClient {
	private ForestryFarmsClient() {
	}

	static void register() {
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), ForestryPlanters.BLOCK_ENTITY,
				context -> new PlanterRenderer());
	}
}
