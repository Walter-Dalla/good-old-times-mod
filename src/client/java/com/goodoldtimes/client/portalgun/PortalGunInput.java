package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.PortalGunActions;
import com.goodoldtimes.portalgun.PortalGunItem;
import com.goodoldtimes.portalgun.rule.GunRule;
import com.goodoldtimes.portalgun.rule.PortalColour;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * The local player's Portal Gun keys ({@code docs/modpack/portal-gun.md}, section Controles): a new
 * click of the attack key fires blue, a new press of the use key fires orange and the own reset key
 * closes the gun's pair. Each only with a gun in the main hand and no screen open, and only what
 * the gun allows; the server checks again. A shot kicks the held gun up, a reset half as much.
 */
public final class PortalGunInput {
	/**
	 * The reset key, default R, in the mod's controls category ({@code key.category.good-old-times.main},
	 * registered by the IndustrialCraft 2 keys; a category is a record, so an equal one is the same).
	 */
	private static final KeyMapping RESET_KEY = new KeyMapping("key." + GoodOldTimes.MOD_ID + ".portal_reset",
			InputConstants.Type.KEYBOARD, InputConstants.KEY_R, new KeyMapping.Category(GoodOldTimes.id("main")));
	/** Added to the arm's pitch on a shot, as the original's kick; the held item swings up and settles. */
	private static final float FIRE_KICK = 100.0F;
	/** Added to the arm's pitch on a reset. */
	private static final float RESET_KICK = 50.0F;

	/** Whether the use key was down at the last tick; a shot needs it up before. */
	private static boolean useWasDown;

	private PortalGunInput() {
	}

	/**
	 * Registers the keys. The attack listener must come before {@link PortalGunHeld#register()}: that
	 * one cancels the click with a gun held, and the event stops at the first listener that does.
	 */
	static void register() {
		KeyMappingHelper.registerKeyMapping(RESET_KEY, KeyMappingContext.IN_GAME);
		ClientPreAttackCallback.EVENT.register(PortalGunInput::attack);
		ClientTickEvents.END_CLIENT_TICK.register(PortalGunInput::tick);
	}

	/**
	 * The attack key, before the game handles it: a new click fires blue, whether or not the
	 * crosshair is on an entity (the original fired and still hit it). Never cancels the attack.
	 */
	private static boolean attack(Minecraft minecraft, LocalPlayer player, int clickCount) {
		if (clickCount > 0 && minecraft.gui.screen() == null) {
			fire(player, PortalColour.BLUE);
		}
		return false;
	}

	private static void tick(Minecraft minecraft) {
		boolean useDown = minecraft.options.keyUse.isDown();
		boolean usePressed = useDown && !useWasDown;
		useWasDown = useDown;
		LocalPlayer player = minecraft.player;
		if (player == null || minecraft.gui.screen() != null || !PortalGunHeld.isGun(player.getMainHandItem())) {
			drainResetKey();
			return;
		}
		if (usePressed) {
			fire(player, PortalColour.ORANGE);
		}
		boolean resetPressed = false;
		while (RESET_KEY.consumeClick()) {
			resetPressed = true;
		}
		if (resetPressed) {
			reset(player);
		}
	}

	/** Sends a shot of {@code colour} when the gun in the main hand may fire it, and kicks the arm. */
	private static void fire(LocalPlayer player, PortalColour colour) {
		ItemStack stack = player.getMainHandItem();
		if (!PortalGunHeld.isGun(stack) || !PortalGunActions.canAct(player)
				|| !GunRule.canFire(PortalGunItem.single(stack), colour)
				|| !ClientPlayNetworking.canSend(PortalGunActions.FirePayload.TYPE)) {
			return;
		}
		ClientPlayNetworking.send(new PortalGunActions.FirePayload(colour));
		player.xBob += FIRE_KICK;
	}

	/** Sends a reset when the gun in the main hand may reset, and kicks the arm. */
	private static void reset(LocalPlayer player) {
		ItemStack stack = player.getMainHandItem();
		if (!PortalGunActions.canAct(player) || !GunRule.canReset(PortalGunItem.single(stack))
				|| !ClientPlayNetworking.canSend(PortalGunActions.ResetPayload.TYPE)) {
			return;
		}
		ClientPlayNetworking.send(new PortalGunActions.ResetPayload());
		player.xBob += RESET_KICK;
	}

	/** A reset pressed with no gun in hand or a screen open does nothing, now or later. */
	private static void drainResetKey() {
		while (RESET_KEY.consumeClick()) {
			// discarded
		}
	}
}
