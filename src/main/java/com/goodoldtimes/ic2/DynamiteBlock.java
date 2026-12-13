package com.goodoldtimes.ic2;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A stick of dynamite standing on the floor or leaning on a wall, as a torch
 * ({@code docs/modpack/industrialcraft-2-explosivos.md} § Dinamite). No collision; it never drops
 * itself. A redstone signal or a hand break lights it ({@link DynamiteEntity} standing still, fuse
 * 40, fuse sound); an explosion, or losing every block it could lean on, lights it with fuse 5. The
 * {@code dynamite_remote} block is the same with a remote linked.
 */
public class DynamiteBlock extends Block {
	/** The side of the block it leans on: below, or one of the four walls. */
	public static final EnumProperty<Direction> SUPPORT = EnumProperty.create("support", Direction.class, Direction.DOWN, Direction.NORTH,
			Direction.SOUTH, Direction.WEST, Direction.EAST);
	/** The order 1.95b tries the neighbours in when no face was clicked. */
	private static final List<Direction> SUPPORT_ORDER = List.of(Direction.DOWN, Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH);
	/** Fuse of a stick lit by redstone or by hand. */
	public static final int LIT_FUSE = 40;
	/** Fuse of a stick lit by an explosion, a remote or a lost support. */
	public static final int BLAST_FUSE = 5;

	private static final double HALF = 0.15;
	private static final double FLOOR_HALF = 0.1;
	private static final VoxelShape FLOOR = Shapes.box(0.5 - FLOOR_HALF, 0.0, 0.5 - FLOOR_HALF, 0.5 + FLOOR_HALF, 0.6, 0.5 + FLOOR_HALF);
	private static final VoxelShape WEST = Shapes.box(0.0, 0.2, 0.5 - HALF, HALF * 2.0, 0.8, 0.5 + HALF);
	private static final VoxelShape EAST = Shapes.box(1.0 - HALF * 2.0, 0.2, 0.5 - HALF, 1.0, 0.8, 0.5 + HALF);
	private static final VoxelShape NORTH = Shapes.box(0.5 - HALF, 0.2, 0.0, 0.5 + HALF, 0.8, HALF * 2.0);
	private static final VoxelShape SOUTH = Shapes.box(0.5 - HALF, 0.2, 1.0 - HALF * 2.0, 0.5 + HALF, 0.8, 1.0);

	private final boolean remote;

	public DynamiteBlock(boolean remote, Properties properties) {
		super(properties);
		this.remote = remote;
		registerDefaultState(stateDefinition.any().setValue(SUPPORT, Direction.DOWN));
	}

	/** Whether this is the block with a remote linked. */
	public boolean remote() {
		return remote;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(SUPPORT);
	}

	/** What 1.95b calls a solid block: a full, opaque one, the kind that conducts redstone. */
	private static boolean solid(BlockGetter level, BlockPos pos) {
		return level.getBlockState(pos).isRedstoneConductor(level, pos);
	}

	/** Whether a stick can stand at {@code pos}: a solid block below or on one of the four sides. */
	public static boolean canBePlaced(BlockGetter level, BlockPos pos) {
		for (Direction side : SUPPORT_ORDER) {
			if (solid(level, pos.relative(side))) {
				return true;
			}
		}
		return false;
	}

	/** The first solid neighbour in the order below, west, east, north, south; null when none. */
	public static @Nullable Direction firstSupport(BlockGetter level, BlockPos pos) {
		for (Direction side : SUPPORT_ORDER) {
			if (solid(level, pos.relative(side))) {
				return side;
			}
		}
		return null;
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return canBePlaced(level, pos);
	}

	/** Placed against a face: leans on that block when it is solid (never on a ceiling), else on the first solid neighbour. */
	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction toward = context.getClickedFace().getOpposite();
		BlockPos pos = context.getClickedPos();
		if (toward != Direction.UP && solid(context.getLevel(), pos.relative(toward))) {
			return defaultBlockState().setValue(SUPPORT, toward);
		}
		Direction first = firstSupport(context.getLevel(), pos);
		return first == null ? null : defaultBlockState().setValue(SUPPORT, first);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return switch (state.getValue(SUPPORT)) {
			case WEST -> WEST;
			case EAST -> EAST;
			case NORTH -> NORTH;
			case SOUTH -> SOUTH;
			default -> FLOOR;
		};
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.empty();
	}

	/** Placed where a redstone signal reaches it: lit at once. */
	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!oldState.is(state.getBlock()) && level instanceof ServerLevel serverLevel && level.hasNeighborSignal(pos)) {
			light(serverLevel, pos);
		}
	}

	/**
	 * A redstone signal here lights the stick (1.95b also asked that the neighbour that changed be a
	 * signal source; the game no longer says which neighbour changed, and a signal only arrives
	 * through such a change). Otherwise, with no solid block
	 * left around, it is lit with the short fuse; with the block it leaned on gone but another one
	 * left, it just disappears.
	 */
	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, @Nullable Orientation orientation,
			boolean movedByPiston) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		if (level.hasNeighborSignal(pos)) {
			light(serverLevel, pos);
		} else if (!canBePlaced(level, pos)) {
			level.removeBlock(pos, false);
			DynamiteEntity.standing(serverLevel, pos, BLAST_FUSE);
		} else if (!solid(level, pos.relative(state.getValue(SUPPORT)))) {
			level.removeBlock(pos, false);
		}
	}

	/** At random: a linked stick whose position is no longer on the remote list goes back to plain dynamite. */
	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (remote && !RemoteItem.isLinked(level, pos)) {
			level.setBlock(pos, Ic2Explosives.DYNAMITE_BLOCK.withPropertiesOf(state), Block.UPDATE_ALL);
		}
	}

	/** Removes the stick and lights it in place with the full block fuse and the fuse sound. */
	private static void light(ServerLevel level, BlockPos pos) {
		level.removeBlock(pos, false);
		DynamiteEntity lit = DynamiteEntity.standing(level, pos, LIT_FUSE);
		level.playSound(null, lit.getX(), lit.getY(), lit.getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
	}

	/** Broken by a player, in any game mode as in 1.95b: lit with the full block fuse; nothing drops. */
	@Override
	public void destroy(LevelAccessor level, BlockPos pos, BlockState state) {
		if (level instanceof ServerLevel serverLevel) {
			DynamiteEntity lit = DynamiteEntity.standing(serverLevel, pos, LIT_FUSE);
			serverLevel.playSound(null, lit.getX(), lit.getY(), lit.getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
		}
	}

	/** Reached by an explosion: lit with the short fuse. */
	@Override
	public void wasExploded(ServerLevel level, BlockPos pos, Explosion explosion) {
		DynamiteEntity.standing(level, pos, BLAST_FUSE);
	}

	@Override
	public boolean dropFromExplosion(Explosion explosion) {
		return false;
	}
}
