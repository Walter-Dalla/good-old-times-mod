package com.goodoldtimes.gametest;

import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

import com.goodoldtimes.forestry.CarpenterRecipe;
import com.goodoldtimes.forestry.CentrifugeBlockEntity;
import com.goodoldtimes.forestry.CentrifugeRecipe;
import com.goodoldtimes.forestry.FermenterRecipe;
import com.goodoldtimes.forestry.ForestryRecipes;
import com.goodoldtimes.forestry.ForestryWorkshop;
import com.goodoldtimes.forestry.MoistenerRecipe;
import com.goodoldtimes.forestry.SqueezerRecipe;
import com.goodoldtimes.forestry.StillRecipe;
import com.goodoldtimes.forestry.factory.CarpenterRule;
import com.goodoldtimes.forestry.factory.CentrifugeRule;
import com.goodoldtimes.forestry.factory.FermenterRule;
import com.goodoldtimes.forestry.factory.MoistenerRule;
import com.goodoldtimes.forestry.factory.SqueezerRule;
import com.goodoldtimes.forestry.factory.StillRule;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;

import io.netty.buffer.Unpooled;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/**
 * In-world checks of the six recipe types of Forestry's processing machines: what their JSON takes
 * and refuses, and the finders over the recipes of this test pack ({@code recipe/forestry/}).
 */
public class ForestryRecipesGameTests {
	private static final String WATER = "minecraft:water";
	private static final String LAVA = "minecraft:lava";
	private static final BlockPos MACHINE = new BlockPos(4, 2, 4);
	/** Work steps of the test pack's centrifuge recipe without products. */
	private static final int NOTHING_STEPS = 2;

	/** The class is registered and the game runs it. */
	@GameTest
	public void shellLoads(GameTestHelper helper) {
		helper.succeed();
	}

	/** The documented form of each type decodes to the values the rules read and survives its JSON and its packet form. */
	@GameTest
	public void everyTypeDecodes(GameTestHelper helper) {
		SqueezerRecipe squeezer = (SqueezerRecipe) roundTrip(helper, squeezer(1, 40));
		SqueezerRule.Recipe squeezerRule = squeezer.toRule("id");
		helper.assertValueEqual("id", squeezerRule.id(), "squeezer id");
		helper.assertValueEqual(10, squeezerRule.time(), "squeezer time");
		helper.assertValueEqual(1, squeezerRule.ingredients().getFirst().count(), "a count left out");
		helper.assertTrue(squeezerRule.ingredients().getFirst().item().test("minecraft:apple"), "the apple was refused");
		helper.assertFalse(squeezerRule.ingredients().getFirst().item().test("minecraft:dirt"), "dirt passed for an apple");
		helper.assertValueEqual(new SqueezerRule.Liquid("good-old-times:biomass", 200), squeezerRule.liquid(), "squeezer liquid");
		helper.assertValueEqual(new SqueezerRule.Remnant("good-old-times:mulch", 1), squeezerRule.remnant(), "squeezer remnant");
		helper.assertValueEqual(40, squeezerRule.chance(), "squeezer chance");

		FermenterRecipe fermenter = (FermenterRecipe) roundTrip(helper, fermenter(800, "1.5"));
		helper.assertValueEqual(new FermenterRule.Recipe(800, 1.5F, "good-old-times:biomass"), fermenter.toRule(), "fermenter recipe");
		helper.assertTrue(fermenter.ingredient().test(new ItemStack(Items.BIRCH_SAPLING)), "the tag does not take a birch sapling");

		StillRecipe still = (StillRecipe) roundTrip(helper, still(100, 10, 3));
		helper.assertValueEqual(new StillRule.Recipe("good-old-times:biomass", 10, "good-old-times:biofuel", 3, 100), still.toRule(),
				"still recipe");

		MoistenerRecipe moistener = (MoistenerRecipe) roundTrip(helper, """
				{"type":"good-old-times:forestry_moistener","ingredient":"minecraft:wheat_seeds",
				"result":{"id":"minecraft:mycelium","count":1},"time":5000}""");
		helper.assertValueEqual(new MoistenerRule.Recipe("minecraft:wheat_seeds", new MoistenerRule.Product("minecraft:mycelium", 1), 5000),
				moistener.toRule(new ItemStack(Items.WHEAT_SEEDS)), "moistener recipe");

		CarpenterRecipe carpenter = (CarpenterRecipe) roundTrip(helper, carpenter("\"fluid\":\"minecraft:water\",\"amount\":250,\"box\":\"minecraft:leather\","));
		helper.assertValueEqual(new CarpenterRule.Recipe(new CarpenterRule.Product("good-old-times:impregnated_stick", 2), 10, WATER, 250,
				"minecraft:leather"), carpenter.toRule(new ItemStack(Items.LEATHER)), "carpenter recipe");
		helper.assertValueEqual("1x2", carpenter.pattern().width() + "x" + carpenter.pattern().height(), "carpenter pattern");
		helper.assertTrue(carpenter.box().orElseThrow().test(new ItemStack(Items.LEATHER)), "the box refuses leather");

		CentrifugeRecipe centrifuge = (CentrifugeRecipe) roundTrip(helper, centrifuge(1));
		helper.assertValueEqual(new CentrifugeRule.Recipe("minecraft:dirt", 5,
				List.of(new CentrifugeRule.Chance(new CentrifugeRule.Product("minecraft:flint", 1), 100))),
				centrifuge.toRule(new ItemStack(Items.DIRT)), "centrifuge recipe");
		helper.succeed();
	}

