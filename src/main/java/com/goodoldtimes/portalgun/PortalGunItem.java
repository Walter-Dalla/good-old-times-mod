package com.goodoldtimes.portalgun;

import com.goodoldtimes.portalgun.rule.GunRule;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The portal gun ({@code docs/modpack/portal-gun.md} § Arma). What kind of gun it is lives in the
 * three components of {@link PortalGun}: its channel, whether it is single and the colour it fired
 * last.
 */
public class PortalGunItem extends Item {
	public PortalGunItem(Item.Properties properties) {
		super(properties);
	}

	/** The stack's channel; {@link PortalChannel#DEF} when it has none. */
	public static PortalChannel channel(ItemStack stack) {
		return stack.getOrDefault(PortalGun.CHANNEL, PortalChannel.DEF);
	}

	/** Whether the stack fires one colour only; {@link GunRule.Single#NONE} when it has no value. */
	public static GunRule.Single single(ItemStack stack) {
		return stack.getOrDefault(PortalGun.SINGLE, GunRule.Single.NONE);
	}

	/** The colour the stack fired last; blue when it has none. */
	public static PortalColour last(ItemStack stack) {
		return stack.getOrDefault(PortalGun.LAST, PortalColour.BLUE);
	}

	/** A change of the gun's components never replays the equip animation, as in the original. */
	@Override
	public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack, ItemStack newStack) {
		return false;
	}
}
