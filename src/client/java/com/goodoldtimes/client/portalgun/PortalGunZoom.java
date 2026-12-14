package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.portalgun.PortalGunItem;
import com.goodoldtimes.portalgun.rule.ZoomRule;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * The local player's Portal Gun zoom ({@code docs/modpack/portal-gun.md} § Zoom): the one
 * {@link ZoomRule} state of the client, moved each tick and read each frame by the camera.
 */
public final class PortalGunZoom {
	private static final ZoomRule RULE = new ZoomRule();
	/** The level of the last tick; another one starts the zoom over. */
	private static ClientLevel level;
	/** Whether the selected item was a gun at the last tick read with no screen open. */
	private static boolean hadGun;

	private PortalGunZoom() {
	}

	static void register() {
		ClientTickEvents.START_CLIENT_TICK.register(PortalGunZoom::readKey);
		ClientTickEvents.END_CLIENT_TICK.register(PortalGunZoom::tick);
	}

	/**
	 * Before the game handles its keys: with a gun held and no screen open, every click of the
	 * pick-block key toggles the zoom and the game does not see it, so nothing is picked.
	 */
	private static void readKey(Minecraft minecraft) {
		if (minecraft.player == null || minecraft.level == null || minecraft.gui.screen() != null
				|| !isGun(minecraft.player.getMainHandItem())) {
			return;
		}
		while (minecraft.options.keyPickItem.consumeClick()) {
			RULE.toggle();
		}
	}

	private static void tick(Minecraft minecraft) {
		if (minecraft.level != level) {
			level = minecraft.level;
			RULE.reset();
		}
		LocalPlayer player = minecraft.player;
		if (player == null || minecraft.level == null) {
			hadGun = false;
			return;
		}
		if (!minecraft.isPaused()) {
			RULE.tick();
		}
		if (minecraft.gui.screen() == null) {
			ItemStack held = player.getMainHandItem();
			boolean gun = isGun(held);
			if (!gun) {
				// An empty hand counts as having left a gun, as in the original.
				RULE.leftHand(hadGun || held.isEmpty());
			}
			hadGun = gun;
		}
	}

	private static boolean isGun(ItemStack stack) {
		return stack.getItem() instanceof PortalGunItem;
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