	/** A chance goes from 0 to 100, and comes with a remnant or not at all. */
	@GameTest
	public void squeezerRejectsChanceAboveHundred(GameTestHelper helper) {
		accepts(helper, squeezer(1, 0));
		accepts(helper, squeezer(1, 100));
		refuses(helper, squeezer(1, 101));
		refuses(helper, squeezer(1, -1));
		accepts(helper, squeezer(1, 40).replace(",\"remnant\":{\"id\":\"good-old-times:mulch\",\"count\":1},\"chance\":40", ""));
		refuses(helper, squeezer(1, 40).replace(",\"chance\":40", ""));
		refuses(helper, squeezer(1, 40).replace("\"remnant\":{\"id\":\"good-old-times:mulch\",\"count\":1},", ""));
		helper.succeed();
	}

	/** Nine ingredients decode, ten and none do not. */
	@GameTest
	public void squeezerRejectsTenIngredients(GameTestHelper helper) {
		accepts(helper, squeezer(9, 40));
		refuses(helper, squeezer(10, 40));
		refuses(helper, squeezer(0, 40));
		helper.succeed();
	}

	/** Value and modifier are above 0, and the liquids are still ones. */
	@GameTest
	public void fermenterRejectsZeroValue(GameTestHelper helper) {
		accepts(helper, fermenter(1, "0.5"));
		refuses(helper, fermenter(0, "1.0"));
		refuses(helper, fermenter(800, "0.0"));
		refuses(helper, fermenter(800, "1.0").replace(WATER, "minecraft:empty"));
		refuses(helper, fermenter(800, "1.0").replace(WATER, "minecraft:flowing_water"));
		helper.succeed();
	}

	@GameTest
	public void stillRejectsZeroAmount(GameTestHelper helper) {
		accepts(helper, still(1, 1, 1));
		refuses(helper, still(0, 10, 3));
		refuses(helper, still(100, 0, 3));
		refuses(helper, still(100, 10, 0));
		helper.succeed();
	}

	/** None to nine products decode, ten do not; a chance goes from 1 to 100. */
	@GameTest
	public void centrifugeRejectsTenProducts(GameTestHelper helper) {
		accepts(helper, centrifuge(9));
		refuses(helper, centrifuge(10));
		accepts(helper, centrifuge(0));
		refuses(helper, centrifuge(1).replace("\"chance\":100", "\"chance\":0"));
		refuses(helper, centrifuge(1).replace("\"chance\":100", "\"chance\":101"));
		helper.succeed();
	}

