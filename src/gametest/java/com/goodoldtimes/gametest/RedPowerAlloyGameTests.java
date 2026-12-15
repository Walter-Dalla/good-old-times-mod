package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.redpower.AlloyRecipe;
import com.goodoldtimes.redpower.RedPowerMaterials;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;

import io.netty.buffer.Unpooled;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/**
 * In-world checks of the RedPower 2 alloy furnace, with the recipes of this test pack
 * ({@code recipe/alloy/}): 2 cobblestone + 1 dirt to 3 gravel, a fishing rod to 2 string, and two
 * recipes of amethyst shards that match together.
 */
public class RedPowerAlloyGameTests {
	private static final String BRASS = """
			{"type":"good-old-times:alloy_smelting","ingredients":[{"ingredient":"#c:ingots/tin"},
			{"ingredient":"#c:ingots/copper","count":3}],"result":{"id":"good-old-times:brass_ingot","count":4}}""";

	/** The documented form decodes, a missing count is 1, and the recipe survives its JSON and its packet form. */
	@GameTest
	public void alloyRecipeDecodes(GameTestHelper helper) {
		AlloyRecipe recipe = (AlloyRecipe) decode(helper, BRASS).getOrThrow();
		checkBrass(helper, recipe);

		JsonElement json = Recipe.DIRECT_CODEC.encodeStart(helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE), recipe)
				.getOrThrow();
		checkBrass(helper, (AlloyRecipe) decode(helper, json.toString()).getOrThrow());

		RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
		Recipe.STREAM_CODEC.encode(buffer, recipe);
		checkBrass(helper, (AlloyRecipe) Recipe.STREAM_CODEC.decode(buffer));
		helper.succeed();
	}

	/** Nine ingredients decode, ten and none do not. */
	@GameTest
	public void alloyRecipeRejectsTenIngredients(GameTestHelper helper) {
		helper.assertTrue(decode(helper, withIngredients(9)).isSuccess(), "nine ingredients were refused");
		helper.assertTrue(decode(helper, withIngredients(10)).isError(), "ten ingredients were accepted");
		helper.assertTrue(decode(helper, withIngredients(0)).isError(), "a recipe without ingredients was accepted");
		helper.succeed();
	}

	/** A count goes from 1 to 64. */
	@GameTest
	public void alloyRecipeRejectsCountZero(GameTestHelper helper) {
		helper.assertTrue(decode(helper, withCount(0)).isError(), "count 0 was accepted");
		helper.assertTrue(decode(helper, withCount(1)).isSuccess(), "count 1 was refused");
		helper.assertTrue(decode(helper, withCount(64)).isSuccess(), "count 64 was refused");
		helper.assertTrue(decode(helper, withCount(65)).isError(), "count 65 was accepted");
		helper.succeed();
	}

	@GameTest
	public void damagedToolDoesNotMelt(GameTestHelper helper) {
		ItemStack rod = new ItemStack(Items.FISHING_ROD);
		helper.assertTrue(result(helper, rod).is(Items.STRING), "a whole fishing rod gives " + result(helper, rod));
		rod.setDamageValue(1);
		helper.assertTrue(result(helper, rod).isEmpty(), "a damaged fishing rod gives " + result(helper, rod));
		helper.succeed();
	}

	/** Four shards serve both shard recipes and make the one whose id comes first; two serve only the other. */
	@GameTest
	public void lowestIdWinsWhenTwoMatch(GameTestHelper helper) {
		ItemStack four = result(helper, new ItemStack(Items.AMETHYST_SHARD, 4));
		helper.assertTrue(four.is(Items.GLASS), "four shards give " + four);
		ItemStack two = result(helper, new ItemStack(Items.AMETHYST_SHARD, 2));
		helper.assertTrue(two.is(Items.TINTED_GLASS), "two shards give " + two);
		helper.succeed();
	}

	private static void checkBrass(GameTestHelper helper, AlloyRecipe recipe) {
		helper.assertValueEqual(List.of(1, 3), recipe.ingredients().stream().map(AlloyRecipe.Part::count).toList(), "ingredient counts");
		helper.assertTrue(recipe.ingredients().get(1).ingredient().test(new ItemStack(Items.COPPER_INGOT)), "copper is not the second ingredient");
		ItemStack result = recipe.result().create();
		helper.assertTrue(result.is(RedPowerMaterials.BRASS_INGOT) && result.getCount() == 4, "the result is " + result);
	}

	private static DataResult<Recipe<?>> decode(GameTestHelper helper, String json) {
		return Recipe.DIRECT_CODEC.parse(helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE), JsonParser.parseString(json));
	}

	private static String withIngredients(int count) {
		List<String> parts = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			parts.add("{\"ingredient\":\"minecraft:dirt\"}");
		}
		return recipe(String.join(",", parts));
	}

	private static String withCount(int count) {
		return recipe("{\"ingredient\":\"minecraft:dirt\",\"count\":" + count + "}");
	}

	private static String recipe(String ingredients) {
		return "{\"type\":\"good-old-times:alloy_smelting\",\"ingredients\":[" + ingredients + "],\"result\":{\"id\":\"minecraft:gravel\"}}";
	}

	/** What the furnace's recipe choice makes of {@code stacks}; empty when no recipe matches. */
	private static ItemStack result(GameTestHelper helper, ItemStack... stacks) {
		AlloyRecipe.Input input = new AlloyRecipe.Input(List.of(stacks));
		return AlloyRecipe.find(helper.getLevel(), input).map(holder -> holder.value().assemble(input)).orElse(ItemStack.EMPTY);
	}
}
