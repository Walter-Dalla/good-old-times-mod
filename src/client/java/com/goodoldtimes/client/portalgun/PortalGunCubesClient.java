package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.portalgun.PortalGunCubes;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** Client registration of the test cubes and the radio. Called from {@link PortalGunClient#register()}. */
public final class PortalGunCubesClient {
	private PortalGunCubesClient() {
	}

	public static void register() {
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, PortalGunCubes.TEST_CUBE, CubeRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, PortalGunCubes.TEST_RADIO, RadioRenderer::new);
	}
}
