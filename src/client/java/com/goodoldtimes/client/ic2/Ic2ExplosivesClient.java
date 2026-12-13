package com.goodoldtimes.client.ic2;

import com.goodoldtimes.ic2.Ic2Explosives;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** Client registration of the IndustrialCraft 2 explosives area; called from {@link Ic2Client#register()}. */
public final class Ic2ExplosivesClient {
	private Ic2ExplosivesClient() {
	}

	public static void register() {
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Ic2Explosives.PRIMED, PrimedExplosiveRenderer::new);
	}
}
