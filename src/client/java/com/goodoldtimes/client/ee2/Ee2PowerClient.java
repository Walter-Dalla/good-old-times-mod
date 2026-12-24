package com.goodoldtimes.client.ee2;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2KeyItem;
import com.goodoldtimes.ee2.Ee2Power;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * The four keys of Equivalent Exchange 2, with the pack's defaults. As in the original each acts
 * once per press, however long it is held, and none is looked at while a screen is open.
 */
public final class Ee2PowerClient {
	/** A key of the original and whether it was down at the last look. */
	private static final class PressedKey {
		private final KeyMapping mapping;
		private final int number;
		private boolean wasDown;

		private PressedKey(String name, int defaultKey, int number, KeyMapping.Category category) {
			this.mapping = new KeyMapping("key." + GoodOldTimes.MOD_ID + ".ee2." + name, InputConstants.Type.KEYBOARD, defaultKey, category);
			this.number = number;
		}

		/** Whether the key went down since the last look. */
		private boolean pressed() {
			boolean down = physicallyDown(mapping);
			boolean pressed = down && !wasDown;
			wasDown = down;
			return pressed;
		}
	}

	private Ee2PowerClient() {
	}

	static void register() {
		// The object the IndustrialCraft 2 keys registered: the controls screen repeats the title for an equal copy.
		KeyMapping.Category category = KeyMapping.get("key." + GoodOldTimes.MOD_ID + ".alt").getCategory();
		// The order the original looks at them, so that two pressed in one tick act in it.
		List<PressedKey> keys = List.of(
				new PressedKey("charge", InputConstants.KEY_V, Ee2Power.KEY_CHARGE, category),
				new PressedKey("release", InputConstants.KEY_R, Ee2Power.KEY_RELEASE, category),
				new PressedKey("toggle", InputConstants.KEY_G, Ee2Power.KEY_TOGGLE, category),
				new PressedKey("extra", InputConstants.KEY_C, Ee2Power.KEY_EXTRA, category));
		keys.forEach(key -> KeyMappingHelper.registerKeyMapping(key.mapping, KeyMappingContext.IN_GAME));
		ClientTickEvents.END_CLIENT_TICK.register(minecraft -> tick(minecraft, keys));
	}

	/** Sends the keys pressed since the last tick when the item in the main hand answers them. */
	private static void tick(Minecraft minecraft, List<PressedKey> keys) {
		if (minecraft.player == null || minecraft.gui.screen() != null) {
			return;
		}
		boolean answers = minecraft.player.getMainHandItem().getItem() instanceof Ee2KeyItem;
		for (PressedKey key : keys) {
			// Looked at whatever is in the hand: a key already down does not fire when the item comes.
			if (key.pressed() && answers && ClientPlayNetworking.canSend(Ee2Power.KeyPayload.TYPE)) {
				ClientPlayNetworking.send(new Ee2Power.KeyPayload(key.number));
			}
		}
	}

	/**
	 * Whether the bound key is held, read from the keyboard: R and G are also the Portal Gun's, and
	 * this does not depend on how the game shares a key between two mappings. A mapping bound to a
	 * mouse button keeps the game's state.
	 */
	private static boolean physicallyDown(KeyMapping mapping) {
		InputConstants.Key bound = KeyMappingHelper.getBoundKeyOf(mapping);
		if (bound.getType() == InputConstants.Type.KEYBOARD) {
			return !bound.equals(InputConstants.UNKNOWN) && InputConstants.isKeyDown(bound.getValue());
		}
		return mapping.isDown();
	}
}