	/** A recipe with an empty product list loads; the machine uses up one item, gives nothing and goes on with the next. */
	@GameTest
	public void centrifugeRecipeWithoutProductsConsumesTheInput(GameTestHelper helper) {
		CentrifugeRecipe decoded = (CentrifugeRecipe) roundTrip(helper, centrifuge(0));
		helper.assertTrue(decoded.products().isEmpty(), "products " + decoded.products());
		helper.assertTrue(decoded.assemble(new ForestryRecipes.MachineInput(List.of(new ItemStack(Items.DIRT)), null)).isEmpty(),
				"assembles something");
		helper.assertValueEqual(new CentrifugeRule.Recipe("minecraft:nautilus_shell", NOTHING_STEPS, List.of()),
				ForestryRecipes.centrifuge(helper.getLevel(), new ItemStack(Items.NAUTILUS_SHELL)), "the recipe of the test pack");

		CentrifugeBlockEntity machine = ForestryFarmKit.place(helper, MACHINE, ForestryWorkshop.CENTRIFUGE, CentrifugeBlockEntity.class);
		machine.setItem(CentrifugeRule.INPUT_SLOT, new ItemStack(Items.NAUTILUS_SHELL, 3));
		ForestryFarmKit.tick(helper, machine);
		for (int left = 2; left >= 1; left--) {
			helper.assertValueEqual(NOTHING_STEPS, machine.rule().productionTime(), "steps left at the start of an item");
			for (int step = 0; step < NOTHING_STEPS; step++) {
				helper.assertValueEqual(left + 1, machine.getItem(CentrifugeRule.INPUT_SLOT).getCount(), "input before the last step");
				ForestryFarmKit.step(helper, machine);
			}
			helper.assertValueEqual(left, machine.getItem(CentrifugeRule.INPUT_SLOT).getCount(), "input left");
			helper.assertTrue(machine.rule().pendingProducts().isEmpty(), "pending " + machine.rule().pendingProducts());
			for (int slot = CentrifugeRule.FIRST_OUTPUT_SLOT; slot < CentrifugeRule.SLOTS; slot++) {
				helper.assertTrue(machine.getItem(slot).isEmpty(), "output " + slot + " holds " + machine.getItem(slot));
			}
		}
		helper.succeed();
	}

	/** A liquid and a box may be left out; a fluid without its amount, or the reverse, may not. */
	@GameTest
	public void carpenterDecodesWithoutFluidAndBox(GameTestHelper helper) {
		CarpenterRecipe plain = (CarpenterRecipe) roundTrip(helper, carpenter(""));
		helper.assertValueEqual(new CarpenterRule.Recipe(new CarpenterRule.Product("good-old-times:impregnated_stick", 2), 10, null, 0, null),
				plain.toRule(new ItemStack(Items.LEATHER)), "a recipe without liquid and box");
		refuses(helper, carpenter("\"fluid\":\"minecraft:water\","));
		refuses(helper, carpenter("\"amount\":250,"));
		refuses(helper, carpenter("\"fluid\":\"minecraft:water\",\"amount\":0,"));
		helper.succeed();
	}

	/** Four shards serve both squeezer recipes and make the one whose id comes first; two serve only the other, and not split in two slots. */
	@GameTest
	public void lowestIdWinsWhenTwoMatch(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		SqueezerRule.Recipe four = ForestryRecipes.squeezer(level, List.of(ItemStack.EMPTY, shards(4)));
		helper.assertTrue(four != null, "four shards match nothing");
		helper.assertValueEqual("good-old-times-gametest:forestry/squeezer_a", four.id(), "recipe of four shards");
		SqueezerRule.Recipe two = ForestryRecipes.squeezer(level, List.of(shards(2)));
		helper.assertTrue(two != null, "two shards match nothing");
		helper.assertValueEqual("good-old-times-gametest:forestry/squeezer_b", two.id(), "recipe of two shards");
		helper.assertValueEqual(new SqueezerRule.Liquid(LAVA, 200), two.liquid(), "liquid of two shards");
		helper.assertTrue(ForestryRecipes.squeezer(level, List.of(shards(1), shards(1))) == null, "two stacks of one passed for a stack of two");
		helper.assertTrue(ForestryRecipes.squeezer(level, Collections.nCopies(9, ItemStack.EMPTY)) == null, "empty slots match a recipe");
		helper.succeed();
	}

