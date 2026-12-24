package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.wirelessredstone.WirelessItems;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;

/** In-world checks of the crafting items of Wireless Redstone: each recipe laid in a crafting grid. */
public class WirelessItemsGameTests {
	/** Two obsidian in a column make two sticks; three stone in the shape of a bowl make the bowl. */
	@GameTest
	public void obsidianMakesTwoSticksAndStoneABowl(GameTestHelper helper) {
		checkCraft(helper, WirelessItems.OBSIDIAN_STICK, 2, 1, Items.OBSIDIAN, Items.OBSIDIAN);
		checkCraft(helper, WirelessItems.STONE_BOWL, 1, 3, Items.STONE, Items.AIR, Items.STONE, Items.AIR, Items.STONE, Items.AIR);
		helper.succeed();
	}

	/** The pearl comes out with the redstone in the corners and with the glowstone in the corners. */
	@GameTest
	public void thePearlComesFromBothPatterns(GameTestHelper helper) {
		Item r = Items.REDSTONE;
		Item g = Items.GLOWSTONE_DUST;
		checkCraft(helper, WirelessItems.RETHER_PEARL, 1, 3, r, g, r, g, Items.ENDER_PEARL, g, r, g, r);
		checkCraft(helper, WirelessItems.RETHER_PEARL, 1, 3, g, r, g, r, Items.ENDER_PEARL, r, g, r, g);
		helper.succeed();
	}

	/** A pearl over an obsidian stick or a blaze rod makes the transceivers. */
	@GameTest
	public void aPearlOverARodMakesATransceiver(GameTestHelper helper) {
		checkCraft(helper, WirelessItems.WIRELESS_TRANSCEIVER, 1, 1, WirelessItems.RETHER_PEARL, WirelessItems.OBSIDIAN_STICK);
		checkCraft(helper, WirelessItems.BLAZE_TRANSCEIVER, 1, 1, WirelessItems.RETHER_PEARL, Items.BLAZE_ROD);
		helper.succeed();
	}

	/** A transceiver over a stone bowl makes its dish. */
	@GameTest
	public void aTransceiverOverABowlMakesItsDish(GameTestHelper helper) {
		checkCraft(helper, WirelessItems.RECEIVER_DISH, 1, 1, WirelessItems.WIRELESS_TRANSCEIVER, WirelessItems.STONE_BOWL);
		checkCraft(helper, WirelessItems.BLAZE_RECEIVER_DISH, 1, 1, WirelessItems.BLAZE_TRANSCEIVER, WirelessItems.STONE_BOWL);
		helper.succeed();
	}

	/** {@code cells}, row after row in a grid {@code width} wide, craft {@code count} of {@code made}. */
	private static void checkCraft(GameTestHelper helper, Item made, int count, int width, ItemLike... cells) {
		List<ItemStack> stacks = new ArrayList<>();
		for (ItemLike cell : cells) {
			stacks.add(cell == Items.AIR ? ItemStack.EMPTY : new ItemStack(cell));
		}
		CraftingInput input = CraftingInput.of(width, cells.length / width, stacks);
		ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
		if (!result.is(made) || result.getCount() != count) {
			throw helper.assertionException(Component.literal(input.items() + " give " + result + ", not " + count + " " + made));
		}
	}
}
