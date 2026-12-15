package com.goodoldtimes.redpower;

import com.goodoldtimes.redpower.world.FlaxRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Flax seeds: used on the top of moist farmland with two blocks of air over it, one seed plants a {@link FlaxBlock}. */
public class FlaxSeedsItem extends Item {
	public FlaxSeedsItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos farmland = context.getClickedPos();
		BlockPos plant = farmland.above();
		if (context.getClickedFace() != Direction.UP || !FlaxRule.canPlant(FlaxBlock.isMoistFarmland(level, farmland),
				level.isEmptyBlock(plant), level.isEmptyBlock(plant.above()))) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (!level.setBlock(plant, RedPowerPlants.FLAX.defaultBlockState(), Block.UPDATE_ALL)) {
			return InteractionResult.PASS;
		}
		context.getItemInHand().consume(1, context.getPlayer());
		return InteractionResult.SUCCESS;
	}
}
