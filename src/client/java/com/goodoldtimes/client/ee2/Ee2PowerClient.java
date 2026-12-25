package com.goodoldtimes.client.ee2;

import java.util.List;

import org.jspecify.annotations.Nullable;
import org.lwjgl.sdl.SDLMouse;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.ic2.Ic2ItemsClient;
import com.goodoldtimes.ee2.Ee2Power;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * The keys of Equivalent Exchange 2: four of its own, with the pack's defaults, and the game's attack, jump and sneak.
 * As in the original the first five act once per press, however long they are held, and none is looked at while a
 * screen is open. The server decides what answers them.
 */
public final class Ee2PowerClient {
	/** A key of the original and whether it was down at the last look. */
	private static final class PressedKey {
		private final KeyMapping mapping;
		private final int number;
		private boolean wasDown;

		private PressedKey(KeyMapping mapping, int number) {
			this.mapping = mapping;
			this.number = number;
		}

		private static PressedKey registered(String name, int defaultKey, int number) {
			KeyMapping mapping = new KeyMapping("key." + GoodOldTimes.MOD_ID + ".ee2." + name, InputConstants.Type.KEYBOARD, defaultKey, Ic2ItemsClient.CATEGORY);
			KeyMappingHelper.registerKeyMapping(mapping, KeyMappingContext.IN_GAME);
			return new PressedKey(mapping, number);
		}

		/** Whether the key went down since the last look. */
		private boolean pressed() {
			boolean down = physicallyDown(mapping);
			boolean pressed = down && !wasDown;
			wasDown = down;
			return pressed;
		}
	}

	/** The flags of the held keys last sent; -1 = none in this world yet. */
	private static int sentHeld = -1;
	/** The game's attack; made at the first tick, when the options exist. */
	private static @Nullable PressedKey attack;

	private Ee2PowerClient() {
	}

	static void register() {
		// The order the original looks at them, so that two pressed in one tick act in it.
		List<PressedKey> keys = List.of(
				PressedKey.registered("charge", InputConstants.KEY_V, Ee2Power.KEY_CHARGE),
				PressedKey.registered("release", InputConstants.KEY_R, Ee2Power.KEY_RELEASE),
				PressedKey.registered("toggle", InputConstants.KEY_G, Ee2Power.KEY_TOGGLE),
				PressedKey.registered("extra", InputConstants.KEY_C, Ee2Power.KEY_EXTRA));
		ClientTickEvents.END_CLIENT_TICK.register(minecraft -> tick(minecraft, keys));
	}

	/** Sends the keys pressed since the last tick, whatever is in the hand, and the held ones when they changed. */
	private static void tick(Minecraft minecraft, List<PressedKey> keys) {
		sendHeld(minecraft);
		if (minecraft.player == null || minecraft.gui.screen() != null) {
			return;
		}
		keys.forEach(Ee2PowerClient::sendPress);
		if (attack == null) {
			attack = new PressedKey(minecraft.options.keyAttack, Ee2Power.KEY_LEFT_CLICK);
		}
		sendPress(attack);
	}

	private static void sendPress(PressedKey key) {
		if (key.pressed() && ClientPlayNetworking.canSend(Ee2Power.KeyPayload.TYPE)) {
			ClientPlayNetworking.send(new Ee2Power.KeyPayload(key.number));
		}
	}

	/** Jump and sneak, both up while a screen is open. */
	private static void sendHeld(Minecraft minecraft) {
		if (minecraft.player == null) {
			sentHeld = -1;
			Ee2Power.setLocalHeld((byte) 0);
			return;
		}
		int flags = 0;
		if (minecraft.gui.screen() == null) {
			flags |= minecraft.options.keyJump.isDown() ? Ee2Power.heldBit(Ee2Power.KEY_JUMP) : 0;
			flags |= minecraft.options.keyShift.isDown() ? Ee2Power.heldBit(Ee2Power.KEY_SNEAK) : 0;
		}
		Ee2Power.setLocalHeld((byte) flags);
		if (flags != sentHeld && ClientPlayNetworking.canSend(Ee2Power.HeldPayload.TYPE)) {
			ClientPlayNetworking.send(new Ee2Power.HeldPayload((byte) flags));
			sentHeld = flags;
		}
	}

	/**
	 * Whether the bound key or mouse button is held, read from the device: R and G are also the Portal Gun's, and this
	 * does not depend on how the game shares a key between two mappings, nor on its option that makes the attack stay
	 * on from one click to the next.
	 */
	private static boolean physicallyDown(KeyMapping mapping) {
		InputConstants.Key bound = KeyMappingHelper.getBoundKeyOf(mapping);
		if (bound.equals(InputConstants.UNKNOWN)) {
			return false;
		}
		return switch (bound.getType()) {
			case KEYBOARD -> InputConstants.isKeyDown(bound.getValue());
			// SDL numbers the buttons from 1 and gives the state of each in the bit one lower.
			case MOUSE -> (SDLMouse.nSDL_GetMouseState(0L, 0L) & 1 << bound.getValue() - 1) != 0;
		};
	}
}
