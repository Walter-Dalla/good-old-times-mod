package com.goodoldtimes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import com.goodoldtimes.ic2.NanoSaberItem;

import net.minecraft.world.entity.player.Player;

/**
 * A lit nano saber hits through Weakness as in 1.2.5, where the effect was taken from its whole damage:
 * the attack starts from {@link NanoSaberItem#weakenedHit} and not from the attack damage attribute.
 * Any other hit starts from the attribute as before.
 */
@Mixin(Player.class)
abstract class SaberWeaknessMixin {
	@ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Player;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
	private double goodOldTimes$litSaberThroughWeakness(double attackDamage) {
		return NanoSaberItem.weakenedHit((Player) (Object) this).orElse(attackDamage);
	}
}
