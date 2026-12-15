package com.goodoldtimes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.goodoldtimes.redpower.MossTweaks;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Three plain blocks of the game, which never tick, get the random ticks RedPower 2 gave them
 * ({@link MossTweaks}). On the state and not on the block: the state keeps the block's answer in a
 * field, and the chunk section that counts its ticking blocks asks the state.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class RandomTickTweaksMixin {
	@Shadow
	public abstract Block getBlock();

	@Shadow
	protected abstract BlockState asState();

	@Inject(method = "isRandomlyTicking", at = @At("HEAD"), cancellable = true)
	private void goodOldTimes$ticksForMoss(CallbackInfoReturnable<Boolean> result) {
		if (MossTweaks.ticks(getBlock())) {
			result.setReturnValue(true);
		}
	}

	@Inject(method = "randomTick", at = @At("HEAD"))
	private void goodOldTimes$mossTick(ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo info) {
		MossTweaks.randomTick(asState(), level, pos, random);
	}
}
