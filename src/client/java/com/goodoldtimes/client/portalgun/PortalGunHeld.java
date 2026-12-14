package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.portalgun.PortalGunItem;
import com.goodoldtimes.portalgun.PortalGunSounds;
import com.goodoldtimes.portalgun.rule.GunRule;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;

/**
 * How the local player's held Portal Gun behaves ({@code docs/modpack/portal-gun.md}, section Arma): it
 * mines nothing and does not swing, except on a click that hits an entity, and selecting it plays
 * the equip sound.
 */
public final class PortalGunHeld {
	/** Whether the selected item was a gun at the last tick read with no screen open. */
	private static boolean wasGun;

	private PortalGunHeld() {
	}

	static void register() {
		ClientPreAttackCallback.EVENT.register(PortalGunHeld::cancelsAttack);
		ClientTickEvents.END_CLIENT_TICK.register(PortalGunHeld::tick);
	}

	/** Whether the local player holds a gun in the main hand. */
	public static boolean holdsGun(Minecraft minecraft) {
		return minecraft.player != null && isGun(minecraft.player.getMainHandItem());
	}

	static boolean isGun(ItemStack stack) {
		return stack.getItem() instanceof PortalGunItem;
	}

	/**
	 * The attack key with a gun held: the attack, the block breaking and the swing are cancelled
	 * unless the crosshair is on an entity. The event stops at the first listener that answers
	 * true, so a later listener of it does not hear this click.
	 */
	private static boolean cancelsAttack(Minecraft minecraft, LocalPlayer player, int clickCount) {
		return isGun(player.getMainHandItem()) && !(minecraft.hitResult instanceof EntityHitResult);
	}

	private static void tick(Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		if (player == null || minecraft.level == null) {
			wasGun = false;
			return;
		}
		if (minecraft.gui.screen() != null) {
			return;
		}
		boolean gun = isGun(player.getMainHandItem());
		if (gun && !wasGun && GunRule.EQUIP_SOUND) {
			minecraft.level.playLocalSound(player.getX(), player.getY(), player.getZ(), PortalGunSounds.EQUIP,
					SoundSource.PLAYERS, PortalGunSounds.VOLUME_EQUIP, 1.0F, false);
		}
		wasGun = gun;
	}
}
