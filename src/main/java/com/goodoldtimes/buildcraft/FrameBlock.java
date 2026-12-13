package com.goodoldtimes.buildcraft;

import java.util.Map;
import java.util.function.Function;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The quarry's frame of BuildCraft Factory 3.1.5: a thin bar drawn like a pipe, its core from 4 to
 * 12 sixteenths on the three axes plus one arm towards each neighbour frame ({@link #CONNECTED}).
 * It joins nothing but other frames.
 */
public class FrameBlock extends Block {
	public static final Map<Direction, BooleanProperty> CONNECTED = PipeBlock.PROPERTY_BY_DIRECTION;

	/** Low edge of the core, in sixteenths. */
	private static final double CORE_LOW = 4;
	/** High edge of the core, in sixteenths. */
	private static final double CORE_HIGH = 12;

	private final Function<BlockState, VoxelShape> shapes;

	public FrameBlock(Properties properties) {
		super(properties);
		BlockState initial = stateDefinition.any();
		for (BooleanProperty property : CONNECTED.values()) {
			initial = initial.setValue(property, false);
		}
		registerDefaultState(initial);
		this.shapes = getShapeForEachState(FrameBlock::shapeOf);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return connections(defaultBlockState(), context.getLevel(), context.getClickedPos());
	}

	/**
	 * Placed by other means than a player (the quarry, a command, a test) the frame comes with no
	 * arms: they are worked out on the next tick, once the chunk has handed the state over.
	 */
	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (!oldState.is(this)) {
			level.scheduleTick(pos, this, 1);
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		BlockState connected = connections(state, level, pos);
		if (connected != state) {
			level.setBlock(pos, connected, Block.UPDATE_ALL);
		}
	}

	/** A neighbour changed: the arm on that side follows it. */
	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
			BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		return state.setValue(CONNECTED.get(direction), neighbourState.is(this));
	}

	private BlockState connections(BlockState state, Level level, BlockPos pos) {
		BlockState result = state;
		for (Direction direction : Direction.values()) {
			BlockPos neighbour = pos.relative(direction);
			boolean joined = level.isLoaded(neighbour) && level.getBlockState(neighbour).is(this);
			result = result.setValue(CONNECTED.get(direction), joined);
		}
		return result;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shapes.apply(state);
	}

	/** The core, plus the core's cross-section out to each connected face. */
	private static VoxelShape shapeOf(BlockState state) {
		VoxelShape shape = Block.box(CORE_LOW, CORE_LOW, CORE_LOW, CORE_HIGH, CORE_HIGH, CORE_HIGH);
		for (Direction direction : Direction.values()) {
			if (!state.getValue(CONNECTED.get(direction))) {
				continue;
			}
			VoxelShape arm = switch (direction) {
				case DOWN -> Block.box(CORE_LOW, 0, CORE_LOW, CORE_HIGH, CORE_LOW, CORE_HIGH);
				case UP -> Block.box(CORE_LOW, CORE_HIGH, CORE_LOW, CORE_HIGH, 16, CORE_HIGH);
				case NORTH -> Block.box(CORE_LOW, CORE_LOW, 0, CORE_HIGH, CORE_HIGH, CORE_LOW);
				case SOUTH -> Block.box(CORE_LOW, CORE_LOW, CORE_HIGH, CORE_HIGH, CORE_HIGH, 16);
				case WEST -> Block.box(0, CORE_LOW, CORE_LOW, CORE_LOW, CORE_HIGH, CORE_HIGH);
				case EAST -> Block.box(CORE_HIGH, CORE_LOW, CORE_LOW, 16, CORE_HIGH, CORE_HIGH);
			};
			shape = Shapes.or(shape, arm);
		}
		return shape;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(CONNECTED.values().toArray(BooleanProperty[]::new));
	}
}
