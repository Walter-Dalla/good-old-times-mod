package com.goodoldtimes.redpower;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/**
 * A level as far as its chunks are there: with it a block of the game can be asked anything, and whatever that block looks
 * at, no chunk is loaded. Beyond, all is air, and {@link #missed} says that the answer hung on it.
 */
public final class LoadedLevel implements BlockGetter {
	private final Level level;
	private boolean missed;

	LoadedLevel(Level level) {
		this.level = level;
	}

	/**
	 * Null while the chunk is not there. It never waits: {@link Level#hasChunkAt} is true as soon as the chunk has a ticket,
	 * and the next read of it would wait for the load.
	 */
	static @Nullable LevelChunk chunkNow(Level level, BlockPos pos) {
		int x = SectionPos.blockToSectionCoord(pos.getX());
		int z = SectionPos.blockToSectionCoord(pos.getZ());
		return level instanceof ServerLevel ? WireWorld.of(level).chunkNow(x, z) : level.getChunkSource().getChunkNow(x, z);
	}

	/** Whether the chunk of a position can be read now. */
	public static boolean isThere(Level level, BlockPos pos) {
		return chunkNow(level, pos) != null;
	}

	/** Whether something was looked for where no chunk is, since the last time this was asked. */
	boolean missed() {
		boolean was = missed;
		missed = false;
		return was;
	}

	private @Nullable LevelChunk chunk(BlockPos pos) {
		LevelChunk chunk = chunkNow(level, pos);
		missed |= chunk == null;
		return chunk;
	}

	@Override
	public BlockState getBlockState(BlockPos pos) {
		LevelChunk chunk = level.isOutsideBuildHeight(pos) ? null : chunk(pos);
		return chunk == null ? Blocks.AIR.defaultBlockState() : chunk.getBlockState(pos);
	}

	@Override
	public FluidState getFluidState(BlockPos pos) {
		LevelChunk chunk = level.isOutsideBuildHeight(pos) ? null : chunk(pos);
		return chunk == null ? Fluids.EMPTY.defaultFluidState() : chunk.getFluidState(pos);
	}

	@Override
	public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
		LevelChunk chunk = level.isOutsideBuildHeight(pos) ? null : chunk(pos);
		return chunk == null ? null : chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.IMMEDIATE);
	}

	@Override
	public int getHeight() {
		return level.getHeight();
	}

	@Override
	public int getMinY() {
		return level.getMinY();
	}
}
