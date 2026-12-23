package com.goodoldtimes.ic2;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The rubber sapling: the game's sapling with the rhythm of 1.95b when it grows by itself
 * ({@code docs/modpack/industrialcraft-2-recursos.md} § Muda). Bone meal and the machines that grow
 * saplings go through the game's {@link #advanceTree}, stage by stage.
 */
public class RubberSaplingBlock extends SaplingBlock {
	/** One random tick in this many, with enough light, grows the tree. */
	public static final int GROW_CHANCE = 30;

	public RubberSaplingBlock(TreeGrower grower, Properties properties) {
		super(grower, properties);
	}

	/** With light 9 or more above it, the night counted, one draw in {@link #GROW_CHANCE} grows the whole tree at once. */
	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (level.getRawBrightness(pos.above(), level.getSkyDarken()) >= BRIGHTNESS_FOR_SAPLING_GROWTH && random.nextInt(GROW_CHANCE) == 0) {
			treeGrower.growTree(level, level.getChunkSource().getGenerator(), pos, state, random);
		}
	}
}
