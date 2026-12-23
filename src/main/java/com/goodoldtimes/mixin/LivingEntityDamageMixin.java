package com.goodoldtimes.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import com.goodoldtimes.ic2.Ic2ArmorDamage;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * The armour step of a living entity that wears an IndustrialCraft 2 piece: the step where the game
 * reduces the incoming damage by the wearer's armour is replaced by {@link Ic2ArmorDamage#absorb}.
 * With none worn the game's own step runs untouched.
 */
@Mixin(LivingEntity.class)
abstract class LivingEntityDamageMixin {
	@WrapMethod(method = "getDamageAfterArmorAbsorb")
	private float goodOldTimes$ic2ArmorStep(DamageSource source, float amount, Operation<Float> original) {
		LivingEntity wearer = (LivingEntity) (Object) this;
		return Ic2ArmorDamage.replacesGameStep(wearer) ? Ic2ArmorDamage.absorb(wearer, source, amount) : original.call(source, amount);
	}
}
