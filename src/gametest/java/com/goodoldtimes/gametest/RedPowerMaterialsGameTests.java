package com.goodoldtimes.gametest;

import java.util.Collections;

import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.redpower.RedPowerMaterials;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;

/** In-world checks of the RedPower 2 materials: gems, ingots, nuggets and wafers. */
public class RedPowerMaterialsGameTests {
	/** Nine silver nuggets in the crafting grid make one silver ingot. */
	@GameTest
	public void nineSilverNuggetsCraftASilverIngot(GameTestHelper helper) {
		CraftingInput input = CraftingInput.of(3, 3, Collections.nCopies(9, new ItemStack(RedPowerMaterials.SILVER_NUGGET)));
		ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
		if (!result.is(CoreItems.SILVER_INGOT) || result.getCount() != 1) {
			throw helper.assertionException(Component.literal("the nuggets give " + result));
		}
		helper.succeed();
	}
}
