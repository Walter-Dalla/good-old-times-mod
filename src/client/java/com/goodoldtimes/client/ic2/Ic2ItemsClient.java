package com.goodoldtimes.client.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.Ic2Keys;
import com.goodoldtimes.ic2.Ic2Laser;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;

/** Client registration of the IndustrialCraft 2 electric items, tools, armour and laser; called from {@link Ic2Client#register()}. */
public final class Ic2ItemsClient {
	/** The mod's category in the controls screen, {@code key.category.good-old-times.main}. */
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(GoodOldTimes.id("main"));
	/** The three keys of the original, with its defaults: left Alt, left Ctrl and M. */
	private static final KeyMapping ALT = key("alt", InputConstants.KEY_LALT);
	private static final KeyMapping BOOST = key("boost", InputConstants.KEY_LCONTROL);
	private static final KeyMapping MODE_SWITCH = key("mode_switch", InputConstants.KEY_M);

	/** The flags last sent; -1 = none yet in this world. */
	private static int sent = -1;

	private Ic2ItemsClient() {
	}

	private static KeyMapping key(String name, int defaultKey) {
		return new KeyMapping("key." + GoodOldTimes.MOD_ID + "." + name, InputConstants.Type.KEYBOARD, defaultKey, CATEGORY);
	}

	public static void register() {
		KeyMappingHelper.registerKeyMapping(ALT, KeyMappingContext.IN_GAME);
		KeyMappingHelper.registerKeyMapping(BOOST, KeyMappingContext.IN_GAME);
		KeyMappingHelper.registerKeyMapping(MODE_SWITCH, KeyMappingContext.IN_GAME);
		ClientTickEvents.END_CLIENT_TICK.register(Ic2ItemsClient::sendKeys);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Ic2Laser.BEAM, MiningLaserRenderer::new);
	}

	/** Each tick: the local flags for {@link Ic2Keys#isDown} on the client, and a payload to the server when they changed. */
	private static void sendKeys(Minecraft minecraft) {
		if (minecraft.player == null) {
			sent = -1;
			Ic2Keys.setLocal((byte) 0);
			return;
		}
		int flags = 0;
		flags |= physicallyDown(ALT) ? Ic2Keys.Key.ALT.bit() : 0;
		flags |= physicallyDown(BOOST) ? Ic2Keys.Key.BOOST.bit() : 0;
		flags |= physicallyDown(MODE_SWITCH) ? Ic2Keys.Key.MODE_SWITCH.bit() : 0;
		flags |= minecraft.options.keyJump.isDown() ? Ic2Keys.Key.JUMP.bit() : 0;
		flags |= minecraft.options.keyUp.isDown() ? Ic2Keys.Key.FORWARD.bit() : 0;
		Ic2Keys.setLocal((byte) flags);
		if (flags != sent && ClientPlayNetworking.canSend(Ic2Keys.KeysPayload.TYPE)) {
			ClientPlayNetworking.send(new Ic2Keys.KeysPayload((byte) flags));
			sent = flags;
		}
	}

	/**
	 * Whether the key the mapping is bound to is held, read from the keyboard: left Ctrl is also
	 * the game's sprint key, and this does not depend on how the game shares one key between two
	 * mappings. A mapping bound to a mouse button keeps the game's state.
	 */
	private static boolean physicallyDown(KeyMapping mapping) {
		InputConstants.Key bound = KeyMappingHelper.getBoundKeyOf(mapping);
		if (bound.getType() == InputConstants.Type.KEYBOARD) {
			return !bound.equals(InputConstants.UNKNOWN) && InputConstants.isKeyDown(bound.getValue());
		}
		return mapping.isDown();
	}
}
