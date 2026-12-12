package com.goodoldtimes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import com.goodoldtimes.ic2.Ic2ArmorDamage;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * The armour step of the IndustrialCraft 2 pieces, before the game's: the step where a living
 * entity's incoming damage is reduced by its armour first hands the hit to
 * {@link Ic2ArmorDamage#absorb}, and the game's own reduction no longer counts the armour points
 * those pieces show.
 */
@Mixin(LivingEntity.class)
abstract class LivingEntityDamageMixin {
	@WrapMethod(method = "getDamageAfterArmorAbsorb")
	private float goodOldTimes$absorbFirst(DamageSource source, float amount, Operation<Float> original) {
		return original.call(source, Ic2ArmorDamage.absorb((LivingEntity) (Object) this, source, amount));
	}

	@ModifyExpressionValue(method = "getDamageAfterArmorAbsorb",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getArmorValue()I"))
	private int goodOldTimes$gameArmor(int armor) {
		return Ic2ArmorDamage.gameArmor((LivingEntity) (Object) this, armor);
	}
}
