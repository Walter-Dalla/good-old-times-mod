package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.portalgun.PortalGunEnergy;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.NoopRenderer;

/** Client registration of the energy pellet. Called from {@link PortalGunClient#register()}. */
public final class PortalGunPelletClient {
	private PortalGunPelletClient() {
	}

	public static void register() {
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, PortalGunEnergy.ENERGY_PELLET, NoopRenderer::new);
	}
}
