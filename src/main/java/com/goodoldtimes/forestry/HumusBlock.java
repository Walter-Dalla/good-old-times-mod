package com.goodoldtimes.forestry;

import com.goodoldtimes.forestry.cultivation.HumusRule;
import com.goodoldtimes.ic2.Ic2Resources;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Humus, the soil of the farms: the plants one layer above wear it out on its random ticks
 * ({@link HumusRule}), raising its {@link #GRADE} until it is sand.
 */
public class HumusBlock extends Block {
	/** 0 when placed, up to {@link HumusRule#MAX_GRADE}. */
	public static final IntegerProperty GRADE = IntegerProperty.create("grade", 0, HumusRule.MAX_GRADE);

	public HumusBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(GRADE, 0));
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!HumusRule.decide((dx, dz) -> isPlant(level.getBlockState(pos.offset(dx, 1, dz))), random::nextInt)) {
			return;
		}
		int grade = state.getValue(GRADE);
		level.setBlock(pos, HumusRule.becomesSand(grade) ? Blocks.SAND.defaultBlockState() : state.setValue(GRADE, grade + 1), UPDATE_ALL);
	}

	/** A log or a sapling of the game, or a farm germling; rubber wood, the rubber sapling and the azaleas are neither. */
	private static boolean isPlant(BlockState state) {
		return state.is(BlockTags.OVERWORLD_NATURAL_LOGS)
				|| state.getBlock() instanceof SaplingBlock && !state.is(Ic2Resources.RUBBER_SAPLING)
				|| state.getBlock() instanceof GermlingBlock;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(GRADE);
	}
}
