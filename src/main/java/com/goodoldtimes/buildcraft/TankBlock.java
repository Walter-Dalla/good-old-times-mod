package com.goodoldtimes.buildcraft;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The tank of BuildCraft Factory 3.1.5 in the world, {@code good-old-times:buildcraft_tank}: a
 * glass column 12/16 wide and a full block high. Tanks stacked straight on top of each other make
 * one column of fluid ({@link TankBlockEntity}); {@link #STACKED} tells the model that the block
 * below is a tank too. A click with a fluid container fills or empties the column.
 */
public class TankBlock extends BaseEntityBlock {
	/** True when the block below is a tank: the side drawn joins the one below. */
	public static final BooleanProperty STACKED = BooleanProperty.create("stacked");
	private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 16, 14);

	public TankBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(STACKED, false));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState below = context.getLevel().getBlockState(context.getClickedPos().below());
		return defaultBlockState().setValue(STACKED, below.getBlock() instanceof TankBlock);
	}

	/** The block below changed: {@link #STACKED} follows it. */
	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
			BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		if (direction == Direction.DOWN) {
			return state.setValue(STACKED, neighbourState.getBlock() instanceof TankBlock);
		}
		return state;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	/**
	 * A fluid container in hand fills the column or is filled from it; the click is used when some
	 * fluid moved. Run on both sides, so the client does not go on to use the item (a water bucket
	 * would pour); the server's result is the one kept.
	 */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hitResult) {
		if (level.getBlockEntity(pos) instanceof TankBlockEntity tank
				&& FluidStorageUtil.interactWithFluidStorage(tank.fluidStorage(hitResult.getDirection()), player, hand)) {
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new TankBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null
				: createTickerHelper(type, BuildCraftFactoryMachines.TANK_BLOCK_ENTITY, TankBlockEntity::serverTick);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(STACKED);
	}
}
