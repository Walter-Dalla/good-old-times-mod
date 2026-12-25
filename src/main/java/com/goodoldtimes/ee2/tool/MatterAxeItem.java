package com.goodoldtimes.ee2.tool;

import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.area.AreaRule;
import com.goodoldtimes.ee2.area.Shape.Cell;
import com.goodoldtimes.ee2.area.Shape.Face;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;

/** The matter axes: with charge, the logs around for a unit of fuel each and the leaves for none. A click works around the block and then around the head. */
public class MatterAxeItem extends MatterToolItem {
	public MatterAxeItem(Item.Properties properties, ToolSpec spec) {
		super(properties, spec);
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		return isWood(state) ? spec.speedAt(charge(stack)) : spec.elsewhere();
	}

	static boolean isWood(BlockState state) {
		return state.is(BlockTags.MINEABLE_WITH_AXE);
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
		return isWood(state);
	}

	@Override
	protected boolean answersClick(ItemStack stack, UseOnContext context) {
		return true;
	}

	@Override
	protected void click(ToolUse use, BlockPos pos, Face face) {
		use.flash();
		if (use.charge > 0) {
			// The dark one sounds once more when it works.
			if (!spec.red()) {
				use.flash();
			}
			fell(use, AreaBinding.cell(pos));
		}
		air(use);
	}

	@Override
	protected boolean answersAir(ItemStack stack) {
		return true;
	}

	@Override
	protected void air(ToolUse use) {
		use.flash();
		if (use.charge > 0) {
			fell(use, use.head());
		}
	}

	@Override
	public void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
		air(new ToolUse(level, player, stack, InteractionHand.MAIN_HAND));
	}

	static void fell(ToolUse use, Cell origin) {
		use.swing();
		use.run(AreaRule.axe(origin, use.charge), origin);
	}
}
