package com.goodoldtimes.client.musicbox;

import com.goodoldtimes.musicbox.MusicBoxPayloads;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Client registration of MusicBox: the receivers of the box stream and of the song screen. */
public final class MusicBoxClient {
	private MusicBoxClient() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(MusicBoxPayloads.Play.TYPE, MusicBoxPlayer::receive);
		ClientPlayNetworking.registerGlobalReceiver(MusicBoxPayloads.OpenScreen.TYPE, MusicBoxScreen::receive);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> MusicBoxPlayer.release());
	}
}
