package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.FactoryMachine;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.forestry.BeeData;
import com.goodoldtimes.forestry.BeeItem;
import com.goodoldtimes.forestry.BeeTracker;
import com.goodoldtimes.forestry.ForestryBees;
import com.goodoldtimes.forestry.HiveBlock;
import com.goodoldtimes.forestry.HiveFeature;
import com.goodoldtimes.forestry.HiveFeature.Support;
import com.goodoldtimes.forestry.apiculture.Genome;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;

import io.netty.buffer.Unpooled;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the wild bee hives, the bee component and the record of what was bred. */
public class ForestryHiveGameTests {
	private static final BlockPos HIVE = new BlockPos(2, 2, 2);
	/** The End with its real terrain, added to the test server by {@code world_preset/flat_all_dimensions.json}. */
	private static final ResourceKey<Level> REAL_END = ResourceKey.create(Registries.DIMENSION,
			Identifier.fromNamespaceAndPath("good-old-times-gametest", "real_end"));
	/** Chunks looked at on each side of the main island's centre. */
	private static final int END_REACH = 6;

	/** The End hive has one row, so it always gives one princess and one drone. */
	@GameTest
	public void scoopHarvestsAPrincessAndADrone(GameTestHelper helper) {
		ItemStack scoop = breakHive(helper, "end", new ItemStack(ForestryBees.SCOOP));
		List<ItemStack> drops = lying(helper);
		check(helper, count(drops, ForestryBees.PRINCESS) == 1 && count(drops, ForestryBees.DRONE) == 1 && drops.size() == 2, "drops " + drops);
		Genome ended = Genome.template("ended");
		for (ItemStack drop : drops) {
			check(helper, BeeData.fresh(ended).equals(drop.get(ForestryBees.BEE)), "bee " + drop.get(ForestryBees.BEE));
		}
		check(helper, scoop.getDamageValue() == 1, "scoop damage " + scoop.getDamageValue());
		helper.succeed();
	}

	/** The game spares a tool on a block that breaks at once, as a flower does; the scoop wears all the same. */
	@GameTest
	public void scoopWearsOnAFlowerToo(GameTestHelper helper) {
		helper.setBlock(HIVE.below(), Blocks.DIRT);
		ItemStack scoop = breakBlock(helper, Blocks.DANDELION, new ItemStack(ForestryBees.SCOOP));
		check(helper, scoop.getDamageValue() == 1, "scoop damage after a flower " + scoop.getDamageValue());
		scoop = breakBlock(helper, Blocks.DIRT, scoop);
		check(helper, scoop.getDamageValue() == 2, "scoop damage after a flower and dirt " + scoop.getDamageValue());
		scoop = breakHive(helper, "end", scoop);
		check(helper, scoop.getDamageValue() == 3, "scoop damage after a flower, dirt and a hive " + scoop.getDamageValue());
		helper.succeed();
	}

	@GameTest
	public void handBreaksTheHiveForNothing(GameTestHelper helper) {
		breakHive(helper, "end", ItemStack.EMPTY);
		check(helper, lying(helper).isEmpty(), "by hand " + lying(helper));
		breakHive(helper, "forest", new ItemStack(Items.DIAMOND_PICKAXE));
		check(helper, lying(helper).isEmpty(), "with a pickaxe " + lying(helper));
		helper.succeed();
	}

	/** The scoop mines a hive in 8 ticks, the hand in 100; the scoop is no faster on anything else. */
	@GameTest
	public void onlyTheScoopIsFastOnAHive(GameTestHelper helper) {
		ItemStack scoop = new ItemStack(ForestryBees.SCOOP);
		for (String kind : List.of("forest", "meadows", "desert", "jungle", "end", "snow")) {
			check(helper, scoop.getDestroySpeed(ForestryBees.hive(kind).defaultBlockState()) == 4.0F, "speed on " + kind);
			check(helper, scoop.isCorrectToolForDrops(ForestryBees.hive(kind).defaultBlockState()), "not the tool of " + kind);
		}
		check(helper, scoop.getDestroySpeed(Blocks.DIRT.defaultBlockState()) == 1.0F, "speed on dirt");
		check(helper, scoop.getMaxDamage() == 10, "uses " + scoop.getMaxDamage());
		helper.succeed();
	}

