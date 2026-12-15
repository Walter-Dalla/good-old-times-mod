package com.goodoldtimes.gametest;

import java.lang.reflect.Field;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;

import com.goodoldtimes.redpower.RedPowerTools;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** In-world checks of the RedPower 2 gem tools, sickles and athame. */
public class RedPowerToolsGameTests {
	/** Where the target stands. */
	private static final BlockPos CENTER = new BlockPos(3, 1, 3);

	/** A gem pickaxe has iron's level at the diamond's speed: diamond ore drops, obsidian does not. */
	@GameTest
	public void gemPickaxeMinesDiamondOreButNotObsidian(GameTestHelper helper) {
		for (RedPowerTools.GemTools tools : RedPowerTools.gemTools()) {
			ItemStack pickaxe = new ItemStack(tools.pickaxe());
			check(helper, pickaxe.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()), pickaxe + " does not harvest diamond ore");
			check(helper, !pickaxe.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), pickaxe + " harvests obsidian");
			float speed = pickaxe.getDestroySpeed(Blocks.STONE.defaultBlockState());
			check(helper, speed == 8.0F, pickaxe + " digs stone at " + speed);
		}
		helper.succeed();
	}

	/** At full attack strength the swords take 7 from an iron golem (no armour), and the other tools 2, 3, 1 and 1. */
	@GameTest
	public void gemSwordHitsSeven(GameTestHelper helper) {
		for (RedPowerTools.GemTools tools : RedPowerTools.gemTools()) {
			assertHit(helper, new ItemStack(tools.sword()), golem(helper), 7.0F);
			assertHit(helper, new ItemStack(tools.pickaxe()), golem(helper), 2.0F);
			assertHit(helper, new ItemStack(tools.axe()), golem(helper), 3.0F);
			assertHit(helper, new ItemStack(tools.shovel()), golem(helper), 1.0F);
			assertHit(helper, new ItemStack(tools.hoe()), golem(helper), 1.0F);
		}
		helper.succeed();
	}

	@GameTest
	public void gemPickaxeHasFiveHundredUses(GameTestHelper helper) {
		for (RedPowerTools.GemTools tools : RedPowerTools.gemTools()) {
			for (Item item : tools.items()) {
				int uses = new ItemStack(item).getMaxDamage();
				check(helper, uses == 500, item + " has " + uses + " uses");
			}
		}
		helper.succeed();
	}

	private static LivingEntity golem(GameTestHelper helper) {
		return helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, CENTER);
	}

	/** A player who holds {@code weapon} hits {@code target} once, at full attack strength, and it loses {@code expected}; then it is gone. */
	private static void assertHit(GameTestHelper helper, ItemStack weapon, LivingEntity target, float expected) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		// A mock player never ticks: the attributes of the held item and the attack strength are set by hand.
		Multimap<Holder<Attribute>, AttributeModifier> modifiers = HashMultimap.create();
		weapon.forEachModifier(EquipmentSlot.MAINHAND, modifiers::put);
		player.getAttributes().addTransientAttributeModifiers(modifiers);
		player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
		try {
			Field ticker = LivingEntity.class.getDeclaredField("attackStrengthTicker");
			ticker.setAccessible(true);
			ticker.setInt(player, 100);
		} catch (ReflectiveOperationException e) {
			throw helper.assertionException(Component.literal("attack strength: " + e));
		}
		float before = target.getHealth();
		player.attack(target);
		float lost = before - target.getHealth();
		target.discard();
		check(helper, Math.abs(lost - expected) < 0.001F, weapon + " took " + lost + " from " + target.getType() + ", not " + expected);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
