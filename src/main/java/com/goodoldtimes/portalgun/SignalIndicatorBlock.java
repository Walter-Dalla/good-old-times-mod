package com.goodoldtimes.portalgun;

import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A lamp plate on a wall that shows whether the block behind it has a redstone signal
 * ({@code docs/modpack/portal-gun-dispositivos.md}, section "Indicador de sinal"). The original read the
 * signal every tick; here a block tick that books the next one does it, so a change that reaches
 * the wall but tells the plate nothing still shows.
 */
public class SignalIndicatorBlock extends HorizontalDirectionalBlock {
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	/** By the side the plate faces: it lies on the opposite one. */
	private static final Map<Direction, VoxelShape> SHAPES = Map.of(
			Direction.NORTH, box(3.0, 3.0, 15.0, 13.0, 13.0, 16.0),
			Direction.SOUTH, box(3.0, 3.0, 0.0, 13.0, 13.0, 1.0),
			Direction.WEST, box(15.0, 3.0, 3.0, 16.0, 13.0, 13.0),
			Direction.EAST, box(0.0, 3.0, 3.0, 1.0, 13.0, 13.0));

	public SignalIndicatorBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(LIT, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, LIT);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}

	/** Facing away from the clicked side; null, so nothing is placed, on a top or bottom face and on a block that is not a full opaque one. */
	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction face = context.getClickedFace();
		if (face.getAxis().isVertical() || !hasWall(context.getLevel(), context.getClickedPos(), face)) {
			return null;
		}
		return defaultBlockState().setValue(FACING, face);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (!level.isClientSide() && !oldState.is(this)) {
			level.scheduleTick(pos, this, 1);
			FallingAbove.drop(level, pos);
		}
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, @Nullable Orientation orientation,
			boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighbor, orientation, movedByPiston);
		if (level.isClientSide()) {
			return;
		}
		FallingAbove.drop(level, pos);
		if (!hasWall(level, pos, state.getValue(FACING))) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), UPDATE_ALL);
		}
	}

	/**
	 * The only place its item drops from. The game does not call it for a removal that skips the
	 * neighbour updates (no {@code UPDATE_NEIGHBORS} flag): that one drops nothing.
	 */
	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		RemovalDrop.drop(level, pos, PortalGunFixtures.SIGNAL_INDICATOR_ITEM);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		boolean lit = signalled(level, pos, state.getValue(FACING));
		if (state.getValue(LIT) != lit) {
			level.setBlock(pos, state.setValue(LIT, lit), UPDATE_CLIENTS);
		}
		level.scheduleTick(pos, this, 1);
	}

	/** A signal at the wall, or a direct one at glowstone under it; with no full block behind, the same at the plate's own cell. */
	private static boolean signalled(Level level, BlockPos pos, Direction facing) {
		BlockPos read = hasWall(level, pos, facing) ? pos.relative(facing.getOpposite()) : pos;
		BlockPos below = read.below();
		return level.hasNeighborSignal(read) || level.getBlockState(below).is(Blocks.GLOWSTONE) && level.getDirectSignalTo(below) > 0;
	}

	private static boolean hasWall(Level level, BlockPos pos, Direction facing) {
		return level.getBlockState(pos.relative(facing.getOpposite())).isSolidRender();
	}
}
