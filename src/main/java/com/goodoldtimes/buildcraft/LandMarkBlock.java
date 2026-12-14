package com.goodoldtimes.buildcraft;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The land mark of BuildCraft Builders 3.1.5 ({@code docs/modpack/buildcraft-marcos.md}): a thin
 * post standing out of the face of the block that holds it ({@link #FACING} points away from that
 * block), with no collision. A click links it to other land marks; a neighbour change re-reads the
 * redstone power for the signal lines; the group dissolves when the mark goes. The path mark is the
 * same post ({@link PathMarkBlock}).
 */
public class LandMarkBlock extends BaseEntityBlock {
	/** The direction the post points: away from the block that holds it. */
	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
	/** Light of the post: half of the full 15, rounded down as 1.2.5 did. */
	public static final int LIGHT = 7;
	/** Half the width of the post and its length, in sixteenths of a block (0.15 and 0.65 of a block). */
	private static final double HALF_WIDTH = 2.4;
	private static final double LENGTH = 10.4;
	/**
	 * Where the post looks for a support when the clicked face cannot hold it, as the direction it
	 * would point: held from the west, the east, the north, the south, below, above.
	 */
	private static final List<Direction> FALLBACK = List.of(Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH,
			Direction.UP, Direction.DOWN);
	private static final Map<Direction, VoxelShape> SHAPES = shapes();

	/** A mark whose signal lines follow the redstone power: the land mark and the path mark. */
	interface PoweredMark {
		/** A neighbour changed: the power is read again; the signal lines follow it. */
		void readPower();
	}

	public LandMarkBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
	}

	private static Map<Direction, VoxelShape> shapes() {
		Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
		double low = 8 - HALF_WIDTH;
		double high = 8 + HALF_WIDTH;
		double far = 16 - LENGTH;
		shapes.put(Direction.UP, Block.box(low, 0, low, high, LENGTH, high));
		shapes.put(Direction.DOWN, Block.box(low, far, low, high, 16, high));
		shapes.put(Direction.EAST, Block.box(0, low, low, LENGTH, high, high));
		shapes.put(Direction.WEST, Block.box(far, low, low, 16, high, high));
		shapes.put(Direction.SOUTH, Block.box(low, low, 0, high, high, LENGTH));
		shapes.put(Direction.NORTH, Block.box(low, low, far, high, high, 16));
		return shapes;
	}

	/** Whether the block at {@code pos} can hold a post: a solid, opaque cube, as for a torch in 1.2.5. */
	public static boolean canHold(BlockGetter level, BlockPos pos) {
		return level.getBlockState(pos).isSolidRender();
	}

	/** The position of the block that holds the post. */
	public static BlockPos supportPos(BlockState state, BlockPos pos) {
		return pos.relative(state.getValue(FACING).getOpposite());
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	/**
	 * Held by the clicked block when it can hold the post; otherwise by the first neighbour that can,
	 * in the order west, east, north, south, below, above; with none, not placed.
	 */
	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockPos pos = context.getClickedPos();
		Direction clicked = context.getClickedFace();
		if (canHold(context.getLevel(), pos.relative(clicked.getOpposite()))) {
			return defaultBlockState().setValue(FACING, clicked);
		}
		for (Direction facing : FALLBACK) {
			if (canHold(context.getLevel(), pos.relative(facing.getOpposite()))) {
				return defaultBlockState().setValue(FACING, facing);
			}
		}
		return null;
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return canHold(level, supportPos(state, pos));
	}

	/** The support can no longer hold the post: it pops off. */
	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
			BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		if (direction == state.getValue(FACING).getOpposite() && !canSurvive(state, level, pos)) {
			return Blocks.AIR.defaultBlockState();
		}
		return state;
	}

	/** A neighbour changed: the mark re-reads the redstone power that shows its signal lines. */
	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation,
			boolean movedByPiston) {
		if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof PoweredMark mark) {
			mark.readPower();
		}
	}

	/** A click links the mark, on the server. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (level instanceof ServerLevel serverLevel) {
			connect(serverLevel, pos);
		}
		return InteractionResult.SUCCESS;
	}

	/** What a click does on the server: the land mark looks for partners on the three axes. */
	protected void connect(ServerLevel level, BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof LandMarkBlockEntity mark) {
			mark.tryConnection();
		}
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new LandMarkBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, BuildCraftBuilders.LAND_MARK_BLOCK_ENTITY, LandMarkBlockEntity::serverTick);
	}
}
