package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.portalgun.PortalGun;

import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.WritableRegistry;

/** Client registration of Portal Gun. */
public final class PortalGunClient {
	private PortalGunClient() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	@SuppressWarnings("unchecked")
	public static void register() {
		// Before PortalGunHeld: its attack listener stops the event for a gun held.
		PortalGunInput.register();
		PortalGunHeld.register();
		PortalGunZoom.register();
		PortalGunHud.register();
		// The vanilla helper takes a WritableRegistry; the client registries are declared as Registry.
		BlockEntityRenderers.register(
				(WritableRegistry<BlockEntityRendererProvider<?, ?>>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
				PortalGun.PORTAL_BLOCK_ENTITY, PortalRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, PortalGun.PORTAL_PROJECTILE, PortalProjectileRenderer::new);
		ParticleProviderRegistry.getInstance().register(PortalGun.PORTAL_SPARK, PortalSparkParticle.Provider::new);
	}
}
