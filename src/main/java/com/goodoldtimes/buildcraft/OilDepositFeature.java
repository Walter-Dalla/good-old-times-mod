package com.goodoldtimes.buildcraft;

import com.goodoldtimes.buildcraft.world.OilDeposit;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * BuildCraft Energy's oil in the world generation, {@code good-old-times:oil_deposit}: placed once
 * per chunk at the chunk's corner (a placed feature with no modifier), it runs {@link OilDeposit}
 * over the level with the step's random. The chunk counts as desert when the biome at the surface
 * of the corner is {@code minecraft:desert}, the only biome of 1.2.5's desert pools.
 */
public record OilDepositFeature() implements Feature {
	public static final MapCodec<OilDepositFeature> CODEC = MapCodec.unit(OilDepositFeature::new);

	/**
	 * Chunks around the generating one that the feature step may write, read from
	 * {@code ChunkPyramid}'s {@code blockStateWriteRadius(1)} for the features status.
	 */
	public static final int WRITE_RADIUS_CHUNKS = 1;

	@Override
	public MapCodec<OilDepositFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		LevelWorld world = new LevelWorld(level, this, origin);
		int x = origin.getX();
		int z = origin.getZ();
		boolean desert = level.getBiome(x, world.top(x, z), z).is(Biomes.DESERT);
		OilDeposit.populate(world, dice(random), x, z, desert);
		return true;
	}

	/** The step's random as the rule's dice. */
	public static OilDeposit.Dice dice(RandomSource random) {
		return new OilDeposit.Dice() {
			@Override
			public float nextFloat() {
				return random.nextFloat();
			}

			@Override
			public double nextDouble() {
				return random.nextDouble();
			}

			@Override
			public int nextInt(int bound) {
				return random.nextInt(bound);
			}
		};
	}

	/**
	 * The rule's world over a level, around the chunk of {@code origin}. Reads and writes outside the
	 * chunks the step may write (the chunk and its eight neighbours) are skipped: such a block reads
	 * as air and is never written, so the region never sees a far write. Oil is written as a source.
	 */
	public static final class LevelWorld implements OilDeposit.World {
		private final WorldGenLevel level;
		private final Feature feature;
		private final int chunkX;
		private final int chunkZ;
		private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		public LevelWorld(WorldGenLevel level, Feature feature, BlockPos origin) {
			this.level = level;
			this.feature = feature;
			this.chunkX = SectionPos.blockToSectionCoord(origin.getX());
			this.chunkZ = SectionPos.blockToSectionCoord(origin.getZ());
		}

		private boolean inReach(int x, int z) {
			return Math.abs(SectionPos.blockToSectionCoord(x) - chunkX) <= WRITE_RADIUS_CHUNKS
					&& Math.abs(SectionPos.blockToSectionCoord(z) - chunkZ) <= WRITE_RADIUS_CHUNKS;
		}

		private BlockState state(int x, int y, int z) {
			return inReach(x, z) ? level.getBlockState(cursor.set(x, y, z)) : Blocks.AIR.defaultBlockState();
		}

		@Override
		public boolean isAir(int x, int y, int z) {
			return state(x, y, z).isAir();
		}

		@Override
		public boolean isOil(int x, int y, int z) {
			return state(x, y, z).is(BuildCraftFluids.OIL_BLOCK);
		}

		@Override
		public boolean isWater(int x, int y, int z) {
			return state(x, y, z).is(Blocks.WATER);
		}

		/** Plain sand only, as 1.2.5's single sand block. */
		@Override
		public boolean isSand(int x, int y, int z) {
			return state(x, y, z).is(Blocks.SAND);
		}

		@Override
		public boolean isCanopy(int x, int y, int z) {
			BlockState state = state(x, y, z);
			return state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || state.is(Blocks.GRASS_BLOCK);
		}

		/** The highest block that is not air (the world-surface heightmap, minus one). */
		@Override
		public int top(int x, int z) {
			return level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
		}

		@Override
		public void setOil(int x, int y, int z) {
			set(x, y, z, BuildCraftFluids.OIL_BLOCK.defaultBlockState());
		}

		@Override
		public void setAir(int x, int y, int z) {
			set(x, y, z, Blocks.AIR.defaultBlockState());
		}

		private void set(int x, int y, int z, BlockState state) {
			BlockPos pos = new BlockPos(x, y, z);
			if (inReach(x, z) && !level.isOutsideBuildHeight(pos) && level.ensureCanWrite(pos)) {
				feature.setBlock(level, pos, state);
			}
		}
	}
}
