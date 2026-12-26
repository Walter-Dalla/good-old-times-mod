package com.goodoldtimes.redpower;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The disk drive of the computer. Its {@link #FACING} is the front, turned to the player at placement, which shows whether
 * there is a disk inside and whether the drive is at work, and through which the disk comes out.
 */
public class DiskDriveBlock extends BaseEntityBlock {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	/** There is a disk inside. */
	public static final BooleanProperty DISK = BooleanProperty.create("disk");
	/** The light is on: a command was done a moment ago, and the disk does not come out by hand. */
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

	public DiskDriveBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(DISK, false).setValue(ACTIVE, false));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (level instanceof ServerLevel server && !oldState.is(this)) {
			WireWorld.plainNodeChanged(server, pos);
		}
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		WireWorld.plainNodeChanged(level, pos);
	}

	/** A disk goes into an empty drive; over a full one the click is that of any other item. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hit) {
		if (stack.getItem() instanceof DiskItem && insert(level, pos, player, hand, stack)) {
			return InteractionResult.SUCCESS;
		}
		return super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	/**
	 * Puts the disk of a hand into an empty drive. It leaves the hand in creative too, or there would be two with one serial
	 * number.
	 *
	 * @return whether it went in; on the client, whether it will
	 */
	static boolean insert(Level level, BlockPos pos, @Nullable Player player, InteractionHand hand, ItemStack stack) {
		if (!(level.getBlockEntity(pos) instanceof DiskDriveBlockEntity drive)) {
			return false;
		}
		if (level.isClientSide()) {
			return !drive.getBlockState().getValue(DISK);
		}
		if (!drive.insert(stack)) {
			return false;
		}
		if (player != null && stack.isEmpty()) {
			// The game gives a creative player back the count of the stack it holds, so the hand must hold another.
			player.setItemInHand(hand, ItemStack.EMPTY);
		}
		return true;
	}

	/** The disk comes out, unless the drive is at work or the player sneaks; then the click is for the item in hand. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel server) {
			return level.getBlockEntity(pos) instanceof DiskDriveBlockEntity drive && drive.release(server) ? InteractionResult.SUCCESS
					: InteractionResult.PASS;
		}
		return state.getValue(DISK) && !state.getValue(ACTIVE) ? InteractionResult.SUCCESS : InteractionResult.PASS;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new DiskDriveBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (!(level instanceof ServerLevel server)) {
			return null;
		}
		return createTickerHelper(type, RedPowerDisks.DISK_DRIVE_ENTITY, (tickLevel, pos, tickState, drive) -> drive.serverTick(server));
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
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, DISK, ACTIVE);
	}
}
