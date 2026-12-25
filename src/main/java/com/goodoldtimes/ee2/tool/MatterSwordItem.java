package com.goodoldtimes.ee2.tool;

import java.util.List;
import java.util.Optional;

import com.goodoldtimes.ee2.power.FuelMeter;
import com.goodoldtimes.ee2.power.FuelMeter.Paid;
import com.goodoldtimes.ee2.power.PowerState;
import com.goodoldtimes.ee2.power.PowerState.Mode;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The matter swords: releasing the charge strikes all around, for 16 units of fuel a level, and the use key blocks as every sword of 1.2.5 did. */
public class MatterSwordItem extends MatterToolItem {
	/** More than half a turn: a blow without a place counts as one from right behind. */
	private static final float EVERY_SIDE = 360.0F;
	/** The height of the eyes over the feet in 1.2.5, sneaking or not. */
	private static final double EYES = 1.62;

	public MatterSwordItem(Item.Properties properties, ToolSpec spec) {
		super(blocking(properties), spec);
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		return state.is(Blocks.COBWEB) ? spec.speedAt(charge(stack)) : spec.elsewhere();
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
		return state.is(Blocks.COBWEB);
	}

	/**
	 * What blocking with a sword was in 1.2.5: of a blow that armour can stop, from any side, (1 + damage) / 2 is left. It
	 * wears nothing and nothing interrupts it.
	 */
	static Item.Properties blocking(Item.Properties properties) {
		return properties.delayedComponent(DataComponents.BLOCKS_ATTACKS, registries -> new BlocksAttacks(0.0F, 0.0F,
				List.of(new BlocksAttacks.DamageReduction(EVERY_SIDE, Optional.empty(), -0.5F, 0.5F)), new BlocksAttacks.ItemDamageFunction(0.0F, 0.0F, 0.0F),
				Optional.of(registries.getOrThrow(DamageTypeTags.BYPASSES_ARMOR)), Optional.empty(), Optional.empty()));
	}

	/** A click on a block is not the sword's, charged or not: it blocks there as in the air. */
	@Override
	protected boolean answersClick(ItemStack stack, UseOnContext context) {
		return false;
	}

	/** The cobweb falls whole, besides what it gives to a sword. */
	@Override
	protected void mined(ToolUse use, BlockPos pos, BlockState state) {
		if (state.is(Blocks.COBWEB)) {
			Block.popResource(use.level, pos, new ItemStack(Blocks.COBWEB));
		}
	}

	@Override
	public void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
		ToolUse use = new ToolUse(level, player, stack, InteractionHand.MAIN_HAND);
		use.flash();
		strike(use, spec.damage());
	}

	/** Only the red one changes whom the release strikes, but both follow it. */
	@Override
	public void onExtra(ItemStack stack, ServerLevel level, ServerPlayer player) {
		if (spec.red()) {
			ToolUse.cycle(player, Mode.SWORD);
		}
	}

	/** Strikes around the player, as far as the levels paid; false when none was. The damage is that of the whole charge. */
	static boolean strike(ToolUse use, int damage) {
		int paid = payLevels(use);
		if (paid == 0) {
			return false;
		}
		use.swing();
		// A charge paid in full reaches as far as one level more.
		double reach = (paid == use.charge ? paid + 1 : paid) / 1.5 + 2.0;
		Vec3 eyes = new Vec3(use.player.getX(), use.player.getY() + EYES, use.player.getZ());
		boolean everyone = PowerState.of(use.player.getUUID()).isOn(Mode.SWORD);
		for (Entity target : use.level.getEntities(use.player, new AABB(eyes, eyes).inflate(reach), target -> isTarget(target, everyone))) {
			target.hurtServer(use.level, use.level.damageSources().playerAttack(use.player), damage + 2.0F * use.charge);
		}
		return true;
	}

	/** Pays level by level until one cannot be paid; how many were. */
	private static int payLevels(ToolUse use) {
		int levels = 0;
		while (levels < use.charge) {
			Paid level = FuelMeter.swordLevel(use.fuel(), use::buy);
			use.setFuel(level.balance());
			if (!level.paid()) {
				break;
			}
			levels++;
		}
		return levels;
	}

	private static boolean isTarget(Entity target, boolean everyone) {
		return everyone ? target instanceof Mob || target instanceof Player : target instanceof Monster;
	}
}
