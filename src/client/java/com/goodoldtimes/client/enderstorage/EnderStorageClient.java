package com.goodoldtimes.client.enderstorage;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.enderstorage.EnderOpenPayload;
import com.goodoldtimes.enderstorage.EnderStorage;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;

/**
 * Client registration of EnderStorage: the ender chest's renderer, the chest item's special model,
 * the pouch's two item-model properties and the open frequencies the server reports.
 */
public final class EnderStorageClient {
	private EnderStorageClient() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	@SuppressWarnings("unchecked")
	public static void register() {
		// The vanilla helper takes a WritableRegistry; the client registry is declared as Registry.
		BlockEntityRenderers.register(
				(WritableRegistry<BlockEntityRendererProvider<?, ?>>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
				EnderStorage.ENDER_CHEST_BLOCK_ENTITY, EnderChestRenderer::new);
		Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, GoodOldTimes.id("ender_chest"),
				EnderChestItemRenderer.Unbaked.MAP_CODEC);
		Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, GoodOldTimes.id("ender_colour"),
				EnderPouchModelProperties.Colour.MAP_CODEC);
		Registry.register(BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, GoodOldTimes.id("ender_open"),
				EnderPouchModelProperties.Open.MAP_CODEC);
		ClientPlayNetworking.registerGlobalReceiver(EnderOpenPayload.TYPE, EnderOpenFrequencies::receive);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> EnderOpenFrequencies.clear());
	}
}
