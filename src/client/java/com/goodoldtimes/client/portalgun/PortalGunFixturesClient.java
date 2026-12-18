package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.portalgun.FixturePayloads;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Client registration of the dissolving field, the launch plate and the checkpoint. Called from {@link PortalGunClient#register()}. */
public final class PortalGunFixturesClient {
	private PortalGunFixturesClient() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(FixturePayloads.PlateOpen.TYPE,
				(payload, context) -> context.client().gui.setScreen(DeviceScreen.plate(payload)));
		ClientPlayNetworking.registerGlobalReceiver(FixturePayloads.CheckpointOpen.TYPE,
				(payload, context) -> context.client().gui.setScreen(DeviceScreen.checkpoint(payload)));
	}
}
