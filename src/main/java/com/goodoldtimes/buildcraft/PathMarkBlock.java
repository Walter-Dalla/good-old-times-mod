package com.goodoldtimes.buildcraft;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The path mark of BuildCraft Builders 3.1.5 ({@code docs/modpack/buildcraft-marcos.md}, section Marco de
 * caminho): the land mark's post, whose click starts a search for another path mark to link with.
 */
public class PathMarkBlock extends LandMarkBlock {
	public PathMarkBlock(Properties properties) {
		super(properties);
	}

	/** A click starts the search. */
	@Override
	protected void connect(ServerLevel level, BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof PathMarkBlockEntity mark) {
			mark.tryConnection();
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
