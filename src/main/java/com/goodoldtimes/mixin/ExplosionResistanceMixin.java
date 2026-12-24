package com.goodoldtimes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import com.goodoldtimes.ic2.CableBlock;
import com.goodoldtimes.wirelessredstone.BoltServer.SpecialResistance;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The game's explosions (TNT, creeper, bed) read a block's blast resistance per block, with no
 * state. 1.2.5 with Forge let the game's explosion ask the block, and so do these: a cable answers per
 * state ({@link CableBlock#explosionResistance}: 90 under hard foam), a {@link SpecialResistance} by the
 * place the explosion comes from; every other block keeps its value.
 */
@Mixin(ExplosionDamageCalculator.class)
abstract class ExplosionResistanceMixin {
	@ModifyExpressionValue(method = "getBlockExplosionResistance",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getExplosionResistance()F"))
	private float goodOldTimes$specialResistance(float resistance, @Local(argsOnly = true) Explosion explosion,
			@Local(argsOnly = true) BlockGetter level, @Local(argsOnly = true) BlockPos pos, @Local(argsOnly = true) BlockState state) {
		if (state.getBlock() instanceof SpecialResistance special) {
			return special.blastResistance(level, pos, explosion.center());
		}
		return state.getBlock() instanceof CableBlock cable ? cable.explosionResistance(state) : resistance;
	}
}
