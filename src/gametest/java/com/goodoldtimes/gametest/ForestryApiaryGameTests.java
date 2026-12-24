package com.goodoldtimes.gametest;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.forestry.ApiaryBlockEntity;
import com.goodoldtimes.forestry.ApiaryBlockEntity.TestPlace;
import com.goodoldtimes.forestry.ApiaryMenu;
import com.goodoldtimes.forestry.BeeData;
import com.goodoldtimes.forestry.BeeTracker;
import com.goodoldtimes.forestry.ForestryBeeProducts;
import com.goodoldtimes.forestry.ForestryBees;
import com.goodoldtimes.forestry.ForestryError;
import com.goodoldtimes.forestry.apiculture.ApiaryRule;
import com.goodoldtimes.forestry.apiculture.BeeRule;
import com.goodoldtimes.forestry.apiculture.BeeTables;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Humidity;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;
import com.goodoldtimes.forestry.apiculture.Genome;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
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

	/** Placed in a desert that then becomes plains, a glacial queen still works as in the desert: her water does not freeze. */
	@GameTest
	public void effectsUseTheBiomeOfThePlacement(GameTestHelper helper) {
		helper.setBiome(Biomes.DESERT);
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, null);
		ForestryBeeKit.ticks(helper, apiary, 1);
		helper.setBiome(Biomes.PLAINS);
		BlockPos pool = ForestryBeeKit.APIARY.above();
		BlockPos.betweenClosed(pool.offset(-1, 0, -1), pool.offset(1, 0, 1)).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
		helper.setBlock(pool, Blocks.WATER);
		Genome glacial = ForestryBeeKit.with(ForestryBeeKit.hardy("modest"), Gene.EFFECT, "effect_glacial");
		apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(glacial, null, 20));
		// ten spots in each interval of 200 ticks: in plains the water would be all but sure to freeze
		ForestryBeeKit.ticks(helper, apiary, 200 * 500);
		ForestryBeeKit.checkStatus(helper, apiary, BeeRule.Status.NO_FLOWER);
		helper.assertBlockPresent(Blocks.WATER, pool);
		helper.setBlock(pool, Blocks.STONE);
		apiary.clearContent();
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

	/** The screen's menu reads back both values of the bar, for a princess and for a queen, and each error. */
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

	private static void checkBar(GameTestHelper helper, ApiaryMenu menu, int value, int full) {
		ForestryBeeKit.check(helper, menu.barValue() == value && menu.barFull() == full, "bar " + menu.barValue() + " of " + menu.barFull());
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

	/** A bee that lives in no cave works with nothing above her; with a stone two blocks up she has no sky. */
	@GameTest(skyAccess = true, maxTicks = 4 * ForestryBeeKit.LIGHT_TICKS)
	public void overworldApiaryUnderOpenSkyWorks(GameTestHelper helper) {
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		Genome forest = ForestryBeeKit.with(ForestryBeeKit.hardy("forest"), Gene.CAVE_DWELLING, "bool_false");
		apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(forest, null, 20));
		helper.runAfterDelay(ForestryBeeKit.LIGHT_TICKS, () -> {
			ForestryBeeKit.ticks(helper, apiary, 1);
			ForestryBeeKit.checkStatus(helper, apiary, BeeRule.Status.OK);
			helper.setBlock(ForestryBeeKit.APIARY.above(2), Blocks.STONE);
			helper.runAfterDelay(ForestryBeeKit.LIGHT_TICKS, () -> {
				ForestryBeeKit.ticks(helper, apiary, 1);
				ForestryBeeKit.checkStatus(helper, apiary, BeeRule.Status.NO_SKY);
				helper.succeed();
			});
		});
	}

	/** In the End it is always day and only the light of blocks counts, so the bee asks for a torch; it never rains. */
	@GameTest(skyAccess = true, maxTicks = 4 * ForestryBeeKit.LIGHT_TICKS)
	public void endBeeWorksWithATorchAndNotWithout(GameTestHelper helper) {
		ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		helper.runAfterDelay(ForestryBeeKit.LIGHT_TICKS, () -> {
			inAStorm(helper, () -> {
				checkWorking(helper, "ended", Level.END, BeeRule.Status.NOT_LUCID);
				checkWorking(helper, "ended", Level.OVERWORLD, BeeRule.Status.IS_RAINING);
			});
			helper.setBlock(ForestryBeeKit.APIARY.above(), Blocks.TORCH);
			helper.runAfterDelay(ForestryBeeKit.LIGHT_TICKS, () -> {
				inAStorm(helper, () -> checkWorking(helper, "ended", Level.END, BeeRule.Status.OK));
				helper.succeed();
			});
		});
	}

	/** In the Nether the sky is open under any ceiling, it is always night and it never rains. */
	@GameTest(skyAccess = true, maxTicks = 2 * ForestryBeeKit.LIGHT_TICKS)
	public void netherBeeWorksUnderTheCeiling(GameTestHelper helper) {
		ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		helper.setBlock(ForestryBeeKit.APIARY.above(2), Blocks.STONE);
		helper.runAfterDelay(ForestryBeeKit.LIGHT_TICKS, () -> {
			checkWorking(helper, "sinister", Level.OVERWORLD, BeeRule.Status.NO_SKY);
			checkWorking(helper, "ended", Level.NETHER, BeeRule.Status.NOT_DAY);
			inAStorm(helper, () -> checkWorking(helper, "sinister", Level.NETHER, BeeRule.Status.OK));
			helper.succeed();
		});
	}

	/** Runs with rain on the level, which other tests share, and puts it back. */
	private static void inAStorm(GameTestHelper helper, Runnable checks) {
		ServerLevel level = helper.getLevel();
		float rain = level.getRainLevel(1.0F);
		level.setRainLevel(1.0F);
		try {
			checks.run();
		} finally {
			level.setRainLevel(rain);
		}
	}

	/** Whether a pure bee works at the apiary, in her own climate and with the answers of that dimension. */
	private static void checkWorking(GameTestHelper helper, String species, ResourceKey<Level> dimension, BeeRule.Status expected) {
		BeeTables.Species row = BeeTables.SPECIES.get(species);
		BeeRule.World world = ApiaryBlockEntity.worldAround(helper.getLevel(), helper.absolutePos(ForestryBeeKit.APIARY), dimension, false,
				Temperature.of(row.temperature()), Humidity.of(row.humidity()));
		BeeRule.Status status = BeeRule.working(Genome.template(species), world);
		ForestryBeeKit.check(helper, status == expected, species + " in " + dimension + ": " + status + ", not " + expected);
	}

	@GameTest
	public void princessAndDroneBecomeAQueen(GameTestHelper helper) {
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		Genome forest = Genome.template("forest");
		Genome meadows = Genome.template("meadows");
		apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.bee(ForestryBees.PRINCESS, forest));
		apiary.setItem(ApiaryRule.DRONE_SLOT, ForestryBeeKit.bee(ForestryBees.DRONE, meadows));
		BeeTracker tracker = BeeTracker.get(helper.getLevel());
		int queens = tracker.queens();
		ForestryBeeKit.ticks(helper, apiary, 99);
		ForestryBeeKit.checkSlot(helper, apiary, ApiaryRule.QUEEN_SLOT, ForestryBees.PRINCESS, 1);
		ForestryBeeKit.ticks(helper, apiary, 1);
		ForestryBeeKit.checkSlot(helper, apiary, ApiaryRule.QUEEN_SLOT, ForestryBees.QUEEN, 1);
		ForestryBeeKit.check(helper, new BeeData(forest, Optional.of(meadows), 20, false)
				.equals(apiary.getItem(ApiaryRule.QUEEN_SLOT).get(ForestryBees.BEE)), "the queen is another");
		ForestryBeeKit.check(helper, apiary.getItem(ApiaryRule.DRONE_SLOT).isEmpty(), "the drone stayed");
		ForestryBeeKit.check(helper, tracker.queens() == queens + 1, "the record has " + (tracker.queens() - queens) + " more queens");
		helper.succeed();
	}

	/** The last cycle of a queen, then her death: three drones and the princess, in the record too. */
	@GameTest
	public void queenDiesIntoPrincessAndDrones(GameTestHelper helper) {
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		Genome forest = ForestryBeeKit.hardy("forest");
		apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(forest, forest, 1));
		BeeTracker tracker = BeeTracker.get(helper.getLevel());
		int princesses = tracker.princesses();
		int drones = tracker.drones();
		ForestryBeeKit.ticks(helper, apiary, ApiaryRule.CYCLE_TICKS);
		ForestryBeeKit.checkSlot(helper, apiary, ApiaryRule.QUEEN_SLOT, ForestryBees.QUEEN, 1);
		apiary.setItem(ApiaryRule.PRODUCT_SLOT, ItemStack.EMPTY);
		ForestryBeeKit.ticks(helper, apiary, 1);
		ForestryBeeKit.check(helper, apiary.getItem(ApiaryRule.QUEEN_SLOT).isEmpty(), "the queen stayed");
		for (int slot = 2; slot <= 4; slot++) {
			ForestryBeeKit.checkSlot(helper, apiary, slot, ForestryBees.DRONE, 1);
		}
		ForestryBeeKit.checkSlot(helper, apiary, 5, ForestryBees.PRINCESS, 1);
		ForestryBeeKit.check(helper, BeeData.fresh(forest).equals(apiary.getItem(5).get(ForestryBees.BEE)), "the princess is another");
		ForestryBeeKit.check(helper, tracker.princesses() == princesses + 1 && tracker.drones() == drones + 3, "the record of the young");
		helper.succeed();
	}

	/** Ten cycles with every slot taken lose their combs; the queen ages all the same. */
	@GameTest
	public void productsWithoutRoomAreLost(GameTestHelper helper) {
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		for (int slot = ApiaryRule.PRODUCT_SLOT; slot < ApiaryRule.SLOTS; slot++) {
			apiary.setItem(slot, new ItemStack(Items.COBBLESTONE));
		}
		apiary.setItem(6, new ItemStack(ForestryBeeProducts.HONEY_COMB, 63));
		// at this speed the comb comes 51 times in 100, and the half chance of the inactive species 25
		Genome fast = ForestryBeeKit.with(ForestryBeeKit.hardy("forest"), Gene.SPEED, "speed_fastest");
		apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(fast, fast, 20));
		for (int cycle = 0; cycle < 19; cycle++) {
			ForestryBeeKit.ticks(helper, apiary, ApiaryRule.CYCLE_TICKS);
		}
		ForestryBeeKit.checkSlot(helper, apiary, 6, ForestryBeeProducts.HONEY_COMB, 64);
		ForestryBeeKit.checkSlot(helper, apiary, 5, Items.COBBLESTONE, 1);
		ForestryBeeKit.checkStatus(helper, apiary, BeeRule.Status.OK);
		ForestryBeeKit.check(helper, apiary.rule().barValue() == 1 && apiary.rule().pending().isEmpty(), "bar " + apiary.rule().barValue());
		helper.succeed();
	}

	/** Saved in the middle of the mating, of a cycle and of the wait for room, the apiary goes on where it stopped. */
	@GameTest
	public void apiaryGoesOnAfterSaveAndLoad(GameTestHelper helper) {
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		Genome forest = ForestryBeeKit.hardy("forest");
		apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.bee(ForestryBees.PRINCESS, forest));
		apiary.setItem(ApiaryRule.DRONE_SLOT, ForestryBeeKit.bee(ForestryBees.DRONE, forest));
		ForestryBeeKit.ticks(helper, apiary, 60);
		apiary = ForestryBeeKit.reloaded(helper, apiary, ForestryBeeKit.MILD);
		ForestryBeeKit.ticks(helper, apiary, 39);
		ForestryBeeKit.checkSlot(helper, apiary, ApiaryRule.QUEEN_SLOT, ForestryBees.PRINCESS, 1);
		ForestryBeeKit.ticks(helper, apiary, 1);
		ForestryBeeKit.checkSlot(helper, apiary, ApiaryRule.QUEEN_SLOT, ForestryBees.QUEEN, 1);

		ForestryBeeKit.ticks(helper, apiary, 300);
		apiary = ForestryBeeKit.reloaded(helper, apiary, ForestryBeeKit.MILD);
		ForestryBeeKit.check(helper, apiary.rule().throttle() == 300, "throttle " + apiary.rule().throttle());
		ForestryBeeKit.ticks(helper, apiary, 249);
		ForestryBeeKit.check(helper, apiary.rule().barValue() == 20, "aged before the end of the cycle");
		ForestryBeeKit.ticks(helper, apiary, 1);
		ForestryBeeKit.check(helper, apiary.rule().barValue() == 19, "bar " + apiary.rule().barValue());

		for (int slot = ApiaryRule.PRODUCT_SLOT; slot < ApiaryRule.SLOTS; slot++) {
			apiary.setItem(slot, new ItemStack(Items.COBBLESTONE));
		}
		apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(forest, forest, 0));
		ForestryBeeKit.ticks(helper, apiary, 2);
		ApiaryBlockEntity waiting = ForestryBeeKit.reloaded(helper, apiary, ForestryBeeKit.MILD);
		ForestryBeeKit.checkStatus(helper, waiting, BeeRule.Status.NO_SPACE);
		ForestryBeeKit.check(helper, waiting.rule().pending().equals(apiary.rule().pending()) && waiting.rule().pending().size() == 4,
				"waiting " + waiting.rule().pending());
		waiting.setItem(7, ItemStack.EMPTY);
		ForestryBeeKit.ticks(helper, waiting, 1);
		ForestryBeeKit.checkSlot(helper, waiting, 7, ForestryBees.PRINCESS, 1);
		helper.succeed();
	}

	/**
	 * A pure creeper queen runs her effect twice, each with numbers of its own, which are saved; a save with too few
	 * or too many of them loads. No player is near, so no fuse is lit.
	 */
	@GameTest
	public void effectsOfAPureCreeperQueenSurviveSaveAndLoad(GameTestHelper helper) {
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		Genome creeper = ForestryBeeKit.with(ForestryBeeKit.hardy("forest"), Gene.EFFECT, "effect_creeper");
		apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(creeper, null, 20));
		ForestryBeeKit.ticks(helper, apiary, 30);
		checkEffects(helper, apiary, 10, 0, 0, 0, 10, 0, 0, 0);
		ApiaryBlockEntity back = ForestryBeeKit.reloaded(helper, apiary, ForestryBeeKit.MILD);
		checkEffects(helper, back, 10, 0, 0, 0, 10, 0, 0, 0);
		ForestryBeeKit.ticks(helper, back, 15);
		checkEffects(helper, back, 5, 0, 0, 0, 5, 0, 0, 0);

		CompoundTag tag = ForestryBeeKit.saved(helper, apiary);
		tag.putIntArray("EffectTime", new int[] {7, 0});
		ApiaryBlockEntity shorter = ForestryBeeKit.loaded(helper, apiary, tag, ForestryBeeKit.MILD);
		ForestryBeeKit.ticks(helper, shorter, 1);
		checkEffects(helper, shorter, 8, 0, 0, 0, 1, 0, 0, 0);
		// a lit fuse is kept too; this apiary never ticks
		tag.putIntArray("EffectTime", new int[] {3, 2, 6, 0, 4, 1, 12, 0, 9, 9});
		checkEffects(helper, ForestryBeeKit.loaded(helper, apiary, tag, ForestryBeeKit.MILD), 3, 2, 6, 0, 4, 1, 12, 0);
		apiary.clearContent();
		helper.succeed();
	}

	private static void checkEffects(GameTestHelper helper, ApiaryBlockEntity apiary, int... expected) {
		int[] state = ForestryBeeKit.saved(helper, apiary).getIntArray("EffectTime").orElseThrow();
		ForestryBeeKit.check(helper, Arrays.equals(state, expected), "effects " + Arrays.toString(state));
	}
}
