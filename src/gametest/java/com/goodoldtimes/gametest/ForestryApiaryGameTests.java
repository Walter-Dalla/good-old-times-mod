package com.goodoldtimes.gametest;

import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.forestry.ApiaryBlockEntity;
import com.goodoldtimes.forestry.ApiaryBlockEntity.TestPlace;
import com.goodoldtimes.forestry.ApiaryMenu;
import com.goodoldtimes.forestry.BeeData;
import com.goodoldtimes.forestry.ForestryBeeProducts;
import com.goodoldtimes.forestry.ForestryBees;
import com.goodoldtimes.forestry.ForestryError;
import com.goodoldtimes.forestry.apiculture.ApiaryRule;
import com.goodoldtimes.forestry.apiculture.BeeRule;
import com.goodoldtimes.forestry.apiculture.BeeTables;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Humidity;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;
import com.goodoldtimes.forestry.apiculture.Genome;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * In-world checks of the apiary. The climate, the biome and the flowers are those the test gives it. The test
 * level is an overworld, so the answers of the Nether and of the End are asked by their dimension key.
 */
public class ForestryApiaryGameTests {
	/** From every face: a queen or a princess only in the first slot, a drone only in the second, while empty; products come out. */
	@GameTest
	public void apiaryTakesBeesOnlyInTheirSlots(GameTestHelper helper) {
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		Genome forest = Genome.template("forest");
		ItemStack drone = ForestryBeeKit.bee(ForestryBees.DRONE, forest);
		for (Direction side : Direction.values()) {
			Storage<ItemVariant> storage = Objects.requireNonNull(ItemStorage.SIDED.find(helper.getLevel(), apiary.getBlockPos(), side));
			for (Item kind : List.of(ForestryBees.PRINCESS, ForestryBees.QUEEN)) {
				apiary.clearContent();
				ItemStack bee = ForestryBeeKit.bee(kind, forest);
				ForestryBeeKit.check(helper, insert(storage, bee, 2) == 1, "one " + kind + " goes in on " + side);
				ForestryBeeKit.checkSlot(helper, apiary, ApiaryRule.QUEEN_SLOT, kind, 1);
				ForestryBeeKit.check(helper, insert(storage, bee, 1) == 0, "a second " + kind + " went in on " + side);
				ForestryBeeKit.check(helper, insert(storage, drone, 2) == 1, "one drone goes in on " + side);
				ForestryBeeKit.checkSlot(helper, apiary, ApiaryRule.DRONE_SLOT, ForestryBees.DRONE, 1);
				ForestryBeeKit.check(helper, extract(storage, bee) == 0 && extract(storage, drone) == 0, "a bee at work came out on " + side);
			}
			apiary.clearContent();
			ItemStack comb = new ItemStack(ForestryBeeProducts.HONEY_COMB, 3);
			ForestryBeeKit.check(helper, insert(storage, comb, 1) == 0, "took a comb on " + side);
			ForestryBeeKit.check(helper, insert(storage, new ItemStack(ForestryBees.QUEEN), 1) == 0, "took a queen item with no bee on " + side);
			apiary.setItem(ApiaryRule.PRODUCT_SLOT, comb.copy());
			apiary.setItem(ApiaryRule.SLOTS - 1, drone.copy());
			ForestryBeeKit.check(helper, extract(storage, comb) == 3 && extract(storage, drone) == 1, "the products stay on " + side);
		}
		ForestryBeeKit.check(helper, BuildCraftEnergy.MJ.find(helper.getLevel(), apiary.getBlockPos(), null) == null, "it takes MJ");
		helper.succeed();
	}

	private static long insert(Storage<ItemVariant> storage, ItemStack stack, int count) {
		try (Transaction transaction = Transaction.openOuter()) {
			long moved = storage.insert(ItemVariant.of(stack), count, transaction);
			transaction.commit();
			return moved;
		}
	}

	private static long extract(Storage<ItemVariant> storage, ItemStack stack) {
		try (Transaction transaction = Transaction.openOuter()) {
			long moved = storage.extract(ItemVariant.of(stack), 64, transaction);
			transaction.commit();
			return moved;
		}
	}

	/** Modest and cultivated bees have sinister young, 40 times in 100, only where the 1.2.5 Nether biome is. */
	@GameTest
	public void biomeBoundMutationNeedsItsBiome(GameTestHelper helper) {
		ForestryBeeKit.check(helper, broodsWithSinister(helper, Set.of("hell")) > 0, "no sinister bee in the Nether");
		ForestryBeeKit.check(helper, broodsWithSinister(helper, Set.of("desert", "plains")) == 0, "a sinister bee out of the Nether");
		helper.succeed();
	}