	/**
	 * The pattern matches anywhere in the grid and mirrored, the box picks between two recipes of the
	 * same grid, and an empty or fuller grid matches nothing.
	 */
	@GameTest
	public void carpenterFinderMatchesTheGrid(GameTestHelper helper) {
		ItemStack leather = new ItemStack(Items.LEATHER);
		expectCarpenter(helper, "minecraft:glass", leather, "AS ", "A  ", "   ");
		expectCarpenter(helper, "minecraft:glass", leather, "   ", " AS", " A ");
		expectCarpenter(helper, "minecraft:glass", leather, "   ", " SA", "  A");
		expectCarpenter(helper, "minecraft:tinted_glass", ItemStack.EMPTY, "AS ", "A  ", "   ");
		expectCarpenter(helper, "minecraft:tinted_glass", new ItemStack(Items.DIRT), "AS ", "A  ", "   ");
		expectCarpenter(helper, null, leather, "AS ", "A S", "   ");
		expectCarpenter(helper, null, leather, "A  ", "AS ", "   ");
		expectCarpenter(helper, null, leather, "   ", "   ", "   ");
		helper.assertTrue(ForestryRecipes.isCarpenterFluid(helper.getLevel(), WATER), "no carpenter recipe uses water");
		helper.assertFalse(ForestryRecipes.isCarpenterFluid(helper.getLevel(), LAVA), "a carpenter recipe uses lava");
		helper.succeed();
	}

	/** The fermenter, the still, the moistener and the centrifuge find their recipe by item, by liquid or by both. */
	@GameTest
	public void theOtherFindersMatchItemAndLiquid(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		helper.assertValueEqual(new FermenterRule.Recipe(300, 1.5F, LAVA), ForestryRecipes.fermenter(level, shards(1), WATER), "fermenter");
		helper.assertTrue(ForestryRecipes.fermenter(level, shards(1), LAVA) == null, "the fermenter takes lava");
		helper.assertTrue(ForestryRecipes.fermenter(level, shards(1), null) == null, "the fermenter takes no liquid");
		helper.assertTrue(ForestryRecipes.fermenter(level, ItemStack.EMPTY, WATER) == null, "the fermenter takes no item");
		helper.assertTrue(ForestryRecipes.isFermenterResource(level, shards(1)), "the shard is no fermenter resource");
		helper.assertFalse(ForestryRecipes.isFermenterResource(level, new ItemStack(Items.FLINT)), "flint is a fermenter resource");
		helper.assertTrue(ForestryRecipes.isFermenterFluid(level, WATER), "water is no fermenter liquid");
		helper.assertFalse(ForestryRecipes.isFermenterFluid(level, LAVA), "lava is a fermenter liquid");

		helper.assertValueEqual(new StillRule.Recipe(LAVA, 4, WATER, 3, 50), ForestryRecipes.still(level, LAVA), "still");
		helper.assertTrue(ForestryRecipes.still(level, WATER) == null, "the still takes water");
		helper.assertTrue(ForestryRecipes.still(level, null) == null, "the still takes no liquid");

		helper.assertValueEqual(new MoistenerRule.Recipe("minecraft:amethyst_shard", new MoistenerRule.Product("minecraft:flint", 2), 40),
				ForestryRecipes.moistener(level, shards(3)), "moistener");
		helper.assertTrue(ForestryRecipes.moistener(level, ItemStack.EMPTY) == null, "the moistener takes no item");

		helper.assertValueEqual(new CentrifugeRule.Recipe("minecraft:amethyst_shard", 5, List.of(
				new CentrifugeRule.Chance(new CentrifugeRule.Product("minecraft:flint", 2), 100),
				new CentrifugeRule.Chance(new CentrifugeRule.Product("minecraft:string", 1), 25))),
				ForestryRecipes.centrifuge(level, shards(3)), "centrifuge");
		helper.assertTrue(ForestryRecipes.centrifuge(level, new ItemStack(Items.FLINT)) == null, "the centrifuge takes flint");
		helper.succeed();
	}

