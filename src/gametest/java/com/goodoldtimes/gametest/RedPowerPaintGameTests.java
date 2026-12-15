package com.goodoldtimes.gametest;

import com.goodoldtimes.redpower.CraftToolItem;
import com.goodoldtimes.redpower.RedPowerMaterials;
import com.goodoldtimes.redpower.RedPowerPaint;
import com.goodoldtimes.redpower.world.PaintRule;

import java.util.List;
import java.util.Optional;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

/** In-world checks of the RedPower 2 paint cans, paint brushes and wool card. */
public class RedPowerPaintGameTests {
	/** A new and a worn drawplate both draw wire, and each stays in its place of the grid with one use less. */
	@GameTest
	public void drawplateStaysWithOneUseLess(GameTestHelper helper) {
		for (int damage : new int[] {0, 100}) {
			Crafted copper = craft(helper, worn(RedPowerPaint.DIAMOND_DRAWPLATE, damage), new ItemStack(Items.COPPER_INGOT));
			checkStack(helper, copper.result(), RedPowerMaterials.FINE_COPPER_WIRE, 1, 0);
			checkStack(helper, copper.left().get(0), RedPowerPaint.DIAMOND_DRAWPLATE, 1, damage + 1);
			check(helper, copper.left().get(1).isEmpty(), "the ingot left " + copper.left().get(1));
			Crafted iron = craft(helper, new ItemStack(Items.IRON_INGOT), worn(RedPowerPaint.DIAMOND_DRAWPLATE, damage));
			checkStack(helper, iron.result(), RedPowerMaterials.FINE_IRON_WIRE, 1, 0);
			checkStack(helper, iron.left().get(1), RedPowerPaint.DIAMOND_DRAWPLATE, 1, damage + 1);
		}
		helper.succeed();
	}

	/** Wool of any colour gives four string, and the card stays worn by one. */
	@GameTest
	public void woolCardGivesFourString(GameTestHelper helper) {
		for (Item wool : List.of(Items.WOOL.white(), Items.WOOL.black())) {
			Crafted string = craft(helper, new ItemStack(RedPowerPaint.WOOL_CARD), new ItemStack(wool));
			checkStack(helper, string.result(), Items.STRING, 4, 0);
			checkStack(helper, string.left().get(0), RedPowerPaint.WOOL_CARD, 1, 1);
		}
		helper.succeed();
	}

	/** On its last use the tool still crafts and leaves nothing. */
	@GameTest
	public void wornDrawplateBreaksOnTheLastCraft(GameTestHelper helper) {
		Crafted wire = craft(helper, worn(RedPowerPaint.DIAMOND_DRAWPLATE, PaintRule.DRAWPLATE_USES - 1), new ItemStack(Items.IRON_INGOT));
		checkStack(helper, wire.result(), RedPowerMaterials.FINE_IRON_WIRE, 1, 0);
		check(helper, wire.left().get(0).isEmpty(), "the drawplate left " + wire.left().get(0));
		Crafted string = craft(helper, worn(RedPowerPaint.WOOL_CARD, PaintRule.WOOL_CARD_USES - 1), new ItemStack(Items.WOOL.white()));
		checkStack(helper, string.result(), Items.STRING, 4, 0);
		check(helper, string.left().get(0).isEmpty(), "the wool card left " + string.left().get(0));
		helper.succeed();
	}

	/** Two of a tool do not join in the grid, where both would also stay: that would give one for free. */
	@GameTest
	public void twoToolsDoNotJoinIntoOne(GameTestHelper helper) {
		checkDoNotJoin(helper, RedPowerPaint.DIAMOND_DRAWPLATE);
		checkDoNotJoin(helper, RedPowerPaint.WOOL_CARD);
		helper.succeed();
	}

	/** What a recipe gives, and what it leaves in each place of the grid. */
	private record Crafted(ItemStack result, List<ItemStack> left) {
	}

	private static Crafted craft(GameTestHelper helper, ItemStack... row) {
		CraftingInput input = CraftingInput.of(row.length, 1, List.of(row));
		CraftingRecipe recipe = recipe(helper, input)
				.orElseThrow(() -> helper.assertionException(Component.literal("no recipe takes " + List.of(row)))).value();
		return new Crafted(recipe.assemble(input), recipe.getRemainingItems(input));
	}

	private static Optional<RecipeHolder<CraftingRecipe>> recipe(GameTestHelper helper, CraftingInput input) {
		return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
	}

	private static void checkDoNotJoin(GameTestHelper helper, Item tool) {
		CraftingInput two = CraftingInput.of(2, 1, List.of(worn(tool, 10), worn(tool, 10)));
		check(helper, recipe(helper, two).isEmpty(), "two worn " + tool + " join in the grid");
	}

	private static ItemStack worn(Item tool, int damage) {
		ItemStack stack = new ItemStack(tool);
		stack.set(DataComponents.DAMAGE, damage);
		return stack;
	}

	private static void checkStack(GameTestHelper helper, ItemStack stack, Item item, int count, int damage) {
		check(helper, stack.is(item) && stack.getCount() == count && CraftToolItem.damage(stack) == damage,
				stack + " with damage " + CraftToolItem.damage(stack) + " instead of " + count + " " + item + " with damage " + damage);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
