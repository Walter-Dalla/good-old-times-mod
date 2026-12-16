package com.goodoldtimes.redpower;

import com.goodoldtimes.core.FeatureStepArea;
import com.goodoldtimes.redpower.world.Volcano;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.Fluids;

/**
 * RedPower 2's volcano in the world generation, {@code good-old-times:volcano}: one try at the
 * placed position, {@link Volcano} over the level with the budget and the rolls drawn from the
 * step's random. The cone is cut at the chunk and its eight neighbours.
 */
public record VolcanoFeature() implements Feature {
	public static final MapCodec<VolcanoFeature> CODEC = MapCodec.unit(VolcanoFeature::new);

	/** The budget of a cone is a draw of this many values, from 0. */
	public static final int BUDGET_DRAW = 65536;

	/** The crater stops this far below the build limit: 1.2.5's limit of 128, crater up to 125. */
	private static final int TOP_MARGIN = 3;

	@Override
	public MapCodec<VolcanoFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		int budget = random.nextInt(BUDGET_DRAW);
		return Volcano.place(new LevelWorld(level, this, origin), random::nextInt, origin.getX(), origin.getY(), origin.getZ(), budget);
	}

	/** The rule's world over a level; nothing outside the chunk of the origin and its neighbours is replaceable. */
	public static final class LevelWorld implements Volcano.World {
		private final WorldGenLevel level;
		private final FeatureStepArea area;

		public LevelWorld(WorldGenLevel level, Feature feature, BlockPos origin) {
			this.level = level;
			this.area = new FeatureStepArea(level, feature, origin, Blocks.BEDROCK.defaultBlockState(), true);
		}

		@Override
		public boolean isStillLava(int x, int y, int z) {
			BlockState state = area.state(x, y, z);
			return state.is(Blocks.LAVA) && state.getFluidState().isSource();
		}

		@Override
		public int surface(int x, int z) {
			return level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
		}

		@Override
		public boolean isReplaceable(int x, int y, int z) {
			BlockState state = area.state(x, y, z);
			return state.isAir() || state.is(Blocks.WATER) || state.is(Blocks.SNOW) || state.is(Blocks.ICE)
					|| isTreePart(state) || state.getBlock() instanceof VegetationBlock;
		}

		@Override
		public boolean isTreePart(int x, int y, int z) {
			return isTreePart(area.state(x, y, z));
		}

		private static boolean isTreePart(BlockState state) {
			return state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || state.is(Blocks.VINE);
		}

		@Override
		public boolean isSnowLayer(int x, int y, int z) {
			return area.state(x, y, z).is(Blocks.SNOW);
		}

		@Override
		public boolean inReach(int x, int z) {
			return area.inReach(x, z);
		}

		@Override
		public int bottom() {
			return level.getMinY();
		}

		@Override
		public int top() {
			return level.getMinY() + level.getHeight() - TOP_MARGIN;
		}

		@Override
		public void setLava(int x, int y, int z) {
			area.set(x, y, z, Blocks.LAVA.defaultBlockState());
		}

		@Override
		public void setBasalt(int x, int y, int z) {
			area.set(x, y, z, RedPowerStone.BASALT.defaultBlockState());
		}

		@Override
		public void clear(int x, int y, int z) {
			area.set(x, y, z, Blocks.AIR.defaultBlockState());
		}

		/** Schedules the lava's flow: it runs down once the chunk ticks. */
		@Override
		public void tickLava(int x, int y, int z) {
			level.scheduleTick(new BlockPos(x, y, z), Fluids.LAVA, 0);
		}
	}
}
