package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.portalgun.PortalGunTurrets;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.NoopRenderer;

/** Client registration of the turrets and their bullet. Called from {@link PortalGunClient#register()}. */
public final class PortalGunTurretsClient {
	private PortalGunTurretsClient() {
	}

	/** Nothing is drawn yet, but a type with no renderer would stop the client. */
	public static void register() {
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, PortalGunTurrets.TEST_TURRET, NoopRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, PortalGunTurrets.TURRET_BULLET, TurretBulletRenderer::new);
	}
}
