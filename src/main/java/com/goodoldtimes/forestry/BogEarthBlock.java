package com.goodoldtimes.forestry;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Bog earth: on a random tick, water (source or flowing) in the 3 x 3 of its own layer and a draw
 * of one in {@link BogEarthRule#MATURE_CHANCE} raise its {@link #MATURITY} by one, up to
 * {@link BogEarthRule#MAX_MATURITY}, where it has become peat. What it drops is in its loot table.
 */
public class BogEarthBlock extends Block {
	/** 0 when placed; {@link BogEarthRule#MAX_MATURITY} when it has become peat. */
	public static final IntegerProperty MATURITY = IntegerProperty.create("maturity", 0, BogEarthRule.MAX_MATURITY);

	public BogEarthBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(MATURITY, 0));
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		int maturity = state.getValue(MATURITY);
		if (maturity >= BogEarthRule.MAX_MATURITY
				|| !BogEarthRule.moistened((dx, dz) -> level.getFluidState(pos.offset(dx, 0, dz)).is(FluidTags.WATER))) {
			return;
		}
		int next = BogEarthRule.mature(maturity, random.nextInt(BogEarthRule.MATURE_CHANCE));
		if (next != maturity) {
			level.setBlock(pos, state.setValue(MATURITY, next), Block.UPDATE_ALL);
		}
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(MATURITY);
	}
}
