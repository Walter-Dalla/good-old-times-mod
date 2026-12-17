package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.portalgun.PortalGunGear;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.NoopRenderer;

/** Client registration of the gun pedestal. Called from {@link PortalGunClient#register()}. */
public final class PortalGunGearClient {
	private PortalGunGearClient() {
	}

	/** Nothing is drawn yet, but a type with no renderer would stop the client. */
	public static void register() {
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, PortalGunGear.PEDESTAL, NoopRenderer::new);
	}
}
