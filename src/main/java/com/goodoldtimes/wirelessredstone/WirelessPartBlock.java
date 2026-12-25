package com.goodoldtimes.wirelessredstone;

import java.util.function.BiFunction;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.MicroHostBlock;
import com.goodoldtimes.redpower.MicroHostBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * The block of a wireless part, one for each of the three: the ether asks what the block entity is, so each has a class
 * of block entity of its own.
 */
public class WirelessPartBlock extends MicroHostBlock {
	private final BiFunction<BlockPos, BlockState, MicroHostBlockEntity> entity;

	public WirelessPartBlock(Properties properties, BiFunction<BlockPos, BlockState, MicroHostBlockEntity> entity) {
		super(properties.lightLevel(state -> state.getValue(LIGHT)));
		this.entity = entity;
		registerDefaultState(defaultBlockState().setValue(LIGHT, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LIGHT);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return entity.apply(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return coreTicker(level);
	}
}