	/** {@code product} null for no recipe; in a row, {@code A} is an amethyst shard and {@code S} a string. */
	private static void expectCarpenter(GameTestHelper helper, String product, ItemStack box, String... rows) {
		List<ItemStack> grid = String.join("", rows).chars().mapToObj(c -> switch (c) {
			case 'A' -> shards(1);
			case 'S' -> new ItemStack(Items.STRING);
			default -> ItemStack.EMPTY;
		}).toList();
		CarpenterRule.Recipe found = ForestryRecipes.carpenter(helper.getLevel(), grid, box);
		String made = found == null ? null : found.product().item();
		helper.assertTrue(product == null ? made == null : product.equals(made),
				String.join("/", rows) + " with " + box + " makes " + made + ", not " + product);
	}

	private static ItemStack shards(int count) {
		return new ItemStack(Items.AMETHYST_SHARD, count);
	}

	private static String squeezer(int ingredients, int chance) {
		return "{\"type\":\"good-old-times:forestry_squeezer\",\"ingredients\":[" + repeated("{\"ingredient\":\"minecraft:apple\"}", ingredients)
				+ "],\"time\":10,\"fluid\":\"good-old-times:biomass\",\"amount\":200,\"remnant\":{\"id\":\"good-old-times:mulch\",\"count\":1},\"chance\":"
				+ chance + "}";
	}

	private static String fermenter(int value, String modifier) {
		return "{\"type\":\"good-old-times:forestry_fermenter\",\"ingredient\":\"#minecraft:saplings\",\"value\":" + value
				+ ",\"fluid\":\"minecraft:water\",\"modifier\":" + modifier + ",\"result\":\"good-old-times:biomass\"}";
	}

	private static String still(int time, int input, int output) {
		return "{\"type\":\"good-old-times:forestry_still\",\"time\":" + time + ",\"input\":{\"fluid\":\"good-old-times:biomass\",\"amount\":" + input
				+ "},\"output\":{\"fluid\":\"good-old-times:biofuel\",\"amount\":" + output + "}}";
	}

	/** @param optional the keys of the liquid and the box, each with its comma */
	private static String carpenter(String optional) {
		return "{\"type\":\"good-old-times:forestry_carpenter\",\"time\":10," + optional
				+ "\"pattern\":[\"#\",\"#\"],\"key\":{\"#\":\"#minecraft:logs\"},\"result\":{\"id\":\"good-old-times:impregnated_stick\",\"count\":2}}";
	}

	private static String centrifuge(int products) {
		return "{\"type\":\"good-old-times:forestry_centrifuge\",\"ingredient\":\"minecraft:dirt\",\"time\":5,\"products\":["
				+ repeated("{\"id\":\"minecraft:flint\",\"count\":1,\"chance\":100}", products) + "]}";
	}

	private static String repeated(String json, int times) {
		return String.join(",", IntStream.range(0, times).mapToObj(i -> json).toList());
	}

	/** The recipe of {@code json} after a trip through its own JSON, which writes the same again, and its packet form. */
	private static Recipe<?> roundTrip(GameTestHelper helper, String json) {
		JsonElement written = encode(helper, decode(helper, json).getOrThrow());
		Recipe<?> again = decode(helper, written.toString()).getOrThrow();
		helper.assertValueEqual(written, encode(helper, again), "JSON written again");
		RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
		Recipe.STREAM_CODEC.encode(buffer, again);
		return Recipe.STREAM_CODEC.decode(buffer);
	}

	private static JsonElement encode(GameTestHelper helper, Recipe<?> recipe) {
		return Recipe.DIRECT_CODEC.encodeStart(helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE), recipe).getOrThrow();
	}

	private static DataResult<Recipe<?>> decode(GameTestHelper helper, String json) {
		return Recipe.DIRECT_CODEC.parse(helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE), JsonParser.parseString(json));
	}

	private static void accepts(GameTestHelper helper, String json) {
		helper.assertTrue(decode(helper, json).isSuccess(), "refused: " + json);
	}

	private static void refuses(GameTestHelper helper, String json) {
		helper.assertTrue(decode(helper, json).isError(), "accepted: " + json);
	}
}
