package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.portalgun.PortalGunGear;

import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** Client registration of the gun pedestal. Called from {@link PortalGunClient#register()}. */
public final class PortalGunGearClient {
	private PortalGunGearClient() {
	}

	public static void register() {
		ModelLayerRegistry.registerModelLayer(GunPedestalModel.LAYER, GunPedestalModel::createLayer);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, PortalGunGear.PEDESTAL, GunPedestalRenderer::new);
	}
}
