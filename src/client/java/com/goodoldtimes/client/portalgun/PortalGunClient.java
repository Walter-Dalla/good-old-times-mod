package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.portalgun.PortalGun;
import com.goodoldtimes.portalgun.PortalGunGrab;
import com.goodoldtimes.portalgun.PortalSpawnerPayloads;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** Client registration of Portal Gun. */
public final class PortalGunClient {
	private PortalGunClient() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	public static void register() {
		// Before PortalGunHeld: its attack listener stops the event for a gun held.
		PortalGunInput.register();
		PortalGunHeld.register();
		PortalGunZoom.register();
		PortalGunHud.register();
		BlockEntityRenderers.register(
				ClientRegistries.blockEntityRenderers(),
				PortalGun.PORTAL_BLOCK_ENTITY, PortalRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, PortalGun.PORTAL_PROJECTILE, PortalProjectileRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, PortalGunGrab.GRABBED_BLOCK, GrabbedBlockRenderer::new);
		ParticleProviderRegistry.getInstance().register(PortalGun.PORTAL_SPARK, PortalSparkParticle.Provider::new);
		ClientPlayNetworking.registerGlobalReceiver(PortalSpawnerPayloads.Open.TYPE,
				(payload, context) -> context.client().gui.setScreen(DeviceScreen.spawner(payload)));
		PortalGunGearClient.register();
		PortalGunFixturesClient.register();
		PortalGunCubesClient.register();
		PortalGunPelletClient.register();
		PortalGunBeamClient.register();
		PortalGunTurretsClient.register();
		PortalView.register();
	}
}
