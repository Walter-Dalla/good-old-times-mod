package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.portalgun.PortalGunCubes;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.NoopRenderer;

/** Client registration of the test cubes and the radio. Called from {@link PortalGunClient#register()}. */
public final class PortalGunCubesClient {
	private PortalGunCubesClient() {
	}

	/** Nothing is drawn yet, but a type with no renderer would stop the client. */
	public static void register() {
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, PortalGunCubes.TEST_CUBE, NoopRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, PortalGunCubes.TEST_RADIO, NoopRenderer::new);
	}
}
