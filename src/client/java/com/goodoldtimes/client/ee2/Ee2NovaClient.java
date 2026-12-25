package com.goodoldtimes.client.ee2;

import com.goodoldtimes.ee2.Ee2Nova;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** Client side of the novas of Equivalent Exchange 2. */
public final class Ee2NovaClient {
	private Ee2NovaClient() {
	}

	static void register() {
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Ee2Nova.NOVA_PRIMED, NovaPrimedRenderer::new);
	}
}
