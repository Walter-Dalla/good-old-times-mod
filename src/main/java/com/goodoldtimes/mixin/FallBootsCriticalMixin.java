package com.goodoldtimes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import com.goodoldtimes.portalgun.PortalGunGear;

import net.minecraft.world.entity.player.Player;

/**
 * A player who falls with the fall boots on never lands a critical hit, as in 1.2.5, where the boots
 * cleared the fall distance. Needed for the mace: with it in hand the distance is kept.
 */
@Mixin(Player.class)
abstract class FallBootsCriticalMixin {
	@ModifyReturnValue(method = "canCriticalAttack", at = @At("RETURN"))
	private boolean goodOldTimes$noCriticalInFallBoots(boolean critical) {
		return critical && !PortalGunGear.wearsFallBoots((Player) (Object) this);
	}
}
