package com.goodoldtimes.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * The part of a level a feature step may write: the chunk of the origin and its eight neighbours. A
 * block outside it reads as the {@code outside} state and is never written, so the region never sees
 * a far write. No block is written outside the build height either; {@code checksHeight} says
 * whether a read there gives {@code outside} too, or what the level answers.
 */
public final class FeatureStepArea {
	/**
	 * Chunks around the generating one that the feature step may write, read from
	 * {@code ChunkPyramid}'s {@code blockStateWriteRadius(1)} for the features status.
	 */
	private static final int WRITE_RADIUS_CHUNKS = 1;

	private final WorldGenLevel level;
	private final Feature feature;
	private final int chunkX;
	private final int chunkZ;
	private final BlockState outside;
	private final boolean checksHeight;
	private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

	public FeatureStepArea(WorldGenLevel level, Feature feature, BlockPos origin, BlockState outside, boolean checksHeight) {
		this.level = level;
		this.feature = feature;
		this.chunkX = SectionPos.blockToSectionCoord(origin.getX());
		this.chunkZ = SectionPos.blockToSectionCoord(origin.getZ());
		this.outside = outside;
		this.checksHeight = checksHeight;
	}

	public boolean inReach(int x, int z) {
		return Math.abs(SectionPos.blockToSectionCoord(x) - chunkX) <= WRITE_RADIUS_CHUNKS
				&& Math.abs(SectionPos.blockToSectionCoord(z) - chunkZ) <= WRITE_RADIUS_CHUNKS;
	}

	public BlockState state(int x, int y, int z) {
		return inReach(x, z) && (!checksHeight || level.isInsideBuildHeight(y)) ? level.getBlockState(cursor.set(x, y, z)) : outside;
	}

	public void set(int x, int y, int z, BlockState state) {
		BlockPos pos = new BlockPos(x, y, z);
		if (inReach(x, z) && level.isInsideBuildHeight(y) && level.ensureCanWrite(pos)) {
			feature.setBlock(level, pos, state);
		}
	}
}
