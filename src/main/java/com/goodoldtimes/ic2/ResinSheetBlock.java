package com.goodoldtimes.ic2;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The sheet of sticky resin a player lays with the resin: 2 pixels high, no collision. It needs a
 * solid full top under it and breaks when that support goes. An entity in it is slowed, per tick of
 * contact: it keeps {@link #HORIZONTAL_KEPT} of its horizontal speed, {@link #VERTICAL_KEPT} of its
 * vertical speed and {@link #FALL_KEPT} of its fall distance. Contact is the whole cell, not the 2
 * pixels (the game's default inside shape): 1.2.5 called the block for every cell an entity's box
 * overlapped, whatever the block's shape.
 */
public class ResinSheetBlock extends Block {
	public static final double HORIZONTAL_KEPT = 0.6;
	public static final double VERTICAL_KEPT = 0.85;
	public static final double FALL_KEPT = 0.75;

	private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 2.0, 16.0);

	public ResinSheetBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	/** A solid full top right below. */
	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		BlockPos below = pos.below();
		return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour,
			BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		if (directionToNeighbour == Direction.DOWN && !canSurvive(state, level, pos)) {
			return Blocks.AIR.defaultBlockState();
		}
		return state;
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean isPrecise) {
		Vec3 speed = entity.getDeltaMovement();
		entity.setDeltaMovement(speed.x * HORIZONTAL_KEPT, speed.y * VERTICAL_KEPT, speed.z * HORIZONTAL_KEPT);
		entity.fallDistance *= FALL_KEPT;
	}
}
