package com.goodoldtimes.ee2.tool;

import java.util.List;

import com.goodoldtimes.ee2.area.AreaAction;
import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.area.AreaRule;
import com.goodoldtimes.ee2.area.Shape.Cell;
import com.goodoldtimes.ee2.area.Shape.Face;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The matter shears: with charge, the leaves and the small plants around, whole, for a unit of fuel each; and the sheep and mooshrooms they hit. */
public class MatterShearsItem extends MatterToolItem {
	private static final float WOOL_SPEED = 5.0F;

	private final AnimalShears animals;

	public MatterShearsItem(Item.Properties properties, ToolSpec spec) {
		super(properties, spec);
		this.animals = spec.red() ? AnimalShears.RED : AnimalShears.DARK;
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		return plantSpeed(state, spec.speed(), spec.elsewhere());
	}

	/** The digging speed of what cuts: {@code onPlants} on leaves, vines and cobweb, {@link #WOOL_SPEED} on wool. */
	static float plantSpeed(BlockState state, float onPlants, float elsewhere) {
		if (state.is(BlockTags.LEAVES) || state.is(Blocks.VINE) || state.is(Blocks.COBWEB)) {
			return onPlants;
		}
		return state.is(BlockTags.WOOL) ? WOOL_SPEED : elsewhere;
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
		return state.is(Blocks.COBWEB);
	}

	/** Besides what it gives by itself, a plant falls whole, but the shears forget its kind. */
	@Override
	protected void mined(ToolUse use, BlockPos pos, BlockState state) {
		if (state.is(BlockTags.LEAVES)) {
			Block.popResource(use.level, pos, new ItemStack(Blocks.OAK_LEAVES));
		} else if (state.is(Blocks.SHORT_GRASS) || state.is(Blocks.FERN)) {
			Block.popResource(use.level, pos, new ItemStack(Blocks.DEAD_BUSH));
		} else {
			dropPlant(use, pos, state);
		}
	}

	/** Drops the block of {@code state} itself, if it is one that shears take. */
	static void dropPlant(ToolUse use, BlockPos pos, BlockState state) {
		if (isSheared(state)) {
			Block.popResource(use.level, pos, new ItemStack(state.getBlock()));
		}
	}

	static boolean isSheared(BlockState state) {
		return state.is(BlockTags.LEAVES) || state.is(Blocks.VINE) || state.is(Blocks.COBWEB) || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.FERN)
				|| state.is(Blocks.DEAD_BUSH);
	}

	@Override
	protected boolean answersClick(ItemStack stack, UseOnContext context) {
		return true;
	}

	/** It works only without fuel, and leaves a debt; the use in the air that follows then has it to pay. */
	@Override
	protected void click(ToolUse use, BlockPos pos, Face face) {
		if (spec.red() || use.charge > 0) {
			use.flash();
		}
		if (use.charge > 0) {
			use.swing();
			Cell clicked = AreaBinding.cell(pos);
			AreaAction action = AreaRule.shearsClick(clicked, use.charge);
			if (spec.red()) {
				use.run(action, clicked);
			} else {
				takeWhole(use, action, clicked);
			}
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
			use.swing();
			takeWhole(use, AreaRule.shears(use.head(), use.charge), use.head());
		}
	}

	@Override
	public void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
		air(new ToolUse(level, player, stack, InteractionHand.MAIN_HAND));
	}

	/** Takes the plants of {@code action}, each as the block it is. */
	static void takeWhole(ToolUse use, AreaAction action, Cell at) {
		use.run(action, (pos, state) -> {
			if (!AreaBinding.take(use.area, pos, state, List.of(new ItemStack(state.getBlock())))) {
				return false;
			}
			AreaBinding.puff(use.level, pos);
			return true;
		}, at);
	}

	@Override
	public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
		return AnimalShears.shears(target) ? AnimalShears.damageBonus(damage) : super.getAttackDamageBonus(target, damage, source);
	}

	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		if (attacker instanceof ServerPlayer player) {
			animals.hit(new ToolUse(player.level(), player, stack, InteractionHand.MAIN_HAND), target);
		}
	}
}
