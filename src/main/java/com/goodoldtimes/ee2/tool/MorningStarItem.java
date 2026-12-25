package com.goodoldtimes.ee2.tool;

import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.area.AreaRule.Tool;
import com.goodoldtimes.ee2.area.Shape.Face;
import com.goodoldtimes.ee2.power.PowerState;
import com.goodoldtimes.ee2.power.PowerState.Mode;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** The red morning star: a click works as the red pickaxe, hammer or shovel by the block, and it mines in the modes of all three. */
public class MorningStarItem extends MatterToolItem {
	private static final float EARTH_PER_CHARGE = 4.0F;

	public MorningStarItem(Item.Properties properties, ToolSpec spec) {
		super(properties, spec);
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		if (breaksMatter(state)) {
			return MATTER_SPEED;
		}
		if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
			return spec.speedAt(charge(stack));
		}
		// Charge helps it on everything else too.
		return (state.is(BlockTags.MINEABLE_WITH_SHOVEL) ? ToolSpecs.RED_SHOVEL.speed() : spec.elsewhere()) + EARTH_PER_CHARGE * charge(stack);
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
		return state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL);
	}

	/** The 3 x 3 of the hammers counts only while no mode of the pickaxes is on. */
	@Override
	protected void mined(ToolUse use, BlockPos pos, BlockState state) {
		if (!use.impact(Tool.MORNING_STAR, pos)) {
			use.megaImpact(Tool.MORNING_STAR, pos);
		}
	}

	@Override
	protected void click(ToolUse use, BlockPos pos, Face face) {
		BlockState state = use.level.getBlockState(pos);
		if (state.is(ConventionalBlockTags.ORES)) {
			use.swing();
			MatterPickaxeItem.vein(use, AreaBinding.cell(pos));
		} else if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
			MatterHammerItem.smash(use, Tool.MORNING_STAR, pos, face);
		} else if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
			MatterShovelItem.dig(use, Tool.MORNING_STAR, pos, face);
		} else {
			use.swing();
		}
	}

	/** Five modes in a round: one block, the 3 x 3, and the three of the pickaxes. */
	@Override
	public void onExtra(ItemStack stack, ServerLevel level, ServerPlayer player) {
		PowerState modes = PowerState.of(player.getUUID());
		boolean single = modes.get(Mode.TOOL) == 0;
		boolean hammer = modes.isOn(Mode.HAMMER);
		if (single && !hammer) {
			ToolUse.cycle(player, Mode.HAMMER);
			return;
		}
		ToolUse.cycle(player, Mode.TOOL);
		if (single) {
			// Off again, without a word.
			modes.next(Mode.HAMMER);
		}
	}
}
