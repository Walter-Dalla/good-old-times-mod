package com.goodoldtimes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.goodoldtimes.redpower.WireWorld;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Tells {@link WireWorld} of dust that loses level or is taken away. It changes nothing of the dust: both methods are
 * what a chunk calls once the block is another, whichever way the game works the level out.
 */
@Mixin(RedstoneWireBlock.class)
abstract class DustFallMixin {
	@Inject(method = "onPlace", at = @At("HEAD"))
	private void goodOldTimes$noteFall(BlockState state, Level level, BlockPos pos, BlockState before, boolean moved, CallbackInfo info) {
		if (before.is(state.getBlock()) && before.getValue(RedstoneWireBlock.POWER) > state.getValue(RedstoneWireBlock.POWER)) {
			WireWorld.dustFell(level, pos);
		}
	}

	@Inject(method = "affectNeighborsAfterRemoval", at = @At("HEAD"))
	private void goodOldTimes$noteRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved, CallbackInfo info) {
		if (state.getValue(RedstoneWireBlock.POWER) > 0) {
			WireWorld.dustFell(level, pos);
		}
	}
}
