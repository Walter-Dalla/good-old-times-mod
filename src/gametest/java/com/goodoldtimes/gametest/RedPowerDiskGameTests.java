package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.redpower.RedPowerMaterials;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;

/** The disk drive of the computer and its disks. */
public final class RedPowerDiskGameTests {
	/** The coil and the motor come out of their grids, one at a time. */
	@GameTest
	public void coilAndMotorAreCrafted(GameTestHelper helper) {
		Item wire = RedPowerMaterials.FINE_COPPER_WIRE;
		Item bars = Items.IRON_BARS;
		Item iron = Items.IRON_INGOT;
		Item coil = RedPowerMaterials.COPPER_COIL;
		isCrafted(helper, coil, wire, bars, wire, bars, iron, bars, wire, bars, wire);
		isCrafted(helper, RedPowerMaterials.BLULECTRIC_MOTOR, iron, coil, iron, iron, coil, iron, iron, RedPowerMaterials.BLUE_ALLOY_INGOT, iron);
		helper.succeed();
	}

	private static void isCrafted(GameTestHelper helper, Item expected, Item... grid) {
		ItemStack result = crafted(helper, CraftingInput.of(3, 3, List.of(grid).stream().map(ItemStack::new).toList()));
		helper.assertTrue(result.is(expected) && result.getCount() == 1, "the grid of " + expected + " gives " + result);
	}

	private static ItemStack crafted(GameTestHelper helper, CraftingInput input) {
		return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
	}
}
