package com.goodoldtimes.redpower;

import com.goodoldtimes.redpower.world.MarbleVein;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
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

	/** The rule's world over a level; the vein replaces the game's common stones, deepslate excluded. */
	public static final class LevelWorld implements MarbleVein.World {
		private final StepArea area;

		public LevelWorld(WorldGenLevel level, Feature feature, BlockPos origin) {
			this.area = new StepArea(level, feature, origin);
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

	/**
	 * The part of a level a feature step may write, the chunk of {@code origin} and its eight
	 * neighbours; shared with {@link VolcanoFeature}. A block outside it, or outside the build
	 * height, reads as bedrock (neither air nor anything the rules replace) and is never written.
	 */
	static final class StepArea {
		/**
		 * Chunks around the generating one that the feature step may write, read from
		 * {@code ChunkPyramid}'s {@code blockStateWriteRadius(1)} for the features status.
		 */
		static final int WRITE_RADIUS_CHUNKS = 1;

		private final WorldGenLevel level;
		private final Feature feature;
		private final int chunkX;
		private final int chunkZ;
		private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		StepArea(WorldGenLevel level, Feature feature, BlockPos origin) {
			this.level = level;
			this.feature = feature;
			this.chunkX = SectionPos.blockToSectionCoord(origin.getX());
			this.chunkZ = SectionPos.blockToSectionCoord(origin.getZ());
		}

		boolean inReach(int x, int z) {
			return Math.abs(SectionPos.blockToSectionCoord(x) - chunkX) <= WRITE_RADIUS_CHUNKS
					&& Math.abs(SectionPos.blockToSectionCoord(z) - chunkZ) <= WRITE_RADIUS_CHUNKS;
		}

		BlockState state(int x, int y, int z) {
			return inReach(x, z) && level.isInsideBuildHeight(y) ? level.getBlockState(cursor.set(x, y, z)) : Blocks.BEDROCK.defaultBlockState();
		}

		void set(int x, int y, int z, BlockState state) {
			BlockPos pos = new BlockPos(x, y, z);
			if (inReach(x, z) && level.isInsideBuildHeight(y) && level.ensureCanWrite(pos)) {
				feature.setBlock(level, pos, state);
			}
		}
	}
}
