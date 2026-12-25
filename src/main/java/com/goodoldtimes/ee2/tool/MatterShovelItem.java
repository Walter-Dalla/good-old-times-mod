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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The matter shovels: a mining mode, and with charge a square of earth, which asks for fuel and spends none, or a vein of gravel, which spends it. */
public class MatterShovelItem extends MatterToolItem {
	public MatterShovelItem(Item.Properties properties, ToolSpec spec) {
		super(properties, spec);
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		return state.is(BlockTags.MINEABLE_WITH_SHOVEL) ? spec.speedAt(charge(stack)) : spec.elsewhere();
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
		return state.is(BlockTags.MINEABLE_WITH_SHOVEL);
	}

	@Override
	protected void mined(ToolUse use, BlockPos pos, BlockState state) {
		use.impact(Tool.SHOVEL, pos);
	}

	@Override
	protected void click(ToolUse use, BlockPos pos, Face face) {
		dig(use, Tool.SHOVEL, pos, face);
	}

	@Override
	public void onExtra(ItemStack stack, ServerLevel level, ServerPlayer player) {
		ToolUse.cycle(player, Mode.TOOL);
	}

	/** The vein of the gravel clicked, or else the square of what {@code tool} takes. */
	static void dig(ToolUse use, Tool tool, BlockPos pos, Face face) {
		Cell clicked = AreaBinding.cell(pos);
		use.swing();
		use.flash();
		if (use.level.getBlockState(pos).is(Blocks.GRAVEL)) {
			use.run(AreaRule.gravelVein(clicked), (gravel, state) -> takeGravel(use, gravel, state), clicked);
		} else {
			use.run(AreaRule.plane(tool, clicked, face, use.charge), clicked);
		}
	}

	/** Its smoke is one block higher than that of the other blocks. */
	private static boolean takeGravel(ToolUse use, BlockPos pos, BlockState state) {
		if (!AreaBinding.take(use.area, pos, state, Block.getDrops(state, use.level, pos, null, use.player, use.stack))) {
			return false;
		}
		AreaBinding.puff(use.level, pos.above());
		return true;
	}
}
