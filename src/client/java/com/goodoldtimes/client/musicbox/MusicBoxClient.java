package com.goodoldtimes.client.musicbox;

import com.goodoldtimes.musicbox.MusicBoxPayloads;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Client registration of MusicBox: the receiver of the box stream. */
public final class MusicBoxClient {
	private MusicBoxClient() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(MusicBoxPayloads.Play.TYPE, MusicBoxPlayer::receive);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> MusicBoxPlayer.release());
	}
}
