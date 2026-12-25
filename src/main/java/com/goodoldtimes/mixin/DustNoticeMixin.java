package com.goodoldtimes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.goodoldtimes.redpower.WireWorld;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;

/**
 * Tells {@link WireWorld} of dust that loses level, is taken away, or is told of a change and stays lit. It changes
 * nothing of the dust. The first two methods are what a chunk calls once the block is another, whichever way the game
 * works the level out.
 */
@Mixin(RedstoneWireBlock.class)
abstract class DustNoticeMixin {
	@Inject(method = "onPlace", at = @At("HEAD"))
	private void goodOldTimes$noteFall(BlockState state, Level level, BlockPos pos, BlockState before, boolean moved, CallbackInfo info) {
		if (before.is(state.getBlock()) && before.getValue(RedstoneWireBlock.POWER) > state.getValue(RedstoneWireBlock.POWER)) {
			WireWorld.noteDust(level, pos);
		}
	}

	@Inject(method = "affectNeighborsAfterRemoval", at = @At("HEAD"))
	private void goodOldTimes$noteRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved, CallbackInfo info) {
		if (state.getValue(RedstoneWireBlock.POWER) > 0) {
			WireWorld.noteDust(level, pos);
		}
	}

	@Inject(method = "neighborChanged", at = @At("RETURN"))
	private void goodOldTimes$noteTold(BlockState state, Level level, BlockPos pos, Block source, Orientation orientation, boolean moved, CallbackInfo info) {
		if (state.getValue(RedstoneWireBlock.POWER) > 0) {
			WireWorld.noteDust(level, pos);
		}
	}
}
