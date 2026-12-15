package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.redpower.RedPowerOres;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** In-world checks of the RedPower 2 ores: what each drops to which pickaxe, the silver smelting, the resistance. */
public class RedPowerOresGameTests {
	private static final BlockPos ORE = new BlockPos(3, 2, 3);
	private static final int BREAKS = 20;

	/** Without Fortune, every break gives 4 or 5 nikolite. */
	@GameTest
	public void nikoliteOreDropsFourOrFive(GameTestHelper helper) {
		ServerPlayer player = survivalPlayer(helper);
		for (int i = 0; i < BREAKS; i++) {
			int count = dropped(helper, player, RedPowerOres.NIKOLITE_ORE, Items.IRON_PICKAXE, RedPowerOres.NIKOLITE);
			helper.assertTrue(count == 4 || count == 5, "break " + i + " gave " + count + " nikolite");
		}
		remove(helper, player);
		helper.succeed();
	}

	@GameTest
	public void silverOreDropsItself(GameTestHelper helper) {
		ServerPlayer player = survivalPlayer(helper);
		helper.assertValueEqual(1, dropped(helper, player, RedPowerOres.SILVER_ORE, Items.STONE_PICKAXE, RedPowerOres.SILVER_ORE_ITEM),
				"silver ore to a stone pickaxe");
		remove(helper, player);
		helper.succeed();
	}

	/** A wooden pickaxe breaks the silver ore and gets nothing. */
	@GameTest
	public void silverOreNeedsStonePickaxe(GameTestHelper helper) {
		ServerPlayer player = survivalPlayer(helper);
		List<ItemStack> drops = breakOre(helper, player, RedPowerOres.SILVER_ORE, Items.WOODEN_PICKAXE);
		helper.assertTrue(drops.isEmpty(), "a wooden pickaxe got " + drops);
		remove(helper, player);
		helper.succeed();
	}

	@GameTest
	public void rubyOreDropsOneRuby(GameTestHelper helper) {
		ServerPlayer player = survivalPlayer(helper);
		helper.assertValueEqual(1, dropped(helper, player, RedPowerOres.RUBY_ORE, Items.IRON_PICKAXE, RedPowerOres.RUBY), "rubies to an iron pickaxe");
		remove(helper, player);
		helper.succeed();
	}

	@GameTest
	public void silverOreSmeltsToSilverIngot(GameTestHelper helper) {
		SingleRecipeInput input = new SingleRecipeInput(new ItemStack(RedPowerOres.SILVER_ORE_ITEM));
		ItemStack smelted = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.SMELTING, input, helper.getLevel())
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
		helper.assertTrue(smelted.is(CoreItems.SILVER_INGOT) && smelted.getCount() == 1, "silver ore smelts to " + smelted);
		helper.succeed();
	}

	/** The silver ore resists like the game's iron ore (1.2.5 gave both 5, on the old scale). */
	@GameTest
	public void silverOreResistsLikeIronOre(GameTestHelper helper) {
		helper.assertValueEqual(Blocks.IRON_ORE.getExplosionResistance(), RedPowerOres.SILVER_ORE.getExplosionResistance(), "explosion resistance");
		helper.assertValueEqual(Blocks.IRON_ORE.defaultDestroyTime(), RedPowerOres.SILVER_ORE.defaultDestroyTime(), "hardness");
		helper.succeed();
	}

	/** How many {@code expected} a break of {@code ore} gives; fails when anything else drops. */
	private static int dropped(GameTestHelper helper, ServerPlayer player, Block ore, Item pickaxe, Item expected) {
		List<ItemStack> drops = breakOre(helper, player, ore, pickaxe);
		helper.assertTrue(drops.stream().allMatch(stack -> stack.is(expected)), "dropped " + drops);
		return drops.stream().mapToInt(ItemStack::getCount).sum();
	}

	/** Puts {@code ore} in the world, breaks it as {@code player} holding {@code pickaxe}, and takes away what fell. */
	private static List<ItemStack> breakOre(GameTestHelper helper, ServerPlayer player, Block ore, Item pickaxe) {
		helper.setBlock(ORE, ore);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(pickaxe));
		BlockPos at = helper.absolutePos(ORE);
		helper.assertTrue(player.gameMode.destroyBlock(at), "the ore did not break");
		List<ItemEntity> fallen = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(1.0));
		List<ItemStack> drops = fallen.stream().map(entity -> entity.getItem().copy()).toList();
		fallen.forEach(ItemEntity::discard);
		return drops;
	}

	@SuppressWarnings("removal")
	private static ServerPlayer survivalPlayer(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		return player;
	}

	private static void remove(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
	}
}
