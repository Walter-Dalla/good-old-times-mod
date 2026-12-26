package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.redpower.RedPowerDisks;
import com.goodoldtimes.redpower.RedPowerMaterials;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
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

	/** The label takes the place of the item's name, an empty one too. */
	@GameTest
	public void diskShowsItsLabel(GameTestHelper helper) {
		for (Item disk : List.of(RedPowerDisks.FLOPPY_DISK, RedPowerDisks.FORTH_BOOT_DISK)) {
			ItemStack stack = new ItemStack(disk);
			helper.assertValueEqual(stack.getHoverName(), Component.translatable(disk.getDescriptionId()), "name without a label");
			stack.set(RedPowerDisks.LABEL, "Notes 1");
			helper.assertValueEqual(stack.getHoverName().getString(), "Notes 1", "name with a label");
			stack.set(RedPowerDisks.LABEL, "");
			helper.assertValueEqual(stack.getHoverName().getString(), "", "name with an empty label");
		}
		helper.succeed();
	}

	/** Each disk is alone in its slot, blank ones too. */
	@GameTest
	public void disksDoNotStack(GameTestHelper helper) {
		helper.assertValueEqual(new ItemStack(RedPowerDisks.FLOPPY_DISK).getMaxStackSize(), 1, "blank disks in a stack");
		helper.assertValueEqual(new ItemStack(RedPowerDisks.FORTH_BOOT_DISK).getMaxStackSize(), 1, "system disks in a stack");
		helper.succeed();
	}

	/** A blank disk is planks around an iron ingot; a used one with redstone makes a system disk with nothing of the old one. */
	@GameTest
	public void disksAreCrafted(GameTestHelper helper) {
		Item plank = Items.OAK_PLANKS;
		isCrafted(helper, RedPowerDisks.FLOPPY_DISK, plank, plank, plank, plank, Items.AIR, plank, plank, Items.IRON_INGOT, plank);
		ItemStack used = new ItemStack(RedPowerDisks.FLOPPY_DISK);
		used.set(RedPowerDisks.LABEL, "Notes 1");
		used.set(RedPowerDisks.SERIAL, "0123456789abcdef");
		ItemStack system = crafted(helper, CraftingInput.of(2, 1, List.of(used, new ItemStack(Items.REDSTONE))));
		helper.assertTrue(ItemStack.matches(system, new ItemStack(RedPowerDisks.FORTH_BOOT_DISK)), "a used disk and redstone give " + system);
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
