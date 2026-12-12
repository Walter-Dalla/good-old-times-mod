package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.item.ElectricSpec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The electric hoe ({@code docs/modpack/industrialcraft-2-ferramentas.md} § Enxada elétrica).
 * Used on a block the player may change, it pays one operation before looking at the block, as
 * 1.95b did, and only then tills dirt, or a grass block clicked on any face but its bottom with
 * nothing above it. Without the operation's charge nothing happens. No sound.
 */
public class ElectricHoeItem extends ElectricToolItem {
	public ElectricHoeItem(Properties properties, ElectricSpec spec, int operationCost, float speed, Mining mining) {
		super(properties, spec, operationCost, speed, mining);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Player player = context.getPlayer();
		if (player != null && !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return canOperate(context.getItemInHand()) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		}
		if (!Ic2Electric.use(context.getItemInHand(), operationCost(), player)) {
			return InteractionResult.PASS;
		}
		if (!tills(level.getBlockState(pos), context.getClickedFace(), level.getBlockState(pos.above()))) {
			return InteractionResult.PASS;
		}
		level.setBlock(pos, Blocks.FARMLAND.defaultBlockState(), Block.UPDATE_ALL);
		return InteractionResult.SUCCESS;
	}

	private static boolean tills(BlockState clicked, Direction face, BlockState above) {
		return clicked.is(Blocks.DIRT) || clicked.is(Blocks.GRASS_BLOCK) && face != Direction.DOWN && above.isAir();
	}
}
