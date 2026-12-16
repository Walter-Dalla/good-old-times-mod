package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import com.goodoldtimes.redpower.AlloyFurnaceBlock;
import com.goodoldtimes.redpower.AlloyFurnaceBlockEntity;
import com.goodoldtimes.redpower.AlloyFurnaceMenu;
import com.goodoldtimes.redpower.AlloyRecipe;
import com.goodoldtimes.redpower.RedPowerAlloy;
import com.goodoldtimes.redpower.RedPowerMaterials;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;

import io.netty.buffer.Unpooled;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * In-world checks of the RedPower 2 alloy furnace, with the recipes of this test pack
 * ({@code recipe/alloy/}): 2 cobblestone + 1 dirt to 3 gravel, a fishing rod to 2 string, and two
 * recipes of amethyst shards that match together.
 */
public class RedPowerAlloyGameTests {
	private static final BlockPos FURNACE = new BlockPos(3, 3, 3);
	private static final int FUEL = AlloyFurnaceBlockEntity.FUEL_SLOT;
	private static final int OUTPUT = AlloyFurnaceBlockEntity.OUTPUT_SLOT;
	private static final int COAL_TICKS = 1600;
	private static final int LAVA_TICKS = 20000;
	/** Two moves of a hopper, with room to spare. */
	private static final int HOPPER_TICKS = 20;
	/**
	 * The recipes whose smallest input another recipe takes too, as {@code <recipe> also <other>}. The two of
	 * amethyst shards are of this test pack and overlap on purpose, for {@link #lowestIdWinsWhenTwoMatch}.
	 */
	private static final Set<String> INTENDED_OVERLAPS = Set.of(
			"good-old-times-gametest:alloy/shard_a also good-old-times-gametest:alloy/shard_b");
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

	/**
	 * The smallest inputs of each recipe serve no other recipe: every ingredient in its count, with each item
	 * it accepts in turn while the others keep their first. It does not cover an input that holds the
	 * ingredients of two recipes at once, such as iron and copper with redstone: that one is
	 * {@link #ironWinsOverCopperForRedAlloy}.
	 */
	@GameTest
	public void noTwoAlloyRecipesMatchTheSameInput(GameTestHelper helper) {
		Set<String> overlaps = new TreeSet<>();
		for (RecipeHolder<AlloyRecipe> recipe : helper.getLevel().recipeAccess().getAllOfType(AlloyRecipe.TYPE)) {
			for (AlloyRecipe.Input smallest : smallestInputs(recipe.value())) {
				helper.assertTrue(recipe.value().matches(smallest, helper.getLevel()), id(recipe) + " refuses its own input " + smallest);
				for (RecipeHolder<AlloyRecipe> other : helper.getLevel().recipeAccess().getAllOfType(AlloyRecipe.TYPE)) {
					if (!other.id().equals(recipe.id()) && other.value().matches(smallest, helper.getLevel())) {
						overlaps.add(id(recipe) + " also " + id(other));
					}
				}
			}
		}
		helper.assertValueEqual(INTENDED_OVERLAPS, overlaps, "recipes that take the input of another");
		helper.succeed();
	}

