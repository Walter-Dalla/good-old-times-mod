package com.goodoldtimes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import com.goodoldtimes.redpower.MachineBlock;
import com.goodoldtimes.redpower.MachineKind;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fire over an igniter that is on and faces up neither burns out nor is put out by rain, as over netherrack. The game
 * asks a tag of blocks, which knows neither whether the igniter is on nor where it faces.
 */
@Mixin(FireBlock.class)
abstract class IgniterFireMixin {
	@ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/core/HolderSet;)Z"))
	private boolean goodOldTimes$burnsOverAnIgniter(boolean burnsForEver, @Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) BlockPos pos) {
		if (burnsForEver) {
			return true;
		}
		BlockState below = level.getBlockState(pos.below());
		return below.is(MachineKind.IGNITER.block()) && below.getValue(MachineBlock.ACTIVE) && below.getValue(MachineBlock.FACING) == Direction.DOWN;
	}
}
