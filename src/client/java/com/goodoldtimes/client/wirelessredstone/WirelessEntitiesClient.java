package com.goodoldtimes.client.wirelessredstone;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.wirelessredstone.WirelessEntities;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.Registry;

/** Client registration of the thrown devices of Wireless Redstone. */
public final class WirelessEntitiesClient {
	private WirelessEntitiesClient() {
	}

	static void register() {
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, WirelessEntities.TRACKER, TrackerRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, WirelessEntities.REP_ENTITY, RepRenderer::new);
		Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, GoodOldTimes.id("wireless_tracker"), TrackerRenderer.Item.Unbaked.MAP_CODEC);
		Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, GoodOldTimes.id("moving"), TrackerRenderer.Moving.Unbaked.MAP_CODEC);
	}
}
