package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.portalgun.PortalGunEnergy;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** Client registration of the heat beam. Called from {@link PortalGunClient#register()}. */
public final class PortalGunBeamClient {
	private PortalGunBeamClient() {
	}

	public static void register() {
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), PortalGunEnergy.HEAT_BEAM_DEVICE, HeatBeamRenderer::new);
	}
}
