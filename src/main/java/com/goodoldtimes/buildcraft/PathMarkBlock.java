package com.goodoldtimes.buildcraft;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;

/**
 * The path mark of BuildCraft Builders 3.1.5 ({@code docs/modpack/buildcraft-marcos.md}, section Marco de
 * caminho): the land mark's post, whose click starts a search for another path mark to link with. The
 * block is {@link #ACTIVE} while its search runs.
 */
public class PathMarkBlock extends LandMarkBlock {
	/** Whether the mark's search runs: the block then shows its searching texture. */
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

	public PathMarkBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(ACTIVE, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(ACTIVE);
	}

	/** A click starts the search. */
	@Override
	protected void connect(ServerLevel level, BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof PathMarkBlockEntity mark) {
			mark.tryConnection();
		}
	}

	/** A neighbour changed: the mark re-reads the redstone power that shows its signal lines. */
	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation,
			boolean movedByPiston) {
		if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof PathMarkBlockEntity mark) {
			mark.readPower();
		}
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new PathMarkBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, BuildCraftBuilders.PATH_MARK_BLOCK_ENTITY, PathMarkBlockEntity::serverTick);
	}
}