	/**
	 * Inputs split over three slots and one coal: the gravel comes with the 200th tick of fire, not with
	 * the 199th, and the block is lit meanwhile. The coal's counter tells how many ticks the furnace ran:
	 * the tick that takes it is the first and does not count it down.
	 */
	@GameTest(maxTicks = 240)
	public void furnaceSmeltsAfterTwoHundredTicks(GameTestHelper helper) {
		AlloyFurnaceBlockEntity furnace = furnace(helper, Direction.NORTH);
		helper.assertValueEqual(0, helper.getBlockState(FURNACE).getLightEmission(), "light of the unlit block");
		furnace.setItem(1, new ItemStack(Items.COBBLESTONE));
		furnace.setItem(4, new ItemStack(Items.DIRT));
		furnace.setItem(8, new ItemStack(Items.COBBLESTONE));
		furnace.setItem(FUEL, new ItemStack(Items.COAL));
		long[] firstSeen = {-1, 0};
		helper.onEachTick(() -> {
			int burnTime = furnace.rule().burnTime();
			if (burnTime == 0) {
				return;
			}
			int ticks = COAL_TICKS - burnTime + 1;
			if (firstSeen[0] < 0) {
				firstSeen[0] = helper.getTick();
				firstSeen[1] = ticks;
			}
			helper.assertValueEqual(helper.getTick() - firstSeen[0], ticks - firstSeen[1], "ticks run since the fire was seen");
			helper.assertBlockProperty(FURNACE, AlloyFurnaceBlock.LIT, true);
			helper.assertValueEqual(13, helper.getBlockState(FURNACE).getLightEmission(), "light of the lit block");
			ItemStack output = furnace.getItem(OUTPUT);
			if (ticks < 200) {
				helper.assertTrue(output.isEmpty(), "tick " + ticks + " already gave " + output);
				return;
			}
			helper.assertValueEqual(200, ticks, "tick of the first look at the output");
			helper.assertTrue(output.is(Items.GRAVEL) && output.getCount() == 3, "the output is " + output);
			for (int slot = 0; slot < OUTPUT; slot++) {
				helper.assertTrue(furnace.getItem(slot).isEmpty(), "slot " + slot + " keeps " + furnace.getItem(slot));
			}
			helper.succeed();
		});
	}

	@GameTest
	public void fuelStaysWithoutAMatch(GameTestHelper helper) {
		AlloyFurnaceBlockEntity furnace = furnace(helper, Direction.NORTH);
		furnace.setItem(0, new ItemStack(Items.COBBLESTONE, 64));
		furnace.setItem(FUEL, new ItemStack(Items.COAL, 2));
		helper.runAfterDelay(10, () -> {
			assertIdle(helper, furnace, 2);
			helper.succeed();
		});
	}

	/** With 62 gravel the three new ones do not fit; with 61 they do. */
	@GameTest(maxTicks = 40)
	public void fuelStaysWhenTheOutputIsFull(GameTestHelper helper) {
		AlloyFurnaceBlockEntity furnace = furnace(helper, Direction.NORTH);
		fillInputs(furnace);
		furnace.setItem(OUTPUT, new ItemStack(Items.GRAVEL, 62));
		furnace.setItem(FUEL, new ItemStack(Items.COAL, 2));
		helper.runAfterDelay(10, () -> {
			assertIdle(helper, furnace, 2);
			furnace.setItem(OUTPUT, new ItemStack(Items.GRAVEL, 61));
			helper.runAfterDelay(5, () -> {
				helper.assertValueEqual(1, furnace.getItem(FUEL).getCount(), "coal left once the result fits");
				helper.assertBlockProperty(FURNACE, AlloyFurnaceBlock.LIT, true);
				helper.succeed();
			});
		});
	}

