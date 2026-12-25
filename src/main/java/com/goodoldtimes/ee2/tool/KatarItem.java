package com.goodoldtimes.ee2.tool;

import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.area.AreaRule;
import com.goodoldtimes.ee2.area.Shape.Cell;
import com.goodoldtimes.ee2.area.Shape.Face;
import com.goodoldtimes.ee2.power.PowerState.Mode;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The red katar: a click works as the red shears, hoe or axe by the block, a release strikes as the red sword, and the use key blocks. */
public class KatarItem extends MatterToolItem {
	public KatarItem(Item.Properties properties, ToolSpec spec) {
		super(MatterSwordItem.blocking(properties), spec);
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		// Plants first: a vine counts as wood for the game's axes.
		return MatterShearsItem.plantSpeed(state, spec.speed(), groundSpeed(state, charge(stack)));
	}

	private float groundSpeed(BlockState state, int charge) {
		if (MatterHoeItem.isSoil(state)) {
			return ToolSpecs.RED_HOE.speedAt(charge);
		}
		return MatterAxeItem.isWood(state) ? ToolSpecs.RED_AXE.speedAt(charge) : spec.elsewhere();
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
		return state.is(Blocks.COBWEB);
	}

	/** Whole, and unlike with the shears of its own kind. */
	@Override
	protected void mined(ToolUse use, BlockPos pos, BlockState state) {
		MatterShearsItem.dropPlant(use, pos, state);
	}

	@Override
	protected boolean answersClick(ItemStack stack, UseOnContext context) {
		return true;
	}

	/** It blocks after any click, one that worked too. */
	@Override
	protected InteractionResult afterClick() {
		return InteractionResult.PASS;
	}

	@Override
	protected void click(ToolUse use, BlockPos pos, Face face) {
		BlockState state = use.level.getBlockState(pos);
		Cell clicked = AreaBinding.cell(pos);
		if (MatterHoeItem.isTillable(state)) {
			if (!use.level.getBlockState(pos.above()).isAir()) {
				return;
			}
			if (use.charge == 0) {
				MatterHoeItem.tillOne(use, pos, face);
			} else {
				use.flash();
				MatterHoeItem.tillAround(use, pos);
			}
		} else if (use.charge > 0 && MatterShearsItem.isSheared(state)) {
			use.flash();
			use.swing();
			MatterShearsItem.takeWhole(use, AreaRule.shears(clicked, use.charge), clicked);
		} else if (use.charge > 0 && state.is(BlockTags.LOGS)) {
			use.flash();
			MatterAxeItem.fell(use, clicked);
		}
	}

	/** Unlike the swords it is silent when no level could be paid. */
	@Override
	public void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
		ToolUse use = new ToolUse(level, player, stack, InteractionHand.MAIN_HAND);
		if (MatterSwordItem.strike(use, spec.damage())) {
			use.flash();
		}
	}

	@Override
	public void onExtra(ItemStack stack, ServerLevel level, ServerPlayer player) {
		ToolUse.cycle(player, Mode.SWORD);
	}

	@Override
	public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
		return AnimalShears.shears(target) ? AnimalShears.damageBonus(damage) : super.getAttackDamageBonus(target, damage, source);
	}

	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		if (attacker instanceof ServerPlayer player) {
			AnimalShears.KATAR.hit(new ToolUse(player.level(), player, stack, InteractionHand.MAIN_HAND), target);
		}
	}
}