	/** BuildCraft's machines ask the block for its drops with no tool. */
	@GameTest
	public void aMachineGetsTheBeesWithoutAScoop(GameTestHelper helper) {
		helper.setBlock(HIVE, ForestryBees.hive("end"));
		List<ItemStack> drops = FactoryMachine.drops(helper.getLevel(), helper.absolutePos(HIVE));
		check(helper, count(drops, ForestryBees.PRINCESS) == 1 && count(drops, ForestryBees.DRONE) == 1 && drops.size() == 2, "drops " + drops);
		helper.succeed();
	}

	/** The bees are lost with the odds the game uses for its own drops: one in the radius is kept. */
	@GameTest
	public void anExplosionMaySpoilTheBees(GameTestHelper helper) {
		check(helper, exploded(helper, 1.0F).size() == 2, "a radius of 1 keeps both");
		check(helper, exploded(helper, 1.0E30F).isEmpty(), "a huge radius keeps none");
		helper.succeed();
	}

	private static List<ItemStack> exploded(GameTestHelper helper, float radius) {
		return ForestryBees.hive("end").defaultBlockState().getDrops(new LootParams.Builder(helper.getLevel())
				.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(helper.absolutePos(HIVE)))
				.withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
				.withParameter(LootContextParams.EXPLOSION_RADIUS, radius));
	}

	@GameTest
	public void beeComponentSurvivesSaveAndLoad(GameTestHelper helper) {
		RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, helper.getLevel().registryAccess());
		ItemStack queen = ForestryBees.stack(ForestryBees.QUEEN, Genome.template("forest"));
		BeeData bee = new BeeData(Genome.template("forest"), Optional.of(Genome.template("modest")), 7, true);
		queen.set(ForestryBees.BEE, bee);

		CompoundTag saved = (CompoundTag) ItemStack.CODEC.encodeStart(ops, queen).getOrThrow();
		ItemStack loaded = ItemStack.CODEC.parse(ops, saved).getOrThrow();
		check(helper, loaded.is(ForestryBees.QUEEN) && bee.equals(loaded.get(ForestryBees.BEE)), "loaded " + loaded.get(ForestryBees.BEE));

		RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
		ItemStack.STREAM_CODEC.encode(buffer, queen);
		ItemStack sent = ItemStack.STREAM_CODEC.decode(buffer);
		check(helper, ItemStack.matches(queen, sent), "sent " + sent.get(ForestryBees.BEE));

		saved.getCompoundOrEmpty("components").getCompoundOrEmpty("good-old-times:bee").getListOrEmpty("genome").set(0, StringTag.valueOf("bumble"));
		ItemStack damaged = ItemStack.CODEC.parse(ops, saved).resultOrPartial().orElse(ItemStack.EMPTY);
		check(helper, damaged.is(ForestryBees.QUEEN), "a stack with an unknown species is lost: " + damaged);
		check(helper, !damaged.has(ForestryBees.BEE), "unknown species kept " + damaged.get(ForestryBees.BEE));
		helper.succeed();
	}

	/** The modest bee differs from the others in every line of the tooltip, so a line that reads another gene shows. */
	@GameTest
	public void aPureBeeShowsItsGenesOnceAnalyzed(GameTestHelper helper) {
		ItemStack modest = ForestryBees.stack(ForestryBees.PRINCESS, Genome.template("modest"));
		helper.assertValueEqual(modest.getHoverName(), name("species.modest", "bee_princess"), "name");
		helper.assertValueEqual(tooltip(modest), List.of(line("unknown_genome")), "tooltip before the analysis");
		analyze(modest);
		helper.assertValueEqual(tooltip(modest), List.of(
				line("speed", text("allele.speed_slower")),
				line("lifespan", text("allele.lifespan_short")),
				line("temperature", text("temperature.hot"), text("allele.tolerance_both_1")),
				line("humidity", text("humidity.arid"), text("allele.tolerance_up_1")),
				line("flowers", text("allele.flowers_cacti"))), "tooltip of a pure bee");
		check(helper, !modest.hasFoil(), "a modest bee glints");
		helper.assertValueEqual(BeeItem.look(modest), BeeData.Look.PLAIN, "look");
		helper.assertValueEqual(BeeItem.colour(modest), 0xFFC5BE86, "colour");
		helper.succeed();
	}

	/**
	 * Leporine comes first in the pair but is recessive: the bee is a meadows one in all but the hybrid line. Each gene of
	 * the tooltip has two different alleles, the one that counts now first and now second, so a line that reads the
	 * inactive one shows.
	 */
	@GameTest
	public void aHybridShowsItsActiveSpecies(GameTestHelper helper) {
		List<String> alleles = new ArrayList<>(Genome.template("meadows").asText());
		alleles.set(0, "leporine");
		pair(alleles, Gene.SPEED, "speed_norm", "speed_slowest");
		pair(alleles, Gene.LIFESPAN, "lifespan_shorter", "lifespan_longest");
		pair(alleles, Gene.TEMPERATURE_TOLERANCE, "tolerance_both_2", "tolerance_up_1");
		pair(alleles, Gene.HUMIDITY_TOLERANCE, "tolerance_down_1", "tolerance_none");
		pair(alleles, Gene.FLOWER_PROVIDER, "flowers_cacti", "flowers_vanilla");
		ItemStack hybrid = ForestryBees.stack(ForestryBees.DRONE, Genome.fromText(alleles));
		helper.assertValueEqual(hybrid.getHoverName(), name("species.meadows", "bee_drone"), "name");
		helper.assertValueEqual(tooltip(hybrid), List.of(line("unknown_genome")), "tooltip before the analysis");
		analyze(hybrid);
		helper.assertValueEqual(tooltip(hybrid), List.of(
				line("hybrid", text("species.meadows"), text("species.leporine")),
				line("speed", text("allele.speed_slowest")),
				line("lifespan", text("allele.lifespan_shorter")),
				line("temperature", text("temperature.normal"), text("allele.tolerance_up_1")),
				line("humidity", text("humidity.normal"), text("allele.tolerance_down_1")),
				line("flowers", text("allele.flowers_vanilla"))), "tooltip of a hybrid");
		check(helper, !hybrid.hasFoil(), "the glint of the inactive species shows");
		helper.assertValueEqual(BeeItem.look(hybrid), BeeData.Look.PLAIN, "look");
		helper.assertValueEqual(BeeItem.colour(hybrid), 0xFFEF131E, "colour");
		helper.succeed();
	}

	@GameTest
	public void theLookAndGlintOfABeeAreOfItsSpecies(GameTestHelper helper) {
		ItemStack leporine = ForestryBees.stack(ForestryBees.QUEEN, Genome.template("leporine"));
		check(helper, leporine.hasFoil(), "a leporine queen does not glint");
		helper.assertValueEqual(BeeItem.look(leporine), BeeData.Look.LEPORINE, "look of the leporine");
		helper.assertValueEqual(BeeItem.colour(leporine), 0xFFFEFF8F, "colour of the leporine");
		helper.assertValueEqual(BeeItem.look(ForestryBees.stack(ForestryBees.QUEEN, Genome.template("omega"))), BeeData.Look.DARK, "look of the omega");

		ItemStack none = new ItemStack(ForestryBees.QUEEN);
		helper.assertValueEqual(none.getHoverName(), name("unknown", "bee_queen"), "name without a bee");
		helper.assertValueEqual(tooltip(none), List.of(line("unknown_genome")), "tooltip without a bee");
		check(helper, !none.hasFoil(), "a stack without a bee glints");
		helper.assertValueEqual(BeeItem.look(none), BeeData.Look.PLAIN, "look without a bee");
		helper.assertValueEqual(BeeItem.colour(none), 0xFFFFFFFF, "colour without a bee");
		helper.succeed();
	}

	/** After the scoop, a princess and then a drone of each species that is not secret; no queen and no End hive. */
	@GameTest
	public void theTabHasTheWildBeesAndFiveHives(GameTestHelper helper) {
		CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(CoreCreativeTab.key(CoreCreativeTab.Tab.FORESTRY));
		tab.buildContents(new CreativeModeTab.ItemDisplayParameters(FeatureFlags.VANILLA_SET, false, helper.getLevel().registryAccess()));
		List<ItemStack> shown = List.copyOf(tab.getDisplayItems());

		int scoop = 0;
		while (scoop < shown.size() && !shown.get(scoop).is(ForestryBees.SCOOP)) {
			scoop++;
		}
		check(helper, scoop + 10 < shown.size(), "the scoop and ten stacks after it are not in the tab: " + shown);
		int next = scoop + 1;
		for (Item kind : List.of(ForestryBees.PRINCESS, ForestryBees.DRONE)) {
			for (String species : List.of("forest", "meadows", "modest", "tropical", "wintry")) {
				ItemStack bee = shown.get(next++);
				check(helper, ItemStack.matches(bee, ForestryBees.stack(kind, Genome.template(species))),
						species + " " + kind + " expected, not " + bee + " " + bee.get(ForestryBees.BEE));
			}
		}
		check(helper, shown.stream().filter(stack -> stack.has(ForestryBees.BEE)).count() == 10, "other bees in the tab: " + shown);
		check(helper, count(shown, ForestryBees.QUEEN) == 0, "a queen in the tab");
		for (String kind : List.of("forest", "meadows", "desert", "jungle", "snow")) {
			check(helper, count(shown, ForestryBees.hive(kind).asItem()) == 1, "hive in the tab: " + kind);
		}
		check(helper, count(shown, ForestryBees.hive("end").asItem()) == 0, "the End hive is in the tab");
		helper.succeed();
	}

	/** Every biome the running server knows, so one that comes with an update shows here. */
	@GameTest
	public void everyBiomeHasOneTemperatureAndOneHumidity(GameTestHelper helper) {
		List<Holder.Reference<Biome>> biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).listElements().toList();
		check(helper, biomes.size() >= 68, "biomes " + biomes.size());
		for (Holder.Reference<Biome> biome : biomes) {
			check(helper, levels(biome, ForestryBees.TEMPERATURE.values()) == 1, "temperatures of " + biome.key().identifier());
			check(helper, levels(biome, ForestryBees.HUMIDITY.values()) == 1, "humidities of " + biome.key().identifier());
		}
		helper.succeed();
	}

	private static long levels(Holder<Biome> biome, Collection<TagKey<Biome>> tags) {
		return tags.stream().filter(biome::is).count();
	}

	/** The original looked at the metadata of the leaves and left out only the jungle's. */
	@GameTest
	public void forestHiveHangsUnderLeaves(GameTestHelper helper) {
		scene(helper, Support.FOREST_LEAVES, true, Blocks.STONE, Blocks.AIR, Blocks.AIR, Blocks.OAK_LEAVES);
		scene(helper, Support.FOREST_LEAVES, true, Blocks.STONE, Blocks.AIR, Blocks.AIR, Blocks.CHERRY_LEAVES);
		scene(helper, Support.FOREST_LEAVES, false, Blocks.STONE, Blocks.AIR, Blocks.AIR, Blocks.JUNGLE_LEAVES);
		scene(helper, Support.FOREST_LEAVES, false, Blocks.STONE, Blocks.STONE, Blocks.AIR, Blocks.OAK_LEAVES);
		scene(helper, Support.FOREST_LEAVES, false, Blocks.STONE, Blocks.AIR, Blocks.AIR, Blocks.OAK_LOG);
		scene(helper, Support.FOREST_LEAVES, false, Blocks.STONE, Blocks.AIR, Blocks.OAK_LEAVES, Blocks.OAK_LEAVES);
		helper.succeed();
	}

	@GameTest
	public void jungleHiveNeedsTwoOfAir(GameTestHelper helper) {
		scene(helper, Support.JUNGLE_LEAVES, true, Blocks.AIR, Blocks.AIR, Blocks.AIR, Blocks.JUNGLE_LEAVES);
		scene(helper, Support.JUNGLE_LEAVES, true, Blocks.AIR, Blocks.AIR, Blocks.AIR, Blocks.OAK_LEAVES);
		scene(helper, Support.JUNGLE_LEAVES, false, Blocks.STONE, Blocks.AIR, Blocks.AIR, Blocks.JUNGLE_LEAVES);
		scene(helper, Support.JUNGLE_LEAVES, false, Blocks.AIR, Blocks.STONE, Blocks.AIR, Blocks.JUNGLE_LEAVES);
		helper.succeed();
	}

	@GameTest
	public void meadowsHiveSitsOnGrass(GameTestHelper helper) {
		scene(helper, Support.GRASS, true, Blocks.STONE, Blocks.GRASS_BLOCK, Blocks.AIR, Blocks.AIR);
		scene(helper, Support.GRASS, false, Blocks.STONE, Blocks.DIRT, Blocks.AIR, Blocks.AIR);
		scene(helper, Support.GRASS, false, Blocks.STONE, Blocks.GRASS_BLOCK, Blocks.SHORT_GRASS, Blocks.AIR);
		scene(helper, Support.GRASS, false, Blocks.STONE, Blocks.GRASS_BLOCK, Blocks.AIR, Blocks.OAK_LEAVES);
		helper.succeed();
	}

	@GameTest
	public void desertHiveSitsOnSand(GameTestHelper helper) {
		scene(helper, Support.SAND, true, Blocks.STONE, Blocks.SAND, Blocks.AIR, Blocks.AIR);
		scene(helper, Support.SAND, true, Blocks.STONE, Blocks.RED_SAND, Blocks.AIR, Blocks.AIR);
		scene(helper, Support.SAND, false, Blocks.STONE, Blocks.SANDSTONE, Blocks.AIR, Blocks.AIR);
		scene(helper, Support.SAND, false, Blocks.STONE, Blocks.SAND, Blocks.AIR, Blocks.STONE);
		helper.succeed();
	}

	@GameTest
	public void endHiveSitsOnEndStone(GameTestHelper helper) {
		scene(helper, Support.END_STONE, true, Blocks.STONE, Blocks.END_STONE, Blocks.AIR, Blocks.AIR);
		scene(helper, Support.END_STONE, false, Blocks.STONE, Blocks.OBSIDIAN, Blocks.AIR, Blocks.AIR);
		scene(helper, Support.END_STONE, false, Blocks.STONE, Blocks.END_STONE, Blocks.AIR, Blocks.END_STONE);
		scene(helper, Support.END_STONE, true, Blocks.STONE, Blocks.END_STONE, Blocks.AIR, Blocks.AIR);
		check(helper, hiveFeature(helper, "end").placeAt(helper.getLevel(), helper.absolutePos(HIVE)), "no hive on the end stone");
		helper.assertBlockPresent(ForestryBees.hive("end"), HIVE);
		helper.assertBlockPresent(Blocks.AIR, HIVE.above());
		helper.succeed();
	}

	/** The snow the hive took the place of ends up on top of it, and the grass under it shows green sides. */
	@GameTest
	public void snowHiveReplacesSnowLayer(GameTestHelper helper) {
		scene(helper, Support.SNOW, true, Blocks.STONE, Blocks.DIRT, Blocks.SNOW, Blocks.AIR);
		scene(helper, Support.SNOW, false, Blocks.STONE, Blocks.STONE, Blocks.SNOW, Blocks.AIR);
		scene(helper, Support.SNOW, false, Blocks.STONE, Blocks.GRASS_BLOCK, Blocks.AIR, Blocks.AIR);
		scene(helper, Support.SNOW, false, Blocks.STONE, Blocks.GRASS_BLOCK, Blocks.SNOW, Blocks.OAK_LEAVES);
		scene(helper, Support.SNOW, true, Blocks.STONE, Blocks.GRASS_BLOCK, Blocks.SNOW, Blocks.AIR);
		check(helper, hiveFeature(helper, "snow").placeAt(helper.getLevel(), helper.absolutePos(HIVE)), "no hive on the snow");
		helper.assertBlockPresent(ForestryBees.hive("snow"), HIVE);
		helper.assertBlockPresent(Blocks.SNOW, HIVE.above());
		check(helper, !helper.getBlockState(HIVE.below()).getValue(BlockStateProperties.SNOWY), "the grass is still snowy");
		check(helper, !hiveFeature(helper, "snow").placeAt(helper.getLevel(), helper.absolutePos(HIVE)), "a hive in a hive");
		helper.succeed();
	}

	/** Where each hive generates, by the features the game loaded. */
	@GameTest
	public void eachHiveLivesInItsBiomes(GameTestHelper helper) {
		lives(helper, "forest", List.of(Biomes.FOREST, Biomes.PLAINS, Biomes.SWAMP, Biomes.MANGROVE_SWAMP), List.of(Biomes.JUNGLE, Biomes.TAIGA));
		lives(helper, "jungle", List.of(Biomes.JUNGLE, Biomes.SPARSE_JUNGLE), List.of(Biomes.FOREST, Biomes.DESERT));
		lives(helper, "meadows", List.of(Biomes.PLAINS, Biomes.WINDSWEPT_HILLS, Biomes.SWAMP), List.of(Biomes.FOREST, Biomes.BEACH, Biomes.STONY_SHORE));
		lives(helper, "desert", List.of(Biomes.DESERT, Biomes.BADLANDS), List.of(Biomes.BEACH, Biomes.NETHER_WASTES));
		lives(helper, "end", List.of(Biomes.THE_END, Biomes.END_HIGHLANDS), List.of(Biomes.TAIGA, Biomes.NETHER_WASTES));
		lives(helper, "snow", List.of(Biomes.SNOWY_PLAINS, Biomes.TAIGA), List.of(Biomes.FOREST, Biomes.WINDSWEPT_HILLS));
		helper.succeed();
	}

	private static void lives(GameTestHelper helper, String kind, List<ResourceKey<Biome>> in, List<ResourceKey<Biome>> out) {
		HiveFeature hive = hiveFeature(helper, kind);
		helper.assertValueEqual(hive.hive(), ForestryBees.hive(kind), "block of the feature");
		var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		in.forEach(biome -> check(helper, hive.livesIn(biomes.getOrThrow(biome)), kind + " not in " + biome.identifier()));
		out.forEach(biome -> check(helper, !hive.livesIn(biomes.getOrThrow(biome)), kind + " in " + biome.identifier()));
	}

	@GameTest
	public void aTryMovesUpToSevenSidewaysAndThreeUpOrDown(GameTestHelper helper) {
		RandomSource random = RandomSource.create(1L);
		int x = 0;
		int y = 0;
		int z = 0;
		for (int i = 0; i < 5000; i++) {
			BlockPos spot = HiveFeature.moved(random, BlockPos.ZERO);
			x = Math.max(x, Math.abs(spot.getX()));
			y = Math.max(y, Math.abs(spot.getY()));
			z = Math.max(z, Math.abs(spot.getZ()));
		}
		check(helper, x == 7 && y == 3 && z == 7, "farthest " + x + " " + y + " " + z);
		helper.succeed();
	}

	/** Fixed seeds, so the count is always the same: 7 in 100 of 2000 chests is 140, give or take 11. */
	@GameTest
	public void dungeonChestCanHoldASteadfastDrone(GameTestHelper helper) {
		LootTable table = helper.getLevel().getServer().reloadableRegistries().getLootTable(BuiltInLootTables.SIMPLE_DUNGEON);
		LootParams params = new LootParams.Builder(helper.getLevel())
				.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(helper.absolutePos(HIVE)))
				.create(LootContextParamSets.CHEST);
		int found = 0;
		for (long seed = 1; seed <= 2000; seed++) {
			List<ItemStack> bees = table.getRandomItems(params, seed).stream().filter(stack -> stack.has(ForestryBees.BEE)).toList();
			for (ItemStack bee : bees) {
				check(helper, ItemStack.matches(bee, ForestryBees.stack(ForestryBees.DRONE, Genome.template("steadfast"))),
						"not a steadfast drone: " + bee + " " + bee.get(ForestryBees.BEE));
			}
			check(helper, bees.size() <= 1, "drones in one chest " + bees.size());
			found += bees.size();
		}
		check(helper, found >= 100 && found <= 180, "drones in 2000 chests " + found);
		helper.succeed();
	}

	/** The draws of the original, in its order: x, y and z, two for each. The only grass is at the spot they lead to. */
	@GameTest
	public void aTryReadsTheBiomeAndPlacesWhereItMoved(GameTestHelper helper) {
		long seed = 0;
		BlockPos move = BlockPos.ZERO;
		while (move.getX() == 0 || move.getY() == 0 || move.getZ() == 0) {
			RandomSource draws = RandomSource.create(++seed);
			move = new BlockPos(draws.nextInt(8) - draws.nextInt(8), draws.nextInt(4) - draws.nextInt(4), draws.nextInt(8) - draws.nextInt(8));
		}
		scene(helper, Support.GRASS, true, Blocks.STONE, Blocks.GRASS_BLOCK, Blocks.AIR, Blocks.AIR);
		BlockPos start = helper.absolutePos(HIVE).subtract(move);
		Holder<Biome> here = helper.getLevel().getBiome(start);
		var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		Holder<Biome> other = biomes.getOrThrow(here.is(Biomes.DESERT) ? Biomes.PLAINS : Biomes.DESERT);

		check(helper, !place(helper, other, seed, start), "a hive in a biome that is not its own");
		helper.assertBlockPresent(Blocks.AIR, HIVE);
		check(helper, place(helper, here, seed, start), "no hive after a move of " + move);
		helper.assertBlockPresent(ForestryBees.hive("meadows"), HIVE);
		helper.succeed();
	}

	/** One whole try of a hive on grass that lives only in {@code biome}. */
	private static boolean place(GameTestHelper helper, Holder<Biome> biome, long seed, BlockPos start) {
		HiveFeature hive = new HiveFeature(ForestryBees.hive("meadows"), List.of(), List.of(), Optional.of(HolderSet.direct(biome)), Support.GRASS);
		return hive.place(helper.getLevel(), helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(seed), start);
	}

	private static HiveFeature hiveFeature(GameTestHelper helper, String kind) {
		return (HiveFeature) helper.getLevel().registryAccess().lookupOrThrow(Registries.FEATURE)
				.getOrThrow(ResourceKey.create(Registries.FEATURE, GoodOldTimes.id("beehive_" + kind))).value();
	}

	/** Builds the four blocks from the second below the spot to the one above it, and asks whether a hive fits. */
	private static void scene(GameTestHelper helper, Support support, boolean fits, Block... column) {
		for (int i = column.length - 1; i >= 0; i--) {
			helper.setBlock(HIVE.above(i - 2), Blocks.AIR);
		}
		for (int i = 0; i < column.length; i++) {
			helper.setBlock(HIVE.above(i - 2), column[i]);
		}
		check(helper, HiveFeature.fits(support, helper.getLevel(), helper.absolutePos(HIVE)) == fits,
				support + (fits ? " does not fit in " : " fits in ") + List.of(column));
	}

	private static void pair(List<String> alleles, Gene gene, String primary, String secondary) {
		alleles.set(2 * gene.ordinal(), primary);
		alleles.set(2 * gene.ordinal() + 1, secondary);
	}

	private static void analyze(ItemStack stack) {
		BeeData bee = stack.get(ForestryBees.BEE);
		stack.set(ForestryBees.BEE, new BeeData(bee.genome(), bee.mate(), bee.health(), true));
	}

	private static List<Component> tooltip(ItemStack stack) {
		List<Component> lines = new ArrayList<>();
		stack.getItem().appendHoverText(stack, Item.TooltipContext.EMPTY, TooltipDisplay.DEFAULT, lines::add, TooltipFlag.NORMAL);
		return lines;
	}

	private static Component name(String species, String item) {
		return text("name", text(species), Component.translatable("item.good-old-times." + item));
	}

	private static Component line(String key, Object... values) {
		return text("tooltip." + key, values).withStyle(ChatFormatting.GRAY);
	}

	private static MutableComponent text(String key, Object... values) {
		return Component.translatable("bee.good-old-times." + key, values);
	}

	@GameTest
	public void trackerSurvivesSaveAndLoad(GameTestHelper helper) {
		RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, helper.getLevel().registryAccess());
		Genome forest = Genome.template("forest");
		List<String> halves = new ArrayList<>(Genome.template("meadows").asText());
		halves.set(1, "leporine");
		BeeTracker tracker = new BeeTracker();
		tracker.registerQueen(Genome.template("noble"));
		check(helper, tracker.speciesSeen() == 0 && tracker.queens() == 1 && tracker.isDirty(), "a queen shows no species: " + tracker.species());
		tracker.registerPrincess(forest);
		tracker.registerDrone(forest);
		tracker.registerDrone(Genome.fromText(halves));
		tracker.registerMutation("common_a");
		checkRecord(helper, tracker);

		CompoundTag saved = (CompoundTag) BeeTracker.CODEC.encodeStart(ops, tracker).getOrThrow();
		checkRecord(helper, BeeTracker.CODEC.parse(ops, saved).getOrThrow());

		saved.getListOrEmpty("species").add(StringTag.valueOf("bumble"));
		saved.getListOrEmpty("mutations").add(StringTag.valueOf("bumble_a"));
		checkRecord(helper, BeeTracker.CODEC.parse(ops, saved).getOrThrow());
		helper.succeed();
	}

	/** Forest and meadows also make the leporine, so she is known with the common one; she does not count for the total. */
	private static void checkRecord(GameTestHelper helper, BeeTracker tracker) {
		check(helper, tracker.queens() == 1 && tracker.princesses() == 1 && tracker.drones() == 2,
				"counts " + tracker.queens() + " " + tracker.princesses() + " " + tracker.drones());
		check(helper, tracker.species().equals(Set.of("forest", "meadows", "leporine")), "species " + tracker.species());
		check(helper, tracker.speciesSeen() == 3 && tracker.speciesCounted() == 2, "counted " + tracker.speciesCounted());
		check(helper, tracker.mutations().equals(Set.of("common_a", "leporine_a")), "mutations " + tracker.mutations());
	}

	/** The Nether has the record of the overworld. */
	@GameTest
	public void everyDimensionHasTheSameTracker(GameTestHelper helper) {
		BeeTracker tracker = BeeTracker.get(helper.getLevel());
		check(helper, tracker == BeeTracker.get(helper.getLevel().getServer().getLevel(Level.NETHER)), "another record in the Nether");
		helper.succeed();
	}

	/** Breaks a hive as a player in survival holding {@code tool}, and gives the tool back. */
	private static ItemStack breakHive(GameTestHelper helper, String kind, ItemStack tool) {
		return breakBlock(helper, ForestryBees.hive(kind), tool);
	}

	/** The hives are part of the terrain the game generates, on the end stone of the main island. */
	@GameTest(maxTicks = 1000)
	public void theGeneratedEndHasHives(GameTestHelper helper) {
		ServerLevel end = Objects.requireNonNull(helper.getLevel().getServer().getLevel(REAL_END));
		// A hive may come from the neighbouring chunk, so the ring around is generated first.
		for (int x = -END_REACH - 1; x <= END_REACH + 1; x++) {
			for (int z = -END_REACH - 1; z <= END_REACH + 1; z++) {
				end.getChunk(x, z);
			}
		}
		List<BlockPos> hives = BlockPos.betweenClosedStream(-END_REACH * 16, 30, -END_REACH * 16, END_REACH * 16 + 15, 124, END_REACH * 16 + 15)
				.filter(pos -> end.getBlockState(pos).getBlock() instanceof HiveBlock).map(BlockPos::immutable).toList();
		check(helper, !hives.isEmpty(), "no hive in the generated End");
		for (BlockPos hive : hives) {
			check(helper, end.getBlockState(hive).is(ForestryBees.hive("end")), end.getBlockState(hive) + " in the End");
			check(helper, end.getBlockState(hive.below()).is(Blocks.END_STONE), "a hive on " + end.getBlockState(hive.below()));
		}
		helper.succeed();
	}

	private static ItemStack breakBlock(GameTestHelper helper, Block block, ItemStack tool) {
		helper.setBlock(HIVE, block);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
			player.setItemInHand(InteractionHand.MAIN_HAND, tool);
			check(helper, player.gameMode.destroyBlock(helper.absolutePos(HIVE)), block + " was not broken");
			helper.assertBlockPresent(Blocks.AIR, HIVE);
			return player.getMainHandItem();
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
	}

	private static List<ItemStack> lying(GameTestHelper helper) {
		return helper.getEntities(EntityTypes.ITEM, HIVE, 3.0).stream().map(ItemEntity::getItem).toList();
	}

	private static long count(List<ItemStack> stacks, Item item) {
		return stacks.stream().filter(stack -> stack.is(item)).count();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
