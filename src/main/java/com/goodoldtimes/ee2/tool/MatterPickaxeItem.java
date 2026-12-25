package com.goodoldtimes.ee2.tool;

import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.area.AreaRule;
import com.goodoldtimes.ee2.area.AreaRule.Tool;
import com.goodoldtimes.ee2.area.Shape;
import com.goodoldtimes.ee2.area.Shape.Cell;
import com.goodoldtimes.ee2.area.Shape.Face;
import com.goodoldtimes.ee2.power.PowerState.Mode;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** The matter pickaxes: a mining mode, and with charge the vein of the ore clicked or of every ore near the player. All free. */
public class MatterPickaxeItem extends MatterToolItem {
	/** How far from the head the use in the air looks for ores. */
	private static final int SEARCH = 2;

	public MatterPickaxeItem(Item.Properties properties, ToolSpec spec) {
		super(properties, spec);
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		if (breaksMatter(state)) {
			return MATTER_SPEED;
		}
		return state.is(BlockTags.MINEABLE_WITH_PICKAXE) ? spec.speedAt(charge(stack)) : spec.elsewhere();
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
		return state.is(BlockTags.MINEABLE_WITH_PICKAXE);
	}

	@Override
	protected void mined(ToolUse use, BlockPos pos, BlockState state) {
		use.impact(Tool.PICKAXE, pos);
	}

	@Override
	protected void click(ToolUse use, BlockPos pos, Face face) {
		use.swing();
		vein(use, AreaBinding.cell(pos));
	}

	@Override
	protected boolean answersAir(ItemStack stack) {
		return charge(stack) > 0;
	}

	/** Each vein is one of its own, with its sound. */
	@Override
	protected void air(ToolUse use) {
		if (use.charge > 0) {
			Shape.cube(use.head(), SEARCH).walk((cell, start) -> {
				if (vein(use, cell)) {
					use.swing();
				}
				return true;
			});
		}
	}

	@Override
	public void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
		air(new ToolUse(level, player, stack, InteractionHand.MAIN_HAND));
	}

	@Override
	public void onExtra(ItemStack stack, ServerLevel level, ServerPlayer player) {
		ToolUse.cycle(player, Mode.TOOL);
	}

	/**
	 * Takes the vein of the ore at {@code first}; false when there is no ore. It falls at the head, in more than one ball
	 * when it has branches: the original drops what it has each time it comes to the end of one.
	 */
	static boolean vein(ToolUse use, Cell first) {
		Cell head = use.head();
		BlockPos.MutableBlockPos last = AreaBinding.pos(first).mutable();
		boolean found = !use.run(AreaRule.oreVein(first), (pos, state) -> {
			// Every neighbour left is taken before a block is done with, so a step to any other cell begins a branch.
			if (last.distChessboard(pos) > 1) {
				use.drop(head);
			}
			if (!AreaBinding.breakBlock(use.area, pos, state)) {
				return false;
			}
			last.set(pos);
			return true;
		}, head).steps().isEmpty();
		if (found) {
			use.flash();
		}
		return found;
	}
}