	/** In how many of 200 broods there is a bee with the sinister species. */
	private static int broodsWithSinister(GameTestHelper helper, Set<String> biomes) {
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, new TestPlace(Temperature.NORMAL, Humidity.NORMAL, biomes, true));
		int found = 0;
		for (int brood = 0; brood < 200; brood++) {
			apiary.clearContent();
			apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(Genome.template("modest"), Genome.template("cultivated"), 0));
			ForestryBeeKit.ticks(helper, apiary, 1);
			boolean sinister = false;
			for (int slot = ApiaryRule.PRODUCT_SLOT; slot < ApiaryRule.SLOTS; slot++) {
				BeeData bee = apiary.getItem(slot).get(ForestryBees.BEE);
				sinister |= bee != null && bee.genome().asText().contains("sinister");
			}
			found += sinister ? 1 : 0;
		}
		apiary.clearContent();
		return found;
	}

	/** The apiary reads its biome at the placement and keeps it; without a level for it no bee works. */
	@GameTest
	public void biomeOfThePlacementIsSaved(GameTestHelper helper) {
		helper.setBiome(Biomes.DESERT);
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		ForestryBeeKit.ticks(helper, apiary, 1);
		helper.setBiome(Biomes.PLAINS);
		ApiaryBlockEntity back = ForestryBeeKit.reloaded(helper, apiary, ForestryBeeKit.MILD);
		ForestryBeeKit.ticks(helper, back, 1);
		String biome = back.saveWithoutMetadata(helper.getLevel().registryAccess()).getStringOr("Biome", "");
		ForestryBeeKit.check(helper, biome.equals("minecraft:desert"), "biome " + biome);
		back.pretend(new TestPlace(null, null, Set.of(), true));
		back.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(ForestryBeeKit.hardy("forest"), null, 20));
		ForestryBeeKit.ticks(helper, back, 1);
		ForestryBeeKit.checkStatus(helper, back, BeeRule.Status.INVALID_BIOME);
		helper.succeed();
	}

	/** What is no bee, left by hand in the two bee slots, only keeps the apiary from working: nothing uses it up. */
	@GameTest
	public void itemsLeftInTheBeeSlotsAreNotLost(GameTestHelper helper) {
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		ItemStack combs = new ItemStack(ForestryBeeProducts.HONEY_COMB, 7);
		apiary.setItem(ApiaryRule.QUEEN_SLOT, combs.copy());
		apiary.setItem(ApiaryRule.DRONE_SLOT, combs.copy());
		ForestryBeeKit.ticks(helper, apiary, ApiaryRule.CYCLE_TICKS);
		ForestryBeeKit.checkStatus(helper, apiary, BeeRule.Status.NO_QUEEN);
		ForestryBeeKit.checkSlot(helper, apiary, ApiaryRule.QUEEN_SLOT, ForestryBeeProducts.HONEY_COMB, 7);
		apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.bee(ForestryBees.PRINCESS, Genome.template("forest")));
		ForestryBeeKit.ticks(helper, apiary, ApiaryRule.BREEDING_TICKS + 1);
		ForestryBeeKit.checkStatus(helper, apiary, BeeRule.Status.NO_DRONE);
		ForestryBeeKit.checkSlot(helper, apiary, ApiaryRule.QUEEN_SLOT, ForestryBees.PRINCESS, 1);
		ForestryBeeKit.checkSlot(helper, apiary, ApiaryRule.DRONE_SLOT, ForestryBeeProducts.HONEY_COMB, 7);
		apiary.setItem(ApiaryRule.QUEEN_SLOT, combs.copy());
		helper.destroyBlock(ForestryBeeKit.APIARY);
		helper.assertItemEntityCountIs(ForestryBeeProducts.HONEY_COMB, ForestryBeeKit.APIARY, 3.0, 14);
		helper.succeed();
	}

	/** Broken, the apiary spills its slots. */
	@GameTest
	public void breakingDropsTheContents(GameTestHelper helper) {
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		apiary.setItem(ApiaryRule.DRONE_SLOT, ForestryBeeKit.bee(ForestryBees.DRONE, Genome.template("forest")));
		apiary.setItem(ApiaryRule.SLOTS - 1, new ItemStack(ForestryBeeProducts.HONEY_COMB, 5));
		helper.destroyBlock(ForestryBeeKit.APIARY);
		helper.assertItemEntityCountIs(ForestryBees.DRONE, ForestryBeeKit.APIARY, 3.0, 1);
		helper.assertItemEntityCountIs(ForestryBeeProducts.HONEY_COMB, ForestryBeeKit.APIARY, 3.0, 5);
		helper.succeed();
	}

	/** The screen's menu reads back both values of the life bar, for a princess and for a queen, and each error. */
	@GameTest
	public void apiaryMenuValuesAreReadBack(GameTestHelper helper) {
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ApiaryMenu menu = ApiaryMenu.server(0, player.getInventory(), apiary);
		checkBar(helper, menu, 0, 0);
		Genome forest = ForestryBeeKit.hardy("forest");
		apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.bee(ForestryBees.PRINCESS, forest));
		apiary.setItem(ApiaryRule.DRONE_SLOT, ForestryBeeKit.bee(ForestryBees.DRONE, forest));
		ForestryBeeKit.ticks(helper, apiary, 37);
		checkBar(helper, menu, 37, 100);
		apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(forest, null, 13));
		checkBar(helper, menu, 13, 20);
		for (BeeRule.Status status : BeeRule.Status.values()) {
			apiary.rule().restore(0, 0, status, List.of());
			ForestryBeeKit.check(helper, menu.error() == ForestryError.of(status), status + " read as " + menu.error());
		}
		ForestryBeeKit.check(helper, ApiaryMenu.client(0, player.getInventory()).slots.size() == menu.slots.size(), "the client has other slots");
		helper.succeed();
	}

	private static void checkBar(GameTestHelper helper, ApiaryMenu menu, int life, int maxLife) {
		ForestryBeeKit.check(helper, menu.life() == life && menu.maxLife() == maxLife, "life " + menu.life() + " of " + menu.maxLife());
	}

	/** By hand anything goes in any slot, the products' too, and a shift-click fills them in order. */
	@GameTest
	public void handPutsAnythingInAnySlot(GameTestHelper helper) {
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ApiaryMenu menu = ApiaryMenu.server(0, player.getInventory(), apiary);
		for (int slot = 0; slot < ApiaryRule.SLOTS; slot++) {
			ForestryBeeKit.check(helper, menu.getSlot(slot).mayPlace(new ItemStack(Items.COBBLESTONE)), "slot " + slot + " refuses");
		}
		// the first hotbar slot comes after the eleven of the apiary and the 27 of the inventory
		int hotbar = ApiaryRule.SLOTS + 27;
		for (Item kind : List.of(ForestryBees.PRINCESS, ForestryBees.DRONE)) {
			player.getInventory().setItem(0, ForestryBeeKit.bee(kind, Genome.template("forest")));
			menu.quickMoveStack(player, hotbar);
		}
		ForestryBeeKit.checkSlot(helper, apiary, ApiaryRule.QUEEN_SLOT, ForestryBees.PRINCESS, 1);
		ForestryBeeKit.checkSlot(helper, apiary, ApiaryRule.DRONE_SLOT, ForestryBees.DRONE, 1);
		helper.succeed();
	}

	/** The clients draw bees of the queen's colour while she works and has flowers. */
	@GameTest
	public void clientsGetTheBeesOfAWorkingApiary(GameTestHelper helper) {
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		checkSwarm(helper, apiary, null);
		apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(ForestryBeeKit.hardy("forest"), null, 20));
		ForestryBeeKit.ticks(helper, apiary, 1);
		checkSwarm(helper, apiary, new ApiaryBlockEntity.Swarm(BeeTables.SPECIES.get("forest").primaryColour(), List.of("none")));
		apiary.rule().restore(0, 0, BeeRule.Status.NO_FLOWER, List.of());
		ForestryBeeKit.ticks(helper, apiary, 1);
		checkSwarm(helper, apiary, null);
		helper.succeed();
	}

	/** What a client reads out of the update tag. */
	private static void checkSwarm(GameTestHelper helper, ApiaryBlockEntity apiary, ApiaryBlockEntity.Swarm expected) {
		RegistryAccess registries = helper.getLevel().registryAccess();
		ApiaryBlockEntity client = new ApiaryBlockEntity(apiary.getBlockPos(), apiary.getBlockState());
		client.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, apiary.getUpdateTag(registries)));
		ForestryBeeKit.check(helper, Objects.equals(client.swarm(), expected), "the clients draw " + client.swarm());
	}
}
