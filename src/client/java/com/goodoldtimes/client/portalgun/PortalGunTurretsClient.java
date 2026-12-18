package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.portalgun.PortalGunTurrets;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** Client registration of the turrets and their bullet. Called from {@link PortalGunClient#register()}. */
public final class PortalGunTurretsClient {
	private PortalGunTurretsClient() {
	}

	public static void register() {
		TurretModel.registerLayer();
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, PortalGunTurrets.TEST_TURRET, TurretRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, PortalGunTurrets.TURRET_BULLET, TurretBulletRenderer::new);
	}
}
