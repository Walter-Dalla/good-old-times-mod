package com.goodoldtimes.client.wirelessredstone;

import java.util.function.Consumer;

import com.goodoldtimes.wirelessredstone.SnifferPayloads;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;

/** Client side of the sniffers: opens {@link SnifferScreen} and hands it what the server sends. */
public final class WirelessSniffersClient {
	private WirelessSniffersClient() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(SnifferPayloads.Open.TYPE,
				(payload, context) -> context.client().gui.setScreen(new SnifferScreen(payload.isPrivate())));
		ClientPlayNetworking.registerGlobalReceiver(SnifferPayloads.State.TYPE,
				(payload, context) -> show(context.client(), screen -> screen.receive(payload)));
		ClientPlayNetworking.registerGlobalReceiver(SnifferPayloads.Change.TYPE,
				(payload, context) -> show(context.client(), screen -> screen.receive(payload)));
		ClientPlayNetworking.registerGlobalReceiver(SnifferPayloads.Jammed.TYPE,
				(payload, context) -> show(context.client(), SnifferScreen::jam));
	}

	/** What arrives after the screen closed is dropped. */
	private static void show(Minecraft client, Consumer<SnifferScreen> received) {
		if (client.gui.screen() instanceof SnifferScreen screen) {
			received.accept(screen);
		}
	}
}
