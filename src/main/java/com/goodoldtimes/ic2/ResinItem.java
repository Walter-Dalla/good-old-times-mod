package com.goodoldtimes.ic2;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The sticky resin of IndustrialCraft 2. Used on the top of a block with air above it and a solid
 * full top, it lays a {@link ResinSheetBlock} there and one resin is used up.
 */
public class ResinItem extends Item {
	public ResinItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (context.getClickedFace() != Direction.UP) {
			return InteractionResult.PASS;
		}
		Level level = context.getLevel();
		BlockPos above = context.getClickedPos().above();
		BlockState sheet = Ic2Resources.RESIN_SHEET.defaultBlockState();
		Player player = context.getPlayer();
		if (!level.getBlockState(above).isAir() || !sheet.canSurvive(level, above)
				|| player != null && !player.mayUseItemAt(above, Direction.UP, context.getItemInHand())) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			level.setBlock(above, sheet, Block.UPDATE_ALL);
			context.getItemInHand().consume(1, player);
		}
		return InteractionResult.SUCCESS;
	}
}
