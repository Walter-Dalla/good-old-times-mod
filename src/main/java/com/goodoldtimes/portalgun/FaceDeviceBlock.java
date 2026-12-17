package com.goodoldtimes.portalgun;

import java.util.EnumMap;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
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
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A device held by the face of a full opaque block ({@code docs/modpack/portal-gun-energia.md}, section
 * "Aparelhos de face"): the pellet launcher and catcher and the heat beam emitter, receiver and
 * sensor. It goes, dropping itself, when that block goes. A kind with {@link #ACTIVE} powers every
 * side of it weakly and its support strongly while active. Sand, red sand or gravel right above a
 * device falls. Shape, block entity, what turns {@code active} on and what a pellet or a beam does on
 * meeting it belong to the subclasses and to the pellet and the beam.
 */
public abstract class FaceDeviceBlock extends BaseEntityBlock {
	/** The direction the device looks: away from the block that holds it. */
	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
	/** Whether the device gives a signal; only the kinds that can have it. */
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
	/** Light of every device: half of the full 15, rounded down as 1.2.5 did. */
	public static final int LIGHT = 7;

	private static final int SIGNAL = 15;

	protected FaceDeviceBlock(Properties properties) {
		super(properties);
		BlockState state = stateDefinition.any().setValue(FACING, Direction.UP);
		registerDefaultState(state.hasProperty(ACTIVE) ? state.setValue(ACTIVE, false) : state);
	}

	/** What all the devices share: hardness 0.5, metal sound, {@link #LIGHT}, never an opaque block; water does not wash them away. */
	static BlockBehaviour.Properties deviceProperties() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.strength(0.5F)
				.sound(BlockSoundSets.METAL)
				.lightLevel(state -> LIGHT)
				.noOcclusion()
				.forceSolidOn();
	}

	/** For each facing, a box against the support: {@code width} blocks wide and high, {@code depth} blocks deep. */
	static Map<Direction, VoxelShape> shapes(double width, double depth) {
		Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
		double low = 8.0 - 8.0 * width;
		double high = 8.0 + 8.0 * width;
		double near = 16.0 * depth;
		double far = 16.0 - near;
		shapes.put(Direction.UP, Block.box(low, 0, low, high, near, high));
		shapes.put(Direction.DOWN, Block.box(low, far, low, high, 16, high));
		shapes.put(Direction.SOUTH, Block.box(low, low, 0, high, high, near));
		shapes.put(Direction.NORTH, Block.box(low, low, far, high, high, 16));
		shapes.put(Direction.EAST, Block.box(0, low, low, near, high, high));
		shapes.put(Direction.WEST, Block.box(far, low, low, 16, high, high));
		return shapes;
	}

	/** The position of the block that holds the device. */
	public static BlockPos supportPos(BlockState state, BlockPos pos) {
		return pos.relative(state.getValue(FACING).getOpposite());
	}

	/** Whether the device gives a signal; false for a kind that never does. */
	public static boolean isActive(BlockState state) {
		return state.hasProperty(ACTIVE) && state.getValue(ACTIVE);
	}

	/** Turns the signal of the device at {@code pos} on or off and tells its neighbours and those of its support. */
	static void setActive(Level level, BlockPos pos, BlockState state, boolean active) {
		level.setBlock(pos, state.setValue(ACTIVE, active), Block.UPDATE_ALL);
		updateSupport(level, pos, state);
	}

	private static void updateSupport(Level level, BlockPos pos, BlockState state) {
		level.updateNeighborsAt(supportPos(state, pos), state.getBlock(), null);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	/** On the clicked face, when its block can hold the device; otherwise not placed. */
	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = defaultBlockState().setValue(FACING, context.getClickedFace());
		return canSurvive(state, context.getLevel(), context.getClickedPos()) ? state : null;
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return level.getBlockState(supportPos(state, pos)).isSolidRender();
	}

	/** The support can no longer hold the device: it drops. */
	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
			BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		return direction == state.getValue(FACING).getOpposite() && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		dropSandAbove(level, pos);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, @Nullable Orientation orientation,
			boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighbor, orientation, movedByPiston);
		dropSandAbove(level, pos);
	}

	/** The support may have passed the device's strong signal on: its neighbours look again. */
	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		updateSupport(level, pos, state);
	}

	/** Sand, red sand or gravel right above falls: no device holds it up, as {@link PortalBlock} does not. */
	private static void dropSandAbove(Level level, BlockPos pos) {
		if (level.isClientSide()) {
			return;
		}
		BlockPos above = pos.above();
		BlockState state = level.getBlockState(above);
		if (state.is(Blocks.SAND) || state.is(Blocks.RED_SAND) || state.is(Blocks.GRAVEL)) {
			FallingBlockEntity.fall(level, above, state);
		}
	}

	/** Every kind, as in the original: redstone dust turns toward a launcher or an emitter too. */
	@Override
	protected boolean isSignalSource(BlockState state) {
		return true;
	}

	@Override
	protected int ownSignal(BlockState state, BlockGetter level, BlockPos pos) {
		return isActive(state) ? SIGNAL : 0;
	}

	/** {@code direction} goes from the block that asks to this one: the support asks along the facing. */
	@Override
	protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		return isActive(state) && direction == state.getValue(FACING) ? SIGNAL : 0;
	}

	@Override
	protected boolean propagatesSkylightDown(BlockState state) {
		return true;
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}
}
