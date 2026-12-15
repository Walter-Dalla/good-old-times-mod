package com.goodoldtimes.redpower;

import com.goodoldtimes.redpower.world.MossRule;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * RedPower 2's random ticks of the game's own blocks: {@link MossRule} over the level. Called for
 * every block state by {@code RandomTickTweaksMixin}.
 */
public final class MossTweaks {
	private MossTweaks() {
	}

	/** Whether RedPower gives the block random ticks. Asked for every state query: identity only. */
	public static boolean ticks(Block block) {
		return block == Blocks.MOSSY_COBBLESTONE || block == Blocks.MOSSY_STONE_BRICKS || block == Blocks.STONE_BRICKS;
	}

	/** One random tick of any block; only those of {@link #ticks} do something. */
	public static void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		Block block = state.getBlock();
		if (block == Blocks.MOSSY_COBBLESTONE || block == Blocks.MOSSY_STONE_BRICKS) {
			MossRule.spread(new LevelWorld(level), random::nextInt, pos.getX(), pos.getY(), pos.getZ());
		} else if (block == Blocks.STONE_BRICKS
				&& MossRule.cracks(new LevelWorld(level), random::nextInt, pos.getX(), pos.getY(), pos.getZ())) {
			level.setBlockAndUpdate(pos, Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
		}
	}

	private record LevelWorld(ServerLevel level) implements MossRule.World {
		@Override
		public MossRule.Kind kind(int x, int y, int z) {
			Block block = level.getBlockState(new BlockPos(x, y, z)).getBlock();
			if (block == Blocks.COBBLESTONE) {
				return MossRule.Kind.COBBLE;
			}
			return block == Blocks.STONE_BRICKS ? MossRule.Kind.STONE_BRICK : MossRule.Kind.OTHER;
		}

		@Override
		public boolean isAir(int x, int y, int z) {
			return level.isEmptyBlock(new BlockPos(x, y, z));
		}

		@Override
		public boolean seesSky(int x, int y, int z) {
			return level.canSeeSky(new BlockPos(x, y, z));
		}

		@Override
		public boolean isWater(int x, int y, int z) {
			return level.getFluidState(new BlockPos(x, y, z)).is(FluidTags.WATER);
		}

		@Override
		public boolean isLava(int x, int y, int z) {
			return level.getFluidState(new BlockPos(x, y, z)).is(FluidTags.LAVA);
		}

		@Override
		public void setMossy(int x, int y, int z, MossRule.Kind kind) {
			Block mossy = kind == MossRule.Kind.COBBLE ? Blocks.MOSSY_COBBLESTONE : Blocks.MOSSY_STONE_BRICKS;
			level.setBlockAndUpdate(new BlockPos(x, y, z), mossy.defaultBlockState());
		}
	}
}
