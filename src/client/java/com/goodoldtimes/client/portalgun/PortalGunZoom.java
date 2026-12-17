package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.rule.ZoomRule;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * The local player's Portal Gun zoom ({@code docs/modpack/portal-gun.md}, section Zoom): the one
 * {@link ZoomRule} state of the client, moved each tick and read each frame by the camera.
 */
public final class PortalGunZoom {
	/**
	 * The zoom key, default Z, in the mod's controls category ({@code key.category.good-old-times.main},
	 * registered by the IndustrialCraft 2 keys; a category is a record, so an equal one is the same).
	 */
	private static final KeyMapping KEY = new KeyMapping("key." + GoodOldTimes.MOD_ID + ".portal_zoom",
			InputConstants.Type.KEYBOARD, InputConstants.KEY_Z, new KeyMapping.Category(GoodOldTimes.id("main")));
	private static final ZoomRule RULE = new ZoomRule();
	/** The level of the last tick; another one starts the zoom over. */
	private static ClientLevel level;
	/** Whether the selected item was a gun at the last tick read with no screen open. */
	private static boolean hadGun;

	private PortalGunZoom() {
	}

	static void register() {
		KeyMappingHelper.registerKeyMapping(KEY, KeyMappingContext.IN_GAME);
		ClientTickEvents.END_CLIENT_TICK.register(PortalGunZoom::tick);
	}

	private static void tick(Minecraft minecraft) {
		if (minecraft.level != level) {
			level = minecraft.level;
			RULE.reset();
		}
		LocalPlayer player = minecraft.player;
		if (player == null || minecraft.level == null) {
			hadGun = false;
			drainKey();
			return;
		}
		if (!minecraft.isPaused()) {
			RULE.tick();
		}
		if (minecraft.gui.screen() != null) {
			drainKey();
			return;
		}
		ItemStack held = player.getMainHandItem();
		boolean gun = PortalGunHeld.isGun(held);
		if (gun) {
			while (KEY.consumeClick()) {
				if (PortalGunInput.isHolding()) {
					// With something held by the grab key, the zoom key only lets go of it.
					PortalGunInput.drop();
				} else {
					RULE.toggle();
				}
			}
		} else {
			drainKey();
			// An empty hand counts as having left a gun, as in the original.
			RULE.leftHand(hadGun || held.isEmpty());
		}
		hadGun = gun;
	}

	/** Whether the zoom is on. */
	static boolean zooming() {
		return RULE.zooming();
	}

	/** A click made with no gun in hand or a screen open does nothing, now or later. */
	private static void drainKey() {
		while (KEY.consumeClick()) {
			// discarded
		}
	}

	/**
	 * The camera's field of view for a frame: {@code fov} itself while the magnification is 1.0,
	 * narrowed by the magnification otherwise.
	 */
	public static float fov(float fov, float partialTick) {
		double zoom = RULE.value(partialTick);
		return zoom == ZoomRule.MIN ? fov : ZoomRule.fov(fov, zoom);
	}
}
