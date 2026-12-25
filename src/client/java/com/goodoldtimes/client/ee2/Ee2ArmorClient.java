package com.goodoldtimes.client.ee2;

import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.armor.RedPlusKeys;
import com.goodoldtimes.ee2.armor.RedPlusPassives;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;

/** Client side of the armour of Equivalent Exchange 2: the powers that move the local player. */
public final class Ee2ArmorClient {
	/** The flags of the last {@link RedPlusPassives.MovesPayload}. */
	private static int moves;

	private Ee2ArmorClient() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(RedPlusPassives.MovesPayload.TYPE, (payload, context) -> moves = payload.flags());
		ClientPlayConnectionEvents.DISCONNECT.register((listener, minecraft) -> moves = 0);
		ClientTickEvents.END_CLIENT_TICK.register(Ee2ArmorClient::movePlayer);
	}

	private static void movePlayer(Minecraft minecraft) {
		if (minecraft.player != null && !minecraft.isPaused()) {
			RedPlusPassives.move(minecraft.player, moves, Ee2Power.isHeld(minecraft.player, Ee2Power.KEY_JUMP));
			RedPlusKeys.dive(minecraft.player, moves, Ee2Power.isHeld(minecraft.player, Ee2Power.KEY_SNEAK));
		}
	}
}