	/** Without the dirt the progress goes back to 0 at once, while the fire burns on. */
	@GameTest(maxTicks = 40)
	public void progressIsLostWhenTheInputLeaves(GameTestHelper helper) {
		AlloyFurnaceBlockEntity furnace = burning(helper);
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(furnace.rule().cookTime() >= 5, "progress " + furnace.rule().cookTime());
			furnace.setItem(1, ItemStack.EMPTY);
			helper.runAfterDelay(2, () -> {
				helper.assertValueEqual(0, furnace.rule().cookTime(), "progress without a recipe");
				helper.assertTrue(furnace.rule().burnTime() > 0, "the fire went out");
				helper.assertBlockProperty(FURNACE, AlloyFurnaceBlock.LIT, true);
				helper.succeed();
			});
		});
	}

	/**
	 * The inputs of gravel become a fishing rod halfway: the operation ends in string, and no gravel is ever
	 * made. The progress goes on, since every tick had a recipe.
	 */
	@GameTest(maxTicks = 240)
	public void alloyFurnaceFollowsAChangedInput(GameTestHelper helper) {
		AlloyFurnaceBlockEntity furnace = burning(helper);
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(furnace.rule().cookTime() >= 90, "progress " + furnace.rule().cookTime());
			furnace.setItem(0, new ItemStack(Items.FISHING_ROD));
			furnace.setItem(1, ItemStack.EMPTY);
		});
		helper.onEachTick(() -> {
			ItemStack output = furnace.getItem(OUTPUT);
			if (output.isEmpty()) {
				return;
			}
			helper.assertTrue(output.is(Items.STRING) && output.getCount() == 2, "the output is " + output);
			helper.assertTrue(furnace.getItem(0).isEmpty(), "the rod's slot keeps " + furnace.getItem(0));
			helper.succeed();
		});
	}

	/** A stack that shrinks inside its slot is a changed input too: one cobblestone is not enough. */
	@GameTest(maxTicks = 40)
	public void alloyFurnaceSeesAStackShrinkInItsSlot(GameTestHelper helper) {
		AlloyFurnaceBlockEntity furnace = burning(helper);
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(furnace.rule().cookTime() >= 5, "progress " + furnace.rule().cookTime());
			furnace.getItem(0).shrink(1);
			helper.runAfterDelay(2, () -> {
				helper.assertValueEqual(0, furnace.rule().cookTime(), "progress without a recipe");
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 40)
	public void hopperAboveFeedsInputs(GameTestHelper helper) {
		AlloyFurnaceBlockEntity furnace = furnace(helper, Direction.NORTH);
		HopperBlockEntity hopper = hopper(helper, FURNACE.above(), Direction.DOWN, new ItemStack(Items.COAL, 2));
		helper.runAfterDelay(HOPPER_TICKS, () -> {
			helper.assertTrue(hopper.isEmpty(), "the hopper keeps " + hopper.getItem(0));
			helper.assertValueEqual(2, furnace.getItem(0).getCount(), "coal in the first input");
			helper.assertTrue(furnace.getItem(FUEL).isEmpty(), "the top fed the fuel slot");
			helper.succeed();
		});
	}

	/** The side clockwise from the front takes the fuel, whichever way the front is turned. */
	@GameTest(maxTicks = 40)
	public void hopperAtTheFuelSideFeedsTheFuel(GameTestHelper helper) {
		Direction[][] sides = {
				{Direction.NORTH, Direction.EAST}, {Direction.EAST, Direction.SOUTH}, {Direction.SOUTH, Direction.WEST}, {Direction.WEST, Direction.NORTH}};
		for (Direction[] side : sides) {
			AlloyFurnaceBlockEntity turned = furnace(helper, side[0]);
			helper.assertValueEqual(List.of(FUEL), slots(turned, side[1]), "slots of " + side[1] + " with the front to " + side[0]);
			helper.assertValueEqual(List.of(OUTPUT), slots(turned, side[1].getOpposite()), "slots of the other side with the front to " + side[0]);
			helper.assertValueEqual(List.of(), slots(turned, side[0]), "slots of the front to " + side[0]);
		}
		AlloyFurnaceBlockEntity furnace = furnace(helper, Direction.NORTH);
		hopper(helper, FURNACE.east(), Direction.WEST, new ItemStack(Items.COAL, 2));
		helper.runAfterDelay(HOPPER_TICKS, () -> {
			helper.assertValueEqual(2, furnace.getItem(FUEL).getCount(), "coal in the fuel slot");
			helper.succeed();
		});
	}

	/**
	 * The counterclockwise side (west, with the front to the north) gives the output and takes nothing in.
	 * The game's hopper only pulls from the block above it, so the pull is what a pipe does: the item
	 * storage of the side.
	 */
	@GameTest(maxTicks = 40)
	public void hopperAtTheOutputSideTakesTheOutput(GameTestHelper helper) {
		AlloyFurnaceBlockEntity furnace = furnace(helper, Direction.NORTH);
		furnace.setItem(FUEL, new ItemStack(Items.COAL, 4));
		furnace.setItem(OUTPUT, new ItemStack(Items.GRAVEL, 5));
		HopperBlockEntity hopper = hopper(helper, FURNACE.west(), Direction.EAST, new ItemStack(Items.GRAVEL, 2));
		helper.runAfterDelay(HOPPER_TICKS, () -> {
			helper.assertValueEqual(2, hopper.getItem(0).getCount(), "gravel left in the hopper");
			helper.assertValueEqual(0L, pull(helper, Direction.WEST, Items.COAL), "coal pulled from the output side");
			helper.assertValueEqual(5L, pull(helper, Direction.WEST, Items.GRAVEL), "gravel pulled from the output side");
			helper.assertTrue(furnace.getItem(OUTPUT).isEmpty(), "the output keeps " + furnace.getItem(OUTPUT));
			helper.succeed();
		});
	}

	/** Neither a hopper pointing at the back nor a pull from it (or from the front) moves anything. */
	@GameTest(maxTicks = 40)
	public void hopperAtTheBackTakesNothing(GameTestHelper helper) {
		AlloyFurnaceBlockEntity furnace = furnace(helper, Direction.NORTH);
		furnace.setItem(OUTPUT, new ItemStack(Items.GRAVEL, 5));
		HopperBlockEntity hopper = hopper(helper, FURNACE.south(), Direction.NORTH, new ItemStack(Items.COAL, 2));
		helper.runAfterDelay(HOPPER_TICKS, () -> {
			helper.assertValueEqual(2, hopper.getItem(0).getCount(), "coal left in the hopper");
			helper.assertValueEqual(0L, pull(helper, Direction.SOUTH, Items.GRAVEL), "gravel pulled from the back");
			helper.assertValueEqual(0L, pull(helper, Direction.NORTH, Items.GRAVEL), "gravel pulled from the front");
			helper.assertValueEqual(5, furnace.getItem(OUTPUT).getCount(), "gravel in the output");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void hopperBelowTakesNothing(GameTestHelper helper) {
		AlloyFurnaceBlockEntity furnace = furnace(helper, Direction.NORTH);
		furnace.setItem(0, new ItemStack(Items.COBBLESTONE, 5));
		furnace.setItem(FUEL, new ItemStack(Items.BUCKET));
		furnace.setItem(OUTPUT, new ItemStack(Items.GRAVEL, 5));
		HopperBlockEntity hopper = hopper(helper, FURNACE.below(), Direction.DOWN, ItemStack.EMPTY);
		helper.runAfterDelay(HOPPER_TICKS, () -> {
			helper.assertTrue(hopper.isEmpty(), "the hopper took " + hopper.getItem(0));
			helper.assertValueEqual(5, furnace.getItem(OUTPUT).getCount(), "gravel in the output");
			helper.succeed();
		});
	}

	@GameTest
	public void countersSurviveSaveAndLoad(GameTestHelper helper) {
		AlloyFurnaceBlockEntity furnace = burning(helper);
		helper.runAfterDelay(10, () -> {
			CompoundTag tag = furnace.saveWithFullMetadata(helper.getLevel().registryAccess());
			BlockEntity loaded = BlockEntity.loadStatic(furnace.getBlockPos(), furnace.getBlockState(), tag, helper.getLevel().registryAccess());
			helper.assertTrue(loaded instanceof AlloyFurnaceBlockEntity, "loaded " + loaded);
			AlloyFurnaceBlockEntity copy = (AlloyFurnaceBlockEntity) loaded;
			helper.assertTrue(furnace.rule().cookTime() > 0 && furnace.rule().burnTime() < COAL_TICKS, "the furnace did not run");
			helper.assertValueEqual(COAL_TICKS, copy.rule().totalBurn(), "total burn");
			helper.assertValueEqual(furnace.rule().burnTime(), copy.rule().burnTime(), "burn time");
			helper.assertValueEqual(furnace.rule().cookTime(), copy.rule().cookTime(), "cook time");
			helper.assertTrue(copy.rule().active(), "the loaded furnace is not lit");
			helper.assertTrue(copy.getItem(0).is(Items.COBBLESTONE) && copy.getItem(0).getCount() == 2, "the first input is " + copy.getItem(0));
			helper.succeed();
		});
	}

	@GameTest
	public void lavaBucketLeavesABucket(GameTestHelper helper) {
		AlloyFurnaceBlockEntity furnace = furnace(helper, Direction.NORTH);
		fillInputs(furnace);
		furnace.setItem(FUEL, new ItemStack(Items.LAVA_BUCKET));
		helper.runAfterDelay(5, () -> {
			ItemStack left = furnace.getItem(FUEL);
			helper.assertTrue(left.is(Items.BUCKET) && left.getCount() == 1, "the fuel slot holds " + left);
			helper.assertValueEqual(LAVA_TICKS, furnace.rule().totalBurn(), "burn ticks of the lava");
			helper.succeed();
		});
	}

	@GameTest
	public void breakingDropsTheContents(GameTestHelper helper) {
		AlloyFurnaceBlockEntity furnace = furnace(helper, Direction.NORTH);
		furnace.setItem(0, new ItemStack(Items.COBBLESTONE, 7));
		furnace.setItem(8, new ItemStack(Items.AMETHYST_SHARD));
		furnace.setItem(FUEL, new ItemStack(Items.COAL, 5));
		furnace.setItem(OUTPUT, new ItemStack(Items.GRAVEL, 9));
		BlockPos at = helper.absolutePos(FURNACE);
		helper.getLevel().destroyBlock(at, true);
		List<ItemEntity> fallen = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(2.0));
		helper.assertValueEqual(7, count(fallen, Items.COBBLESTONE), "cobblestone dropped");
		helper.assertValueEqual(1, count(fallen, Items.AMETHYST_SHARD), "shards dropped");
		helper.assertValueEqual(5, count(fallen, Items.COAL), "coal dropped");
		helper.assertValueEqual(9, count(fallen, Items.GRAVEL), "gravel dropped");
		helper.assertValueEqual(1, count(fallen, RedPowerAlloy.ALLOY_FURNACE_ITEM), "furnaces dropped");
		helper.succeed();
	}

	/** A right click opens the menu; its counters are the furnace's, also after the trip as the shorts the game sends. */
	@GameTest
	public void menuSyncsTheThreeCounters(GameTestHelper helper) {
		AlloyFurnaceBlockEntity furnace = furnace(helper, Direction.NORTH);
		fillInputs(furnace);
		furnace.setItem(FUEL, new ItemStack(Items.LAVA_BUCKET));
		helper.runAfterDelay(10, () -> {
			ServerPlayer player = serverPlayer(helper);
			helper.useBlock(FURNACE, player);
			boolean opened = player.containerMenu instanceof AlloyFurnaceMenu;
			AlloyFurnaceMenu server = opened ? (AlloyFurnaceMenu) player.containerMenu : null;
			AlloyFurnaceMenu client = AlloyFurnaceMenu.client(1, player.getInventory());
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.assertTrue(opened, "the right click opened no alloy furnace menu");

			int burnTime = furnace.rule().burnTime();
			int cookTime = furnace.rule().cookTime();
			helper.assertTrue(burnTime > 0 && burnTime < LAVA_TICKS && cookTime > 0, "burn time " + burnTime + ", cook time " + cookTime);
			assertCounters(helper, server, burnTime, cookTime);
			client.setData(0, (short) server.totalBurn());
			client.setData(1, (short) server.burnTime());
			client.setData(2, (short) server.cookTime());
			assertCounters(helper, client, burnTime, cookTime);
			helper.succeed();
		});
	}

	/** From the player to the inputs only, even coal; from the furnace to the player; nothing by hand into the output. */
	@GameTest
	public void shiftClickFillsOnlyTheInputs(GameTestHelper helper) {
		AlloyFurnaceBlockEntity furnace = furnace(helper, Direction.NORTH);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		AlloyFurnaceMenu menu = AlloyFurnaceMenu.server(1, player.getInventory(), furnace);
		// Player slot 9 is the first of the menu's inventory slots.
		player.getInventory().setItem(9, new ItemStack(Items.COAL, 3));
		menu.quickMoveStack(player, AlloyFurnaceBlockEntity.SLOTS);
		helper.assertValueEqual(3, furnace.getItem(0).getCount(), "coal in the first input");
		helper.assertTrue(furnace.getItem(FUEL).isEmpty(), "coal went to the fuel slot");
		furnace.setItem(OUTPUT, new ItemStack(Items.GRAVEL, 4));
		menu.quickMoveStack(player, OUTPUT);
		helper.assertTrue(furnace.getItem(OUTPUT).isEmpty(), "the output keeps " + furnace.getItem(OUTPUT));
		helper.assertValueEqual(4, player.getInventory().countItem(Items.GRAVEL), "gravel of the player");
		helper.assertFalse(menu.getSlot(OUTPUT).mayPlace(new ItemStack(Items.GRAVEL)), "the output takes items by hand");
		helper.succeed();
	}

	/** Placed by a player who looks south, the front looks north. */
	@GameTest
	public void frontFacesThePlacer(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setYRot(0.0F);
		helper.setBlock(FURNACE.below(), Blocks.STONE);
		helper.placeAt(player, new ItemStack(RedPowerAlloy.ALLOY_FURNACE_ITEM), FURNACE.below(), Direction.UP);
		helper.assertBlockProperty(FURNACE, AlloyFurnaceBlock.FACING, Direction.NORTH);
		helper.succeed();
	}

	/** Four redstone and an iron ingot make one red alloy ingot and are used up; three redstone are not enough. */
	@GameTest
	public void redstoneAndIronMakeRedAlloy(GameTestHelper helper) {
		AlloyRecipe.Input input = new AlloyRecipe.Input(List.of(new ItemStack(Items.IRON_INGOT), new ItemStack(Items.REDSTONE, 4)));
		ItemStack made = result(helper, input.stacks().toArray(new ItemStack[0]));
		helper.assertTrue(made.is(RedPowerMaterials.RED_ALLOY_INGOT) && made.getCount() == 1, "iron and redstone give " + made);
		List<ItemStack> left = AlloyRecipe.find(helper.getLevel(), input).orElseThrow().value().consume(input);
		helper.assertTrue(left.stream().allMatch(ItemStack::isEmpty), "the inputs keep " + left);
		ItemStack tooFew = result(helper, new ItemStack(Items.IRON_INGOT), new ItemStack(Items.REDSTONE, 3));
		helper.assertTrue(tooFew.isEmpty(), "three redstone give " + tooFew);
		helper.succeed();
	}

	/** With both metals the iron goes and the copper stays, wherever they lie; copper alone serves too. */
	@GameTest
	public void ironWinsOverCopperForRedAlloy(GameTestHelper helper) {
		ItemStack redstone = new ItemStack(Items.REDSTONE, 4);
		AlloyRecipe.Input both = new AlloyRecipe.Input(List.of(new ItemStack(Items.COPPER_INGOT), redstone, new ItemStack(Items.IRON_INGOT)));
		List<ItemStack> left = AlloyRecipe.find(helper.getLevel(), both).orElseThrow().value().consume(both);
		helper.assertTrue(left.get(0).is(Items.COPPER_INGOT), "the copper slot keeps " + left.get(0));
		helper.assertTrue(left.get(2).isEmpty(), "the iron slot keeps " + left.get(2));
		ItemStack copper = result(helper, new ItemStack(Items.COPPER_INGOT), redstone);
		helper.assertTrue(copper.is(RedPowerMaterials.RED_ALLOY_INGOT) && copper.getCount() == 1, "copper and redstone give " + copper);
		helper.succeed();
	}

	@GameTest
	public void damagedIronSwordDoesNotMelt(GameTestHelper helper) {
		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		ItemStack whole = result(helper, sword);
		helper.assertTrue(whole.is(Items.IRON_INGOT) && whole.getCount() == 2, "a whole sword gives " + whole);
		sword.setDamageValue(1);
		helper.assertTrue(result(helper, sword).isEmpty(), "a damaged sword gives " + result(helper, sword));
		helper.succeed();
	}

	private static AlloyFurnaceBlockEntity furnace(GameTestHelper helper, Direction front) {
		helper.setBlock(FURNACE, RedPowerAlloy.ALLOY_FURNACE.defaultBlockState().setValue(AlloyFurnaceBlock.FACING, front));
		return helper.getBlockEntity(FURNACE, AlloyFurnaceBlockEntity.class);
	}

	/** A furnace with one operation of gravel and a coal. */
	private static AlloyFurnaceBlockEntity burning(GameTestHelper helper) {
		AlloyFurnaceBlockEntity furnace = furnace(helper, Direction.NORTH);
		fillInputs(furnace);
		furnace.setItem(FUEL, new ItemStack(Items.COAL));
		return furnace;
	}

	private static void fillInputs(AlloyFurnaceBlockEntity furnace) {
		furnace.setItem(0, new ItemStack(Items.COBBLESTONE, 2));
		furnace.setItem(1, new ItemStack(Items.DIRT));
	}

	private static void assertIdle(GameTestHelper helper, AlloyFurnaceBlockEntity furnace, int coal) {
		helper.assertValueEqual(coal, furnace.getItem(FUEL).getCount(), "coal in the fuel slot");
		helper.assertValueEqual(0, furnace.rule().burnTime(), "burn time");
		helper.assertBlockProperty(FURNACE, AlloyFurnaceBlock.LIT, false);
	}

	private static void assertCounters(GameTestHelper helper, AlloyFurnaceMenu menu, int burnTime, int cookTime) {
		helper.assertValueEqual(LAVA_TICKS, menu.totalBurn(), "total burn of the menu");
		helper.assertValueEqual(burnTime, menu.burnTime(), "burn time of the menu");
		helper.assertValueEqual(cookTime, menu.cookTime(), "cook time of the menu");
	}

	private static HopperBlockEntity hopper(GameTestHelper helper, BlockPos pos, Direction spout, ItemStack stack) {
		helper.setBlock(pos, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, spout));
		HopperBlockEntity hopper = helper.getBlockEntity(pos, HopperBlockEntity.class);
		hopper.setItem(0, stack);
		return hopper;
	}

	private static List<Integer> slots(AlloyFurnaceBlockEntity furnace, Direction side) {
		return Arrays.stream(furnace.getSlotsForFace(side)).boxed().toList();
	}

	/** Takes all the {@code item} that {@code side} of the furnace gives to a pipe; returns how many. */
	private static long pull(GameTestHelper helper, Direction side, Item item) {
		Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(FURNACE), side);
		if (storage == null) {
			return 0;
		}
		try (Transaction transaction = Transaction.openOuter()) {
			long pulled = storage.extract(ItemVariant.of(item), 64, transaction);
			transaction.commit();
			return pulled;
		}
	}

	private static int count(List<ItemEntity> entities, Item item) {
		return entities.stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	@SuppressWarnings("removal")
	private static ServerPlayer serverPlayer(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		return player;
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

	/** One input per item of each ingredient of {@code recipe}, the other ingredients at their first item. */
	private static List<AlloyRecipe.Input> smallestInputs(AlloyRecipe recipe) {
		List<List<ItemStack>> choices = recipe.ingredients().stream()
				.map(part -> part.ingredient().items().map(item -> new ItemStack(item, part.count())).toList()).toList();
		List<AlloyRecipe.Input> inputs = new ArrayList<>();
		for (int varied = 0; varied < choices.size(); varied++) {
			for (ItemStack choice : choices.get(varied)) {
				List<ItemStack> stacks = new ArrayList<>(choices.stream().map(List::getFirst).toList());
				stacks.set(varied, choice);
				inputs.add(new AlloyRecipe.Input(stacks));
			}
		}
		return inputs;
	}

	private static String id(RecipeHolder<AlloyRecipe> recipe) {
		return recipe.id().identifier().toString();
	}

	/** What the furnace's recipe choice makes of {@code stacks}; empty when no recipe matches. */
	private static ItemStack result(GameTestHelper helper, ItemStack... stacks) {
		AlloyRecipe.Input input = new AlloyRecipe.Input(List.of(stacks));
		return AlloyRecipe.find(helper.getLevel(), input).map(holder -> holder.value().assemble(input)).orElse(ItemStack.EMPTY);
	}
}
