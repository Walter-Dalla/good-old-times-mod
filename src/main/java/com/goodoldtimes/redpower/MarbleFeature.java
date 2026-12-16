package com.goodoldtimes.redpower;

import com.goodoldtimes.core.FeatureStepArea;
import com.goodoldtimes.redpower.world.MarbleVein;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * RedPower 2's marble in the world generation, {@code good-old-times:marble}: one try at a vein at
 * the placed position, {@link MarbleVein} over the level with a budget drawn from the step's random.
 */
public record MarbleFeature() implements Feature {
	public static final MapCodec<MarbleFeature> CODEC = MapCodec.unit(MarbleFeature::new);

	/** The budget of a vein is a draw of this many values, from 0. */
	public static final int BUDGET_DRAW = 4096;

	@Override
	public MapCodec<MarbleFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		int budget = random.nextInt(BUDGET_DRAW);
		return MarbleVein.place(new LevelWorld(level, this, origin), origin.getX(), origin.getY(), origin.getZ(), budget);
	}

	/**
	 * The rule's world over a level; the vein replaces the game's common stones, deepslate excluded.
	 * Out of the step's reach a block reads as bedrock: neither air nor stone.
	 */
	public static final class LevelWorld implements MarbleVein.World {
		private final FeatureStepArea area;

		public LevelWorld(WorldGenLevel level, Feature feature, BlockPos origin) {
			this.area = new FeatureStepArea(level, feature, origin, Blocks.BEDROCK.defaultBlockState(), true);
		}

		@Override
		public boolean isAir(int x, int y, int z) {
			return area.state(x, y, z).isAir();
		}

		@Override
		public boolean isStone(int x, int y, int z) {
			return area.state(x, y, z).is(BlockTags.STONE_ORE_REPLACEABLES);
		}

		@Override
		public void setMarble(int x, int y, int z) {
			area.set(x, y, z, RedPowerStone.MARBLE.defaultBlockState());
		}
	}
}
