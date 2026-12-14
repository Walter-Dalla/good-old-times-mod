package com.goodoldtimes.client.portalgun;

/** Client registration of Portal Gun. */
public final class PortalGunClient {
	private PortalGunClient() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	public static void register() {
		// Before PortalGunHeld: its attack listener stops the event for a gun held.
		PortalGunInput.register();
		PortalGunHeld.register();
		PortalGunZoom.register();
		PortalGunHud.register();
	}
}
