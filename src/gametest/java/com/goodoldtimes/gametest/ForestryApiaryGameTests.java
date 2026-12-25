package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.forestry.ApiaryBlockEntity;
import com.goodoldtimes.forestry.ApiaryBlockEntity.TestPlace;
import com.goodoldtimes.forestry.ApiaryMenu;
import com.goodoldtimes.forestry.BeeData;
import com.goodoldtimes.forestry.BeeTracker;
import com.goodoldtimes.forestry.BeealyzerMenu;
import com.goodoldtimes.forestry.ForestryApiary;
import com.goodoldtimes.forestry.ForestryBeeProducts;
import com.goodoldtimes.forestry.ForestryBees;
import com.goodoldtimes.forestry.ForestryError;
import com.goodoldtimes.forestry.HabitatLocatorMenu;
import com.goodoldtimes.forestry.apiculture.ApiaryRule;
import com.goodoldtimes.forestry.apiculture.BeeRule;
import com.goodoldtimes.forestry.apiculture.BeeTables;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Humidity;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;
import com.goodoldtimes.forestry.apiculture.Genome;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;
import com.goodoldtimes.forestry.apiculture.HabitatRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.inventory.RemoteSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/**
 * In-world checks of the apiary and of the beekeeper's hand tools. The climate, the biome and the flowers are those the test gives it. The test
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
		helper.setBiome(Biomes.DESERT);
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
		helper.setBiome(Biomes.DESERT);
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
			inRain(helper, 0.0F, () -> checkWorking(helper, "sinister", Level.OVERWORLD, BeeRule.Status.NO_SKY));
			checkWorking(helper, "ended", Level.NETHER, BeeRule.Status.NOT_DAY);
			inAStorm(helper, () -> checkWorking(helper, "sinister", Level.NETHER, BeeRule.Status.OK));
			helper.succeed();
		});
	}

	/** Runs with rain on the level, which other tests share, and puts it back. */
	private static void inAStorm(GameTestHelper helper, Runnable checks) {
		inRain(helper, 1.0F, checks);
	}

	/** Runs with this much rain on the level, which other tests share, and puts back what there was. */
	private static void inRain(GameTestHelper helper, float amount, Runnable checks) {
		ServerLevel level = helper.getLevel();
		float rain = level.getRainLevel(1.0F);
		level.setRainLevel(amount);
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

	/** The beealyzer's menu over a new beealyzer in the player's hand, with this honey and this bee put in. */
	private static BeealyzerMenu beealyzer(Player player, ItemStack honey, ItemStack bee) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ForestryApiary.BEEALYZER));
		BeealyzerMenu menu = beealyzer(player);
		menu.getSlot(BeealyzerMenu.HONEY).set(honey);
		menu.getSlot(BeealyzerMenu.SPECIMEN).set(bee);
		menu.broadcastChanges();
		return menu;
	}

	/** The menu over the beealyzer in the player's hand. */
	private static BeealyzerMenu beealyzer(Player player) {
		return BeealyzerMenu.server(1, player.getInventory(), InteractionHand.MAIN_HAND, (ServerLevel) player.level());
	}

	private static ItemStack analyzed(Genome genome) {
		ItemStack bee = new ItemStack(ForestryBees.DRONE);
		bee.set(ForestryBees.BEE, new BeeData(genome, Optional.empty(), 7, true));
		return bee;
	}

	/** A bee not analyzed costs one drop, keeps its genes and life, and moves to the first page. A second one waits. */
	@GameTest
	public void beealyzerSpendsOneDropOnAnUnknownBee(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		Genome forest = Genome.template("forest");
		// the drops were one item in 1.2.5, and the honeydew serves as well
		for (Item honey : List.of(ForestryBeeProducts.HONEY_DROP, ForestryBeeProducts.CHARGED_DROP, ForestryBeeProducts.OMEGA_DROP,
				ForestryBeeProducts.HONEYDEW)) {
			BeealyzerMenu menu = beealyzer(player, new ItemStack(honey, 3), ForestryBeeKit.bee(ForestryBees.PRINCESS, forest));
			ForestryBeeKit.check(helper, menu.getSlot(BeealyzerMenu.HONEY).getItem().getCount() == 2, "honey left of " + honey);
			ForestryBeeKit.check(helper, !menu.getSlot(BeealyzerMenu.SPECIMEN).hasItem(), "the bee did not move");
			ForestryBeeKit.check(helper, new BeealyzerMenu.Page(1, new BeeData(forest, Optional.empty(), forest.lifespan(), true)).equals(menu.page()),
					"shows " + menu.page());
			menu.getSlot(BeealyzerMenu.SPECIMEN).set(ForestryBeeKit.bee(ForestryBees.DRONE, forest));
			menu.broadcastChanges();
			ForestryBeeKit.check(helper, menu.getSlot(BeealyzerMenu.SPECIMEN).hasItem() && menu.getSlot(BeealyzerMenu.HONEY).getItem().getCount() == 2,
					"the second bee did not wait");
		}
		helper.succeed();
	}

	/** An analyzed bee costs nothing, with honey or without. The slot it is in is the page shown, the first one if there are more. */
	@GameTest
	public void beealyzerIsFreeForAnAnalyzedBee(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		Genome forest = Genome.template("forest");
		BeealyzerMenu menu = beealyzer(player, new ItemStack(ForestryBeeProducts.HONEY_DROP, 3), analyzed(forest));
		ForestryBeeKit.check(helper, menu.getSlot(BeealyzerMenu.HONEY).getItem().getCount() == 3, "honey spent");
		menu = beealyzer(player, ItemStack.EMPTY, analyzed(forest));
		BeealyzerMenu.Page first = menu.page();
		ForestryBeeKit.check(helper, first != null && first.number() == 1 && first.bee().health() == 7, "shows " + first);
		menu.getSlot(BeealyzerMenu.READ).set(ItemStack.EMPTY);
		for (int page = BeealyzerMenu.PAGES; page >= 1; page--) {
			menu.getSlot(BeealyzerMenu.READ + page - 1).set(analyzed(forest));
			BeealyzerMenu.Page shown = menu.page();
			ForestryBeeKit.check(helper, shown != null && shown.number() == page, "page " + page + " shows " + shown);
		}
		helper.succeed();
	}

	/** Without honey a bee not analyzed stays where it is and as it is, and put on a page by hand it shows nothing. */
	@GameTest
	public void beealyzerWithoutHoneyAnalyzesNothing(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack bee = ForestryBeeKit.bee(ForestryBees.DRONE, Genome.template("forest"));
		BeealyzerMenu menu = beealyzer(player, ItemStack.EMPTY, bee.copy());
		ForestryBeeKit.check(helper, ItemStack.matches(menu.getSlot(BeealyzerMenu.SPECIMEN).getItem(), bee), "the bee changed or moved");
		menu.getSlot(BeealyzerMenu.READ + 1).set(bee.copy());
		ForestryBeeKit.check(helper, menu.page() == null, "shows " + menu.page());
		ForestryBeeKit.check(helper, !menu.getSlot(BeealyzerMenu.HONEY).mayPlace(new ItemStack(ForestryBeeProducts.HONEY_COMB)), "a comb is no honey");
		ForestryBeeKit.check(helper, !menu.getSlot(BeealyzerMenu.SPECIMEN).mayPlace(new ItemStack(Items.COBBLESTONE)), "a stone is no bee");
		helper.succeed();
	}

	/** No click moves the beealyzer while its screen is open; a shift-click puts bee and honey in their slots. */
	@GameTest
	public void beealyzerStaysInTheHand(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BeealyzerMenu menu = beealyzer(player, ItemStack.EMPTY, ItemStack.EMPTY);
		int hotbar = BeealyzerMenu.READ + BeealyzerMenu.PAGES + 27;
		int held = player.getInventory().getSelectedSlot();
		for (ContainerInput input : List.of(ContainerInput.PICKUP, ContainerInput.QUICK_MOVE, ContainerInput.THROW)) {
			menu.clicked(hotbar + held, 0, input, player);
		}
		menu.clicked(hotbar + held + 1, held, ContainerInput.SWAP, player);
		ForestryBeeKit.check(helper, player.getMainHandItem().is(ForestryApiary.BEEALYZER) && menu.stillValid(player), "the beealyzer moved");
		player.getInventory().setItem(3, new ItemStack(ForestryBeeProducts.HONEY_DROP, 5));
		player.getInventory().setItem(4, ForestryBeeKit.bee(ForestryBees.DRONE, Genome.template("forest")));
		menu.clicked(hotbar + 3, 0, ContainerInput.QUICK_MOVE, player);
		menu.clicked(hotbar + 4, 0, ContainerInput.QUICK_MOVE, player);
		menu.broadcastChanges();
		ForestryBeeKit.check(helper, menu.page() != null && menu.getSlot(BeealyzerMenu.HONEY).getItem().getCount() == 4, "bee and honey not taken");
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		ForestryBeeKit.check(helper, !menu.stillValid(player), "open with the beealyzer gone");
		helper.succeed();
	}

	/** The client reads the known mutations back from data slots of 16 signed bits, the last bit of each included. */
	@GameTest
	public void beealyzerMenuReadsTheKnownMutationsBack(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BeeTracker tracker = BeeTracker.get(helper.getLevel());
		tracker.registerMutation(BeeTables.MUTATIONS.get(15).id());
		tracker.registerMutation(BeeTables.MUTATIONS.get(32).id());
		BeealyzerMenu menu = beealyzer(player, ItemStack.EMPTY, ItemStack.EMPTY);
		BeealyzerMenu client = BeealyzerMenu.client(1, player.getInventory());
		menu.setSynchronizer(new DataWire(client));
		ForestryBeeKit.check(helper, client.slots.size() == menu.slots.size(), "the client has other slots");
		Set<String> known = tracker.mutations();
		for (BeeTables.Mutation mutation : BeeTables.MUTATIONS) {
			ForestryBeeKit.check(helper, client.knows(mutation) == known.contains(mutation.id()), "reads " + mutation.id() + " wrong");
		}
		helper.succeed();
	}

	/** Hands the data slots of a server menu to a client one as the packets carry them, in 16 signed bits. */
	private record DataWire(AbstractContainerMenu client) implements ContainerSynchronizer {
		@Override
		public void sendInitialData(AbstractContainerMenu menu, List<ItemStack> items, ItemStack carried, int[] data) {
			for (int i = 0; i < data.length; i++) {
				client.setData(i, (short) data[i]);
			}
		}

		@Override
		public void sendSlotChange(AbstractContainerMenu menu, int slot, ItemStack stack) {
		}

		@Override
		public void sendCarriedChange(AbstractContainerMenu menu, ItemStack stack) {
		}

		@Override
		public void sendDataChange(AbstractContainerMenu menu, int id, int value) {
			client.setData(id, (short) value);
		}

		@Override
		public RemoteSlot createSlot() {
			return RemoteSlot.PLACEHOLDER;
		}
	}

	/** Closed, by the player's death or by a disconnection, the beealyzer throws each bee once and keeps its honey. */
	@GameTest
	public void beealyzerThrowsItsBeesOnce(GameTestHelper helper) {
		checkClosing(helper, ForestryApiary.BEEALYZER, ForestryApiaryGameTests::beealyzer);
		helper.succeed();
	}

	/**
	 * Opens the tool with two honey drops and two bees in it, one of them read for one drop, ends the screen in each way it
	 * can end, and counts the bees, the tools and the honey left in the world and on the player.
	 */
	private static void checkClosing(GameTestHelper helper, Item tool, Function<Player, AbstractContainerMenu> opener) {
		Consumer<ServerPlayer> leave = player -> helper.getLevel().getServer().getPlayerList().remove(player);
		checkClosing(helper, tool, opener, ServerPlayer::closeContainer, leave);
		checkClosing(helper, tool, opener, player -> player.die(helper.getLevel().damageSources().genericKill()), leave);
		checkClosing(helper, tool, opener, leave, player -> {
		});
	}

	private static void checkClosing(GameTestHelper helper, Item tool, Function<Player, AbstractContainerMenu> opener,
			Consumer<ServerPlayer> end, Consumer<ServerPlayer> after) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new Vec3(4.5, 2, 4.5)));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(tool));
		AbstractContainerMenu menu = opener.apply(player);
		player.containerMenu = menu;
		menu.getSlot(BeealyzerMenu.HONEY).set(new ItemStack(ForestryBeeProducts.HONEY_DROP, 2));
		menu.getSlot(BeealyzerMenu.SPECIMEN).set(ForestryBeeKit.bee(ForestryBees.PRINCESS, Genome.template("forest")));
		menu.broadcastChanges();
		menu.getSlot(BeealyzerMenu.SPECIMEN).set(ForestryBeeKit.bee(ForestryBees.DRONE, Genome.template("forest")));
		menu.broadcastChanges();
		end.accept(player);
		if (player.hasContainerOpen()) {
			player.closeContainer();
		}
		// what a save of the player holds; the tool is there or on the ground, never in both
		ItemStack kept = player.getMainHandItem().copy();
		after.accept(player);
		List<ItemStack> thrown = new ArrayList<>();
		for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(4))) {
			thrown.add(entity.getItem().copy());
			entity.discard();
		}
		for (Item bee : List.of(ForestryBees.PRINCESS, ForestryBees.DRONE)) {
			ForestryBeeKit.check(helper, thrown.stream().filter(stack -> stack.is(bee)).count() == 1, bee + " in " + thrown);
		}
		if (!kept.isEmpty()) {
			thrown.add(kept);
		}
		List<ItemStack> tools = thrown.stream().filter(stack -> stack.is(tool)).toList();
		ForestryBeeKit.check(helper, tools.size() == 1 && thrown.size() == 3, "left " + thrown);
		ItemStack honey = tools.getFirst().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyOne();
		ForestryBeeKit.check(helper, honey.is(ForestryBeeProducts.HONEY_DROP) && honey.getCount() == 1, "the tool kept " + honey);
	}

	/** The habitat locator's menu over the one in the player's hand. */
	private static HabitatLocatorMenu habitatLocator(Player player) {
		return HabitatLocatorMenu.server(1, player.getInventory(), InteractionHand.MAIN_HAND);
	}

	/** A player with a new locator under a sky of plains. */
	private static Player locatorUser(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		useLocator(helper, player, Biomes.PLAINS);
		return player;
	}

	/** Puts the player in the test's place with a new locator, under a sky of this biome: the locator reads that of the top of the world. */
	private static void useLocator(GameTestHelper helper, Player player, ResourceKey<Biome> sky) {
		player.snapTo(helper.absoluteVec(new Vec3(4.5, 2, 4.5)));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ForestryApiary.HABITAT_LOCATOR));
		ServerLevel level = helper.getLevel();
		BlockPos top = player.blockPosition().atY(level.getMaxY());
		FillBiomeCommand.fill(level, top.offset(-4, -8, -4), top.offset(4, 0, 4),
				level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(sky));
		ForestryBeeKit.check(helper, level.getBiome(top).is(sky), "the sky is not " + sky.identifier());
	}

	/** Puts one honeydew and a bee with these genes in, and closes the screen. */
	private static void locate(GameTestHelper helper, Player player, Genome genome) {
		HabitatLocatorMenu menu = habitatLocator(player);
		menu.getSlot(HabitatLocatorMenu.HONEY).set(new ItemStack(ForestryBeeProducts.HONEYDEW));
		menu.getSlot(HabitatLocatorMenu.SPECIMEN).set(ForestryBeeKit.bee(ForestryBees.DRONE, genome));
		menu.broadcastChanges();
		menu.removed(player);
	}

	/** One drop for each bee, analyzed or not. The needle's target is where the player stands when the bee can live there. */
	@GameTest
	public void habitatLocatorSpendsADropAndFindsThisBiome(GameTestHelper helper) {
		Player player = locatorUser(helper);
		HabitatLocatorMenu menu = habitatLocator(player);
		HabitatLocatorMenu client = HabitatLocatorMenu.client(1, player.getInventory());
		menu.setSynchronizer(new DataWire(client));
		menu.getSlot(HabitatLocatorMenu.HONEY).set(new ItemStack(ForestryBeeProducts.HONEY_DROP, 3));
		for (int left = 2; left >= 1; left--) {
			menu.getSlot(HabitatLocatorMenu.READ).set(ItemStack.EMPTY);
			menu.getSlot(HabitatLocatorMenu.SPECIMEN).set(analyzed(Genome.template("forest")));
			menu.broadcastChanges();
			ForestryBeeKit.check(helper, menu.getSlot(HabitatLocatorMenu.HONEY).getItem().getCount() == left, "not one drop for a bee");
			ForestryBeeKit.check(helper, menu.getSlot(HabitatLocatorMenu.READ).hasItem(), "the bee was not read");
		}
		for (int icon = 0; icon < HabitatRule.ICONS; icon++) {
			// mild and neither dry nor damp: ocean, plains, forest, hills, swamp and mushroom fields
			ForestryBeeKit.check(helper, client.lit(icon) == Set.of(0, 1, 3, 6, 7, 9).contains(icon), "icon " + icon);
		}
		ItemStack locator = player.getMainHandItem();
		// closing searches again
		locator.remove(ForestryApiary.HABITAT_TARGET);
		menu.removed(player);
		GlobalPos here = GlobalPos.of(helper.getLevel().dimension(), player.blockPosition());
		ForestryBeeKit.check(helper, here.equals(locator.get(ForestryApiary.HABITAT_TARGET)), "target " + locator.get(ForestryApiary.HABITAT_TARGET));
		helper.succeed();
	}

	/** Around the plains is the test world's desert: a bee of the desert is sent there, and one of no biome here loses the target. */
	@GameTest
	public void habitatLocatorSearchesOutward(GameTestHelper helper) {
		Player player = locatorUser(helper);
		ServerLevel level = helper.getLevel();
		locate(helper, player, Genome.template("modest"));
		GlobalPos target = player.getMainHandItem().get(ForestryApiary.HABITAT_TARGET);
		ForestryBeeKit.check(helper, target != null && !target.pos().equals(player.blockPosition()), "target " + target);
		ForestryBeeKit.check(helper, level.getBiome(target.pos().atY(level.getMaxY())).is(ForestryBees.TEMPERATURE.get(Temperature.HOT)),
				"not hot at " + target);
		locate(helper, player, netherOnly());
		ForestryBeeKit.check(helper, !player.getMainHandItem().has(ForestryApiary.HABITAT_TARGET), "a target in the wrong dimension");
		helper.succeed();
	}

	/** A bee of mild biomes can live in an ocean and on a beach, but the locator never points at one, even with the player there. */
	@GameTest
	public void habitatLocatorSkipsOceanAndBeach(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (ResourceKey<Biome> sky : List.of(Biomes.OCEAN, Biomes.BEACH)) {
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			useLocator(helper, player, sky);
			locate(helper, player, Genome.template("forest"));
			GlobalPos target = player.getMainHandItem().get(ForestryApiary.HABITAT_TARGET);
			if (target != null) {
				Holder<Biome> found = level.getBiome(target.pos().atY(level.getMaxY()));
				ForestryBeeKit.check(helper, !found.is(BiomeTags.IS_OCEAN) && !found.is(BiomeTags.IS_BEACH), "sent to " + found.getRegisteredName());
			}
		}
		helper.succeed();
	}

	/** A search that finds nothing asks every place near, loaded or not, and leaves the same chunks loaded. */
	@GameTest
	public void habitatLocatorLoadsNoChunk(GameTestHelper helper) {
		Player player = locatorUser(helper);
		ServerLevel level = helper.getLevel();
		// Asking the biome of a chunk that is still loading also applies the chunk requests that other tests left waiting.
		while (level.getChunkSource().pollTask()) {
		}
		int loaded = level.getChunkSource().getLoadedChunksCount();
		Set<ChunkPos> before = chunksAround(player);
		ForestryBeeKit.check(helper, before.size() < 49 * 49, "every chunk near was loaded, so this proves nothing");
		locate(helper, player, netherOnly());
		ForestryBeeKit.check(helper, !player.getMainHandItem().has(ForestryApiary.HABITAT_TARGET), "it found a place");
		ForestryBeeKit.check(helper, chunksAround(player).equals(before) && level.getChunkSource().getLoadedChunksCount() == loaded, "chunks were loaded");
		helper.succeed();
	}

	/** The loaded chunks up to 24 from the player's, past the 240 blocks the search asks without looking at them. */
	private static Set<ChunkPos> chunksAround(Player player) {
		ChunkPos centre = player.chunkPosition();
		return ChunkPos.rangeClosed(centre, 24).filter(chunk -> player.level().hasChunk(chunk.x(), chunk.z())).collect(Collectors.toSet());
	}

	/** A bee of the Nether without the tolerance that lets the pure ones out of it. */
	private static Genome netherOnly() {
		List<Genome.Pair> genes = new ArrayList<>(Genome.template("forest").pairs());
		genes.set(Gene.SPECIES.ordinal(), new Genome.Pair("sinister", "sinister"));
		return new Genome(genes);
	}

	/** Without honey the bee is not read, no icon is lit and the locator keeps the target it had. */
	@GameTest
	public void habitatLocatorWithoutHoneyDoesNothing(GameTestHelper helper) {
		Player player = locatorUser(helper);
		GlobalPos before = GlobalPos.of(Level.NETHER, new BlockPos(1, 2, 3));
		player.getMainHandItem().set(ForestryApiary.HABITAT_TARGET, before);
		HabitatLocatorMenu menu = habitatLocator(player);
		menu.getSlot(HabitatLocatorMenu.SPECIMEN).set(ForestryBeeKit.bee(ForestryBees.DRONE, Genome.template("forest")));
		menu.broadcastChanges();
		ForestryBeeKit.check(helper, menu.getSlot(HabitatLocatorMenu.SPECIMEN).hasItem(), "the bee was read");
		for (int icon = 0; icon < HabitatRule.ICONS; icon++) {
			ForestryBeeKit.check(helper, !menu.lit(icon), "icon " + icon + " is lit");
		}
		menu.removed(player);
		ForestryBeeKit.check(helper, before.equals(player.getMainHandItem().get(ForestryApiary.HABITAT_TARGET)), "the target changed");
		helper.succeed();
	}

	/** A disconnection saves the player before it closes his screen: what is saved has both the honey spent and the target found for it. */
	@GameTest
	public void habitatLocatorSavesItsTargetOnDisconnection(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		useLocator(helper, player, Biomes.PLAINS);
		HabitatLocatorMenu menu = habitatLocator(player);
		player.containerMenu = menu;
		menu.getSlot(HabitatLocatorMenu.HONEY).set(new ItemStack(ForestryBeeProducts.HONEY_DROP, 2));
		menu.getSlot(HabitatLocatorMenu.SPECIMEN).set(ForestryBeeKit.bee(ForestryBees.DRONE, Genome.template("forest")));
		menu.broadcastChanges();
		GlobalPos here = GlobalPos.of(helper.getLevel().dimension(), player.blockPosition());
		PlayerList players = helper.getLevel().getServer().getPlayerList();
		player.disconnect();
		players.remove(player);
		helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(4)).forEach(ItemEntity::discard);
		ItemStack saved = players.loadPlayerData(player.nameAndId()).orElseThrow().getListOrEmpty("Inventory").stream()
				.map(stack -> ItemStack.CODEC.parse(helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE), stack).getOrThrow())
				.filter(stack -> stack.is(ForestryApiary.HABITAT_LOCATOR)).findFirst().orElseThrow();
		ForestryBeeKit.check(helper, saved.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyOne().getCount() == 1, "honey not spent");
		ForestryBeeKit.check(helper, here.equals(saved.get(ForestryApiary.HABITAT_TARGET)), "saved target " + saved.get(ForestryApiary.HABITAT_TARGET));
		helper.succeed();
	}

	/** As the beealyzer: closed, by death or by a disconnection, each bee is thrown once and the honey stays. */
	@GameTest
	public void habitatLocatorThrowsItsBeesOnce(GameTestHelper helper) {
		checkClosing(helper, ForestryApiary.HABITAT_LOCATOR, ForestryApiaryGameTests::habitatLocator);
		helper.succeed();
	}

	/** Every biome of the game either lights an icon or is listed as having none. */
	@GameTest
	public void everyBiomeHasItsHabitat(GameTestHelper helper) {
		helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).listElementIds().forEach(key -> {
			if (key.identifier().getNamespace().equals("minecraft")) {
				String biome = key.identifier().getPath();
				ForestryBeeKit.check(helper, HabitatRule.icon("minecraft:" + biome) >= 0 != HabitatRule.WITHOUT_ICON.contains(biome), biome + " is in no habitat or in two lists");
			}
		});
		helper.succeed();
	}

	private static void checkEffects(GameTestHelper helper, ApiaryBlockEntity apiary, int... expected) {
		int[] state = ForestryBeeKit.saved(helper, apiary).getIntArray("EffectTime").orElseThrow();
		ForestryBeeKit.check(helper, Arrays.equals(state, expected), "effects " + Arrays.toString(state));
	}
}
