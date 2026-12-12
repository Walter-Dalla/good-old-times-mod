package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.item.ElectricSpec;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The electric treetap ({@code docs/modpack/industrialcraft-2-ferramentas.md} § Torneira elétrica):
 * on rubber wood, one operation pays for exactly what the plain treetap does there
 * ({@link TreetapItem#extract}); anywhere else, or without the charge, nothing. Breaking a block
 * costs nothing: it is no digging tool.
 */
public class ElectricTreetapItem extends ElectricToolItem {
	public ElectricTreetapItem(Properties properties, ElectricSpec spec, int operationCost) {
		super(properties, spec, operationCost, 1.0F, Mining.NONE);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		ItemStack stack = context.getItemInHand();
		if (!state.is(Ic2Resources.RUBBER_WOOD)) {
			return InteractionResult.PASS;
		}
		if (!(level instanceof ServerLevel server)) {
			return canOperate(stack) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		}
		if (!Ic2Electric.use(stack, operationCost(), context.getPlayer())) {
			return InteractionResult.PASS;
		}
		TreetapItem.extract(server, pos, state, context.getClickedFace(), server.getRandom());
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
		return true;
	}
}
