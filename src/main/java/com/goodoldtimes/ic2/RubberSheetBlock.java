package com.goodoldtimes.ic2;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * IndustrialCraft 2's rubber sheet, the "rubber trampoline": a mat one eighth of a block thick,
 * held by a solid block or another sheet on one of its four sides. Stretched over air, it throws
 * back what falls on it fast enough, and a creature on a sheet that no line of sheets ties to
 * solid ground on both ends tears it.
 */
public class RubberSheetBlock extends Block {
	private static final VoxelShape SHAPE = Shapes.box(0.0, 0.0, 0.0, 1.0, 0.125, 1.0);

	/** Falling at this speed per tick or faster, an entity bounces. */
	static final double BOUNCE_SPEED = -0.4F;
	/** Horizontal speed is multiplied by this on a bounce. */
	static final double SPREAD = 1.1F;
	/** Vertical speed is multiplied by this on a bounce: a jumping creature, a sneaking player, anything else. */
	static final double JUMPING_BOUNCE = -1.3F;
	static final double SNEAKING_BOUNCE = -0.1F;
	static final double BOUNCE = -0.8F;

	public RubberSheetBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	/** A block that holds a sheet beside it: a solid full block or another sheet. */
	private boolean holds(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.isSolidRender() || state.is(this);
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (holds(level, pos.relative(side))) {
				return true;
			}
		}
		return false;
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
			BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
		return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
	}

	private static boolean solid(BlockGetter level, BlockPos pos) {
		return level.getBlockState(pos).isSolidRender();
	}

	/**
	 * True when the line of sheets through {@code pos}, along x or along z, ends on solid ground at
	 * both ends: each way it walks over sheets until a solid block in the line, or a sheet resting
	 * on a solid block.
	 */
	public boolean canSupportWeight(BlockGetter level, BlockPos pos) {
		return (anchored(level, pos, Direction.WEST) && anchored(level, pos, Direction.EAST))
				|| (anchored(level, pos, Direction.NORTH) && anchored(level, pos, Direction.SOUTH));
	}

	private boolean anchored(BlockGetter level, BlockPos start, Direction way) {
		BlockPos pos = start;
		while (true) {
			if (solid(level, pos)) {
				return true;
			}
			if (!level.getBlockState(pos).is(this)) {
				return false;
			}
			if (solid(level, pos.below())) {
				return true;
			}
			pos = pos.relative(way);
		}
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean intersects) {
		if (level.getBlockState(pos.below()).isRedstoneConductor(level, pos.below())) {
			return;
		}
		if (entity instanceof LivingEntity && !canSupportWeight(level, pos)) {
			if (level instanceof ServerLevel) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
			return;
		}
		Vec3 motion = entity.getDeltaMovement();
		if (motion.y > BOUNCE_SPEED) {
			return;
		}
		entity.resetFallDistance();
		double bounce = BOUNCE;
		if (entity instanceof LivingEntity living) {
			if (living.isJumping()) {
				bounce = JUMPING_BOUNCE;
			} else if (living instanceof Player player && player.isShiftKeyDown()) {
				bounce = SNEAKING_BOUNCE;
			}
		}
		entity.setDeltaMovement(motion.x * SPREAD, motion.y * bounce, motion.z * SPREAD);
	}
}
