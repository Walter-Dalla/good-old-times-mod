package com.goodoldtimes.client.enderstorage;

import com.goodoldtimes.enderstorage.EnderStorage;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.core.WritableRegistry;

/** Client registration of EnderStorage: the ender chest's renderer. */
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
	}
}
