package com.goodoldtimes.ee2.element;

import com.goodoldtimes.ee2.power.PowerPayer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** What the amulets and their shots do alike to liquids, and what a block of lava costs. */
final class Liquids {
	private Liquids() {
	}

	/** One block of lava, or a gust: 64 EMC of a Klein star, a redstone or two charcoal, the first that is there. */
	static boolean payRedstone(ServerPlayer player) {
		return PowerPayer.payStar(player, 64) || PowerPayer.payItem(player, Items.REDSTONE, 1) || PowerPayer.payItem(player, Items.CHARCOAL, 2);
	}

	/**
	 * Takes the water at {@code pos} away, flowing or not, with a smoke; whether it went. A block that holds water stays
	 * without it, or with it when it gives none to a bucket, and a plant of the water falls.
	 */
	static boolean dry(ServerLevel level, BlockPos pos, ServerPlayer player) {
		BlockState state = level.getBlockState(pos);
		if (!state.getFluidState().is(FluidTags.WATER)) {
			return false;
		}
		if (state.getBlock() instanceof LiquidBlock || state.is(Blocks.BUBBLE_COLUMN)) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		} else if (state.getBlock() instanceof BucketPickup holder) {
			if (holder.pickupBlock(player, level, pos, state).isEmpty()) {
				return false;
			}
		} else if (state.hasProperty(BlockStateProperties.WATERLOGGED)) {
			return false;
		} else {
			Block.dropResources(state, level, pos);
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
		smoke(level, pos);
		return true;
	}

	/** One smoke that rises from the corner of {@code pos}. */
	static void smoke(ServerLevel level, BlockPos pos) {
		// A count of 0 sends the offsets as the particle's speed.
		level.sendParticles(ParticleTypes.SMOKE, pos.getX(), pos.getY(), pos.getZ(), 0, 0.0, 0.1, 0.0, 1.0);
	}
}
