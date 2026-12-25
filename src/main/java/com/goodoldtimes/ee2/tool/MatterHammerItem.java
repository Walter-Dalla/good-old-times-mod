package com.goodoldtimes.ee2.tool;

import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.area.AreaRule;
import com.goodoldtimes.ee2.area.AreaRule.Tool;
import com.goodoldtimes.ee2.area.Shape.Cell;
import com.goodoldtimes.ee2.area.Shape.Face;
import com.goodoldtimes.ee2.power.PowerState.Mode;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** The matter hammers: a mode that breaks 3 x 3, and with charge a box of stone from the face clicked, for a unit of fuel a block. */
public class MatterHammerItem extends MatterToolItem {
	/** The digging speed on stone at any charge but 0. */
	static final float CHARGED_SPEED = 30.0F;

	public MatterHammerItem(Item.Properties properties, ToolSpec spec) {
		super(properties, spec);
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
			return spec.elsewhere();
		}
		return charge(stack) > 0 ? CHARGED_SPEED : spec.speed();
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
		return state.is(BlockTags.MINEABLE_WITH_PICKAXE);
	}

	@Override
	protected void mined(ToolUse use, BlockPos pos, BlockState state) {
		use.megaImpact(Tool.HAMMER, pos);
	}

	@Override
	protected void click(ToolUse use, BlockPos pos, Face face) {
		smash(use, Tool.HAMMER, pos, face);
	}

	@Override
	public void onExtra(ItemStack stack, ServerLevel level, ServerPlayer player) {
		ToolUse.cycle(player, Mode.HAMMER);
	}

	static void smash(ToolUse use, Tool tool, BlockPos pos, Face face) {
		Cell clicked = AreaBinding.cell(pos);
		use.swing();
		use.flash();
		use.run(AreaRule.hammer(tool, clicked, face, use.charge), clicked);
	}
}
