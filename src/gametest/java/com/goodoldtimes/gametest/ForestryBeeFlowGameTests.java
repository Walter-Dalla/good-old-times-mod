package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.stream.IntStream;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.ApiaryBlockEntity;
import com.goodoldtimes.forestry.ApiaryBlockEntity.TestPlace;
import com.goodoldtimes.forestry.BeeData;
import com.goodoldtimes.forestry.BeeEffects;
import com.goodoldtimes.forestry.BeeFlowers;
import com.goodoldtimes.forestry.BeeTracker;
import com.goodoldtimes.forestry.CentrifugeBlockEntity;
import com.goodoldtimes.forestry.ForestryApiary;
import com.goodoldtimes.forestry.ForestryBeeProducts;
import com.goodoldtimes.forestry.ForestryBees;
import com.goodoldtimes.forestry.ForestryWorkshop;
import com.goodoldtimes.forestry.apiculture.ApiaryRule;
import com.goodoldtimes.forestry.apiculture.BeeRule;
import com.goodoldtimes.forestry.apiculture.BeeTables;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Humidity;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;
import com.goodoldtimes.forestry.apiculture.EffectRule;
import com.goodoldtimes.forestry.apiculture.Genome;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the whole way of the bees, from the hive to the products. */
public class ForestryBeeFlowGameTests {
	/** Where the apiary would be; the tests call what it calls. */
	private static final BlockPos APIARY = new BlockPos(3, 3, 3);

	/** A smaller area than any allele gives, to stay inside the test: from (1, 2, 1) to (5, 4, 5). */
	private static int[] area() {
		return new int[] {5, 3, 5};
	}

	@GameTest
	public void commonBeeFindsATulip(GameTestHelper helper) {
		BlockPos spot = APIARY.offset(2, 1, -1);
		helper.setBlock(spot.below(), Blocks.GRASS_BLOCK);
		check(helper, !hasFlower(helper, "flowers_vanilla"), "a flower where there is none");
		helper.setBlock(spot, Blocks.RED_TULIP);
		check(helper, hasFlower(helper, "flowers_vanilla"), "the tulip was not found");
		check(helper, hasFlower(helper, "flowers_snow"), "the wintry bee did not find the tulip");
		check(helper, !hasFlower(helper, "flowers_jungle"), "a tulip for a jungle bee");
		helper.setBlock(spot, Blocks.FERN);
		check(helper, hasFlower(helper, "flowers_jungle"), "the fern was not found");
		check(helper, !hasFlower(helper, "flowers_vanilla"), "a fern for a common bee");
		helper.succeed();
	}

	/** The search steps before it looks, so the corner it starts from is never seen. */
	@GameTest
	public void flowerInTheStartingCornerIsNotSeen(GameTestHelper helper) {
		BlockPos corner = APIARY.offset(-2, -1, -2);
		helper.setBlock(corner.below(), Blocks.GRASS_BLOCK);
		helper.setBlock(corner, Blocks.POPPY);
		check(helper, !hasFlower(helper, "flowers_vanilla"), "the flower in the corner was seen");
		helper.setBlock(corner.south().below(), Blocks.GRASS_BLOCK);
		helper.setBlock(corner.south(), Blocks.POPPY);
		check(helper, hasFlower(helper, "flowers_vanilla"), "the flower beside the corner was not seen");
		helper.succeed();
	}

	@GameTest
	public void flowerIsPlantedOnGrassInTheDark(GameTestHelper helper) {
		int[] floor = {3, 1, 3};
		BlockPos.betweenClosed(APIARY.offset(-2, -1, -2), APIARY.offset(2, 1, 2)).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
		BlockPos.betweenClosed(APIARY.offset(-1, 0, -1), APIARY.offset(1, 0, 1)).forEach(pos -> {
			helper.setBlock(pos, Blocks.AIR);
			helper.setBlock(pos.below(), Blocks.GRASS_BLOCK);
		});
		helper.startSequence().thenWaitUntil(() -> {
			int light = helper.getLevel().getMaxLocalRawBrightness(helper.absolutePos(APIARY));
			check(helper, light == 0, "light in the box " + light);
		}).thenExecute(() -> {
			check(helper, !grow(helper, "flowers_vanilla", 0, floor), "grew with no chance to");
			check(helper, flowers(helper) == 0, "flowers before " + flowers(helper));
			check(helper, grow(helper, "flowers_vanilla", 100, floor), "nothing was planted");
			check(helper, flowers(helper) == 1, "flowers planted " + flowers(helper));
		}).thenIdle(5).thenExecute(() -> check(helper, flowers(helper) == 1, "flowers left in the dark " + flowers(helper))).thenSucceed();
	}

	/** The poppies and dandelions on the floor of the box; nothing else may be there. */
	private static int flowers(GameTestHelper helper) {
		int flowers = 0;
		for (BlockPos pos : BlockPos.betweenClosed(APIARY.offset(-1, 0, -1), APIARY.offset(1, 0, 1))) {
			BlockState state = helper.getBlockState(pos);
			check(helper, state.isAir() || state.is(Blocks.POPPY) || state.is(Blocks.DANDELION), "planted " + state);
			flowers += state.isAir() ? 0 : 1;
		}
		return flowers;
	}

	@GameTest
	public void wheatAdvancesTwoStages(GameTestHelper helper) {
		helper.setBlock(APIARY.below(), Blocks.FARMLAND);
		grows(helper, "flowers_wheat", Blocks.WHEAT, CropBlock.AGE, 0, 2, 4, 6, 7);
		helper.succeed();
	}

	@GameTest
	public void netherWartRipensInTwoSteps(GameTestHelper helper) {
		helper.setBlock(APIARY.below(), Blocks.SOUL_SAND);
		grows(helper, "flowers_nether", Blocks.NETHER_WART, NetherWartBlock.AGE, 0, 2, 3);
		helper.succeed();
	}

	/** An area of one block, where the plant stands: it goes through {@code ages} and then no further. */
	private static void grows(GameTestHelper helper, String provider, Block plant, IntegerProperty age, int... ages) {
		int[] here = {1, 1, 1};
		check(helper, !grow(helper, provider, 100, here), "grew out of nothing");
		helper.setBlock(APIARY, plant);
		for (int i = 1; i < ages.length; i++) {
			check(helper, grow(helper, provider, 100, here), "did not grow from " + ages[i - 1]);
			helper.assertBlockProperty(APIARY, age, ages[i]);
		}
		check(helper, !grow(helper, provider, 100, here), "grew when ripe");
		helper.assertBlockProperty(APIARY, age, ages[ages.length - 1]);
	}

	/** Damage of 4 to the living in the area, once the interval of 40 ticks ends and not before. */
	@GameTest
	public void aggressiveEffectHurtsWithoutArmour(GameTestHelper helper) {
		Cow near = helper.spawnWithNoFreeWill(EntityTypes.COW, APIARY.offset(1, 0, 1));
		Cow far = helper.spawnWithNoFreeWill(EntityTypes.COW, APIARY.offset(1, 3, 1));
		int[] state = apply(helper, "effect_aggressive", area(), 38);
		check(helper, state[0] == 39 && near.getHealth() == near.getMaxHealth(), "it acted a tick early: " + Arrays.toString(state));
		state = apply(helper, "effect_aggressive", area(), state[0]);
		check(helper, state[0] == 0, "the count did not start again: " + Arrays.toString(state));
		check(helper, near.getHealth() == near.getMaxHealth() - 4, "health in the area " + near.getHealth());
		check(helper, far.getHealth() == far.getMaxHealth(), "health above the area " + far.getHealth());
		leave(near, far);
		helper.succeed();
	}

	@GameTest
	public void heroicEffectHurtsOnlyMonsters(GameTestHelper helper) {
		Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, APIARY.offset(1, 0, 1));
		Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, APIARY.offset(-1, 0, -1));
		apply(helper, "effect_heroic", area(), 39);
		check(helper, zombie.getHealth() == zombie.getMaxHealth() - 2, "health of the zombie " + zombie.getHealth());
		check(helper, cow.getHealth() == cow.getMaxHealth(), "health of the cow " + cow.getHealth());
		leave(cow, zombie);
		helper.succeed();
	}

	@GameTest
	public void misanthropeEffectHurtsOnlyPlayers(GameTestHelper helper) {
		Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, APIARY.offset(1, 0, 1));
		ServerPlayer player = playerAtTheApiary(helper);
		apply(helper, "effect_misanthrope", area(), 19);
		float health = player.getHealth();
		leave(helper, player);
		check(helper, health == 16, "health of the player " + health);
		check(helper, cow.getHealth() == cow.getMaxHealth(), "health of the cow " + cow.getHealth());
		leave(cow);
		helper.succeed();
	}

	@GameTest
	public void beatificEffectRegenerates(GameTestHelper helper) {
		ServerPlayer player = playerAtTheApiary(helper);
		apply(helper, "effect_beatific", area(), 199);
		MobEffectInstance regeneration = player.getEffect(MobEffects.REGENERATION);
		leave(helper, player);
		check(helper, regeneration != null && regeneration.getDuration() == 100 && regeneration.getAmplifier() == 1, "regeneration " + regeneration);
		helper.succeed();
	}

	/** One chance in twenty per firing, so it takes a few. */
	@GameTest
	public void miasmicEffectPoisonsAPlayer(GameTestHelper helper) {
		Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, APIARY.offset(1, 0, 1));
		ServerPlayer player = playerAtTheApiary(helper);
		for (int i = 0; i < 2000 && !player.hasEffect(MobEffects.POISON); i++) {
			apply(helper, "effect_miasmic", area(), 49);
		}
		MobEffectInstance poison = player.getEffect(MobEffects.POISON);
		boolean cowPoisoned = cow.hasEffect(MobEffects.POISON);
		leave(helper, player);
		leave(cow);
		check(helper, poison != null && poison.getDuration() == 2000 && poison.getAmplifier() == 0, "poison " + poison);
		check(helper, !cowPoisoned, "the cow was poisoned too");
		helper.succeed();
	}

	@GameTest
	public void explorationEffectGivesExperience(GameTestHelper helper) {
		ServerPlayer player = playerAtTheApiary(helper);
		int before = player.totalExperience;
		apply(helper, "effect_exploration", area(), 39);
		int gained = player.totalExperience - before;
		leave(helper, player);
		check(helper, gained == 2, "experience " + gained);
		helper.succeed();
	}

	/** An area of one block, so that every try falls on it. The test world is a desert, where nothing freezes. */
	@GameTest
	public void glacialEffectFreezesStillWater(GameTestHelper helper) {
		int[] here = {1, 1, 1};
		try {
			setBiome(helper, Biomes.PLAINS);
			BlockPos.betweenClosed(APIARY.offset(-1, -1, -1), APIARY.offset(1, 0, 1)).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
			helper.setBlock(APIARY, Blocks.WATER);
			helper.setBlock(APIARY.above(), Blocks.STONE);
			apply(helper, "effect_glacial", here, 199);
			helper.assertBlockPresent(Blocks.WATER, APIARY);
			helper.setBlock(APIARY.above(), Blocks.AIR);
			apply(helper, "effect_glacial", here, 199);
			helper.assertBlockPresent(Blocks.ICE, APIARY);
			helper.setBlock(APIARY, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 3));
			apply(helper, "effect_glacial", here, 199);
			helper.assertBlockPresent(Blocks.ICE, APIARY);
			helper.setBlock(APIARY, Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.WATERLOGGED, true));
			apply(helper, "effect_glacial", here, 199);
			helper.assertBlockPresent(Blocks.OAK_SLAB, APIARY);
			helper.setBlock(APIARY, Blocks.WATER);
		} finally {
			setBiome(helper, Biomes.DESERT);
		}
		apply(helper, "effect_glacial", here, 199);
		helper.assertBlockPresent(Blocks.WATER, APIARY);
		helper.setBlock(APIARY, Blocks.STONE);
		helper.succeed();
	}

	/** Around the apiary: the game mixes the biomes of neighbouring cells of 4 blocks. */
	private static void setBiome(GameTestHelper helper, ResourceKey<Biome> biome) {
		BlockPos apiary = helper.absolutePos(APIARY);
		Holder<Biome> holder = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(biome);
		FillBiomeCommand.fill(helper.getLevel(), apiary.offset(-4, -4, -4), apiary.offset(4, 4, 4), holder);
		check(helper, helper.getLevel().getBiome(apiary).is(biome), "biome not set to " + biome.identifier());
	}

	/** One chance in twenty per firing, so it takes a few; the fire is put out in the same tick. */
	@GameTest
	public void ignitionEffectBurnsItsTarget(GameTestHelper helper) {
		Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, APIARY.offset(1, 0, 1));
		for (int i = 0; i < 2000 && cow.getRemainingFireTicks() <= 0; i++) {
			apply(helper, "effect_ignition", area(), 19);
		}
		int burning = cow.getRemainingFireTicks();
		cow.clearFire();
		leave(cow);
		check(helper, burning == 500 * 20, "ticks on fire " + burning);
		helper.succeed();
	}

	/**
	 * Inside a stone box, until nothing more can go: a territory of 2 x 1 x 2 reaches 4 x 2 x 4, from 2 blocks
	 * before the apiary to 1 after her. What is left there is her column and the bedrock.
	 */
	@GameTest
	public void radioactiveEffectSparesTheApiaryColumn(GameTestHelper helper) {
		BlockPos bedrock = APIARY.offset(1, 0, 1);
		BlockPos chest = APIARY.offset(-1, 0, 0);
		BlockPos low = APIARY.offset(-3, -2, -3);
		BlockPos high = APIARY.offset(2, 1, 2);
		BlockPos.betweenClosed(low, high).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
		helper.setBlock(bedrock, Blocks.BEDROCK);
		helper.setBlock(chest, Blocks.CHEST);
		helper.getBlockEntity(chest, ChestBlockEntity.class).setItem(0, new ItemStack(Items.DIAMOND, 5));

		int stone = count(helper, low, high);
		apply(helper, "effect_radioactive", new int[] {2, 1, 2}, 39);
		check(helper, count(helper, low, high) == stone - 1, "blocks destroyed at once " + (stone - count(helper, low, high)));
		for (int i = 0; i < 400; i++) {
			apply(helper, "effect_radioactive", new int[] {2, 1, 2}, 39);
		}
		for (BlockPos pos : BlockPos.betweenClosed(low, high)) {
			BlockPos from = pos.subtract(APIARY);
			boolean reached = from.getX() >= -2 && from.getX() <= 1 && from.getY() >= -1 && from.getY() <= 0 && from.getZ() >= -2 && from.getZ() <= 1;
			boolean column = from.getX() == 0 && from.getZ() == 0;
			boolean air = helper.getBlockState(pos).isAir();
			check(helper, air == (reached && !column && !pos.equals(bedrock)), "at " + from + " " + helper.getBlockState(pos));
		}
		check(helper, helper.getEntities(EntityTypes.ITEM).isEmpty(), "something dropped");
		helper.succeed();
	}

	private static int count(GameTestHelper helper, BlockPos low, BlockPos high) {
		int blocks = 0;
		for (BlockPos pos : BlockPos.betweenClosed(low, high)) {
			blocks += helper.getBlockState(pos).isAir() ? 0 : 1;
		}
		return blocks;
	}

	/** The last interval of a fuse, with a force too small to reach out of the obsidian. */
	@GameTest
	public void creeperEffectBreaksBlocksWhenItsFuseEnds(GameTestHelper helper) {
		BlockPos.betweenClosed(APIARY.offset(-2, -2, -2), APIARY.offset(2, 2, 2)).forEach(pos -> helper.setBlock(pos, Blocks.OBSIDIAN));
		helper.setBlock(APIARY, Blocks.DIRT);
		int[] state = BeeEffects.apply(helper.getLevel(), helper.absolutePos(APIARY), null, "effect_creeper", "effect_none", area(),
				new int[] {18, 1, 1, 0, 0, 0, 0, 0});
		helper.assertBlockPresent(Blocks.DIRT, APIARY);
		state = BeeEffects.apply(helper.getLevel(), helper.absolutePos(APIARY), null, "effect_creeper", "effect_none", area(), state);
		helper.assertBlockPresent(Blocks.AIR, APIARY);
		check(helper, state[0] == 0 && state[1] == 0, "the fuse still burns: " + Arrays.toString(state));
		helper.getEntities(EntityTypes.ITEM).forEach(ItemEntity::discard);
		helper.succeed();
	}

	/** Ticks the light, the mating, the hopper and the centrifuge take together, with room to spare. */
	private static final int WHOLE_FLOW_TICKS = 600;
	/** Cycles given to a chance of about one in eight; all of them miss once in 10^23. */
	private static final int MANY_CYCLES = 400;

	/**
	 * What a player does, in the real world of a forest: a hive broken with the scoop, its bees in an apiary with a
	 * poppy near, and the comb through a hopper into a centrifuge. The mating, the hopper and the centrifuge go at the
	 * game's own pace; only the cycles of the queen are run at once.
	 */
	@GameTest(skyAccess = true, maxTicks = WHOLE_FLOW_TICKS)
	public void hiveToCentrifuge(GameTestHelper helper) {
		BlockPos hopper = ForestryBeeKit.APIARY.below();
		helper.setBlock(hopper.below(), ForestryWorkshop.CENTRIFUGE);
		CentrifugeBlockEntity centrifuge = helper.getBlockEntity(hopper.below(), CentrifugeBlockEntity.class);
		helper.setBlock(hopper, Blocks.HOPPER);
		BlockPos flower = ForestryBeeKit.APIARY.offset(2, 0, -2);
		helper.setBlock(flower.below(), Blocks.GRASS_BLOCK);
		helper.setBlock(flower, Blocks.POPPY);
		ApiaryBlockEntity apiary = ForestryBeeKit.apiaryIn(helper, Biomes.FOREST);
		List<ItemStack> bees = forestBeesFromAHive(helper);
		apiary.setItem(ApiaryRule.QUEEN_SLOT, bees.getFirst());
		apiary.setItem(ApiaryRule.DRONE_SLOT, bees.getLast());
		BeeTracker tracker = BeeTracker.get(helper.getLevel());
		helper.startSequence().thenIdle(ForestryBeeKit.LIGHT_TICKS)
				.thenWaitUntil(() -> check(helper, apiary.rule().breedingTime() == ApiaryRule.BREEDING_TICKS - 1, "still mating"))
				.thenExecute(() -> {
					// the last tick of the mating by itself: other tests write in the same record
					int queens = tracker.queens();
					ForestryBeeKit.checkSlot(helper, apiary, ApiaryRule.QUEEN_SLOT, ForestryBees.PRINCESS, 1);
					ForestryBeeKit.ticks(helper, apiary, 1);
					ForestryBeeKit.checkSlot(helper, apiary, ApiaryRule.QUEEN_SLOT, ForestryBees.QUEEN, 1);
					check(helper, species(apiary.getItem(ApiaryRule.QUEEN_SLOT)).equals("forest"), "a queen of another species");
					check(helper, apiary.getItem(ApiaryRule.DRONE_SLOT).isEmpty(), "the drone stayed");
					check(helper, tracker.queens() == queens + 1, "the record has " + (tracker.queens() - queens) + " more queens");
					ForestryBeeKit.atNoon(helper, () -> workUntilAComb(helper, apiary));
				}).thenWaitUntil(() -> {
					centrifuge.mj().setStored(centrifuge.mj().capacity());
					check(helper, centrifuge.countItem(ForestryBeeProducts.BEESWAX) > 0, "no beeswax yet");
				}).thenExecute(() -> {
					helper.setBlock(hopper, Blocks.STONE);
					diesIntoForestBees(helper, apiary, tracker);
				}).thenSucceed();
	}

	/**
	 * Breaks forest hives with a scoop until one gives forest bees, as some have valiant ones. The first of the
	 * list is a princess and the last a drone.
	 */
	private static List<ItemStack> forestBeesFromAHive(GameTestHelper helper) {
		BlockPos hive = new BlockPos(1, 2, 1);
		ServerPlayer player = playerAtTheApiary(helper);
		List<ItemStack> bees = List.of();
		for (int tries = 0; tries < 50 && (bees.isEmpty() || !species(bees.getFirst()).equals("forest")); tries++) {
			helper.setBlock(hive, ForestryBees.hive("forest"));
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ForestryBees.SCOOP));
			boolean broken = player.gameMode.destroyBlock(helper.absolutePos(hive));
			List<ItemEntity> fallen = helper.getEntities(EntityTypes.ITEM, hive, 2.0);
			bees = fallen.stream().map(entity -> entity.getItem().copy())
					.sorted(Comparator.comparing(bee -> !bee.is(ForestryBees.PRINCESS))).toList();
			fallen.forEach(ItemEntity::discard);
			if (!broken || bees.size() != 2 || !bees.getFirst().is(ForestryBees.PRINCESS)) {
				leave(helper, player);
				throw helper.assertionException(Component.literal("broken " + broken + ", dropped " + bees));
			}
		}
		leave(helper, player);
		check(helper, species(bees.getFirst()).equals("forest"), "no forest bee out of 50 hives");
		if (bees.getLast().is(ForestryBees.DRONE)) {
			return bees;
		}
		GoodOldTimes.LOGGER.info("hiveToCentrifuge: the hive gave two princesses, the drone is one of the kit");
		return List.of(bees.getFirst(), ForestryBeeKit.bee(ForestryBees.DRONE, Genome.template("forest")));
	}

	private static String species(ItemStack bee) {
		return genome(bee).species();
	}

	/** Whole cycles, with a queen who does not age, until there is a honey comb. */
	private static void workUntilAComb(GameTestHelper helper, ApiaryBlockEntity apiary) {
		ItemStack queen = apiary.getItem(ApiaryRule.QUEEN_SLOT).copy();
		for (int cycle = 0; cycle < MANY_CYCLES && ForestryBeeKit.products(apiary, ForestryBeeProducts.HONEY_COMB) == 0; cycle++) {
			apiary.setItem(ApiaryRule.QUEEN_SLOT, queen.copy());
			ForestryBeeKit.ticks(helper, apiary, ApiaryRule.CYCLE_TICKS);
			ForestryBeeKit.checkStatus(helper, apiary, BeeRule.Status.OK);
		}
		check(helper, ForestryBeeKit.products(apiary, ForestryBeeProducts.HONEY_COMB) > 0, "no comb in " + MANY_CYCLES + " cycles");
	}

	/** The last cycle of the queen the flow made, then her death. */
	private static void diesIntoForestBees(GameTestHelper helper, ApiaryBlockEntity apiary, BeeTracker tracker) {
		BeeData queen = Objects.requireNonNull(ForestryBeeKit.beeIn(apiary, ApiaryRule.QUEEN_SLOT));
		check(helper, queen.mate().isPresent(), "the queen has no mate");
		apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(queen.genome(), queen.mate().get(), 1));
		int princesses = tracker.princesses();
		int drones = tracker.drones();
		ForestryBeeKit.atNoon(helper, () -> ForestryBeeKit.ticks(helper, apiary, ApiaryRule.CYCLE_TICKS + 1));
		check(helper, apiary.getItem(ApiaryRule.QUEEN_SLOT).isEmpty(), "the queen stayed");
		int born = queen.genome().fertility();
		check(helper, ForestryBeeKit.products(apiary, ForestryBees.PRINCESS) == 1 && ForestryBeeKit.products(apiary, ForestryBees.DRONE) == born,
				"young: " + ForestryBeeKit.products(apiary, ForestryBees.PRINCESS) + " and " + ForestryBeeKit.products(apiary, ForestryBees.DRONE));
		check(helper, tracker.princesses() == princesses + 1 && tracker.drones() == drones + born, "the record of the young");
		for (int slot = ApiaryRule.PRODUCT_SLOT; slot < ApiaryRule.SLOTS; slot++) {
			BeeData young = ForestryBeeKit.beeIn(apiary, slot);
			check(helper, young == null || young.equals(BeeData.fresh(young.genome())) && isChild(young.genome(), queen.genome(), queen.mate().get()),
					"not of these parents: " + young);
		}
	}

	/** Whether each gene has one allele of each parent, in either order; the hive's two princesses may differ from the drone of the kit. */
	private static boolean isChild(Genome young, Genome queen, Genome mate) {
		return Arrays.stream(Gene.values()).allMatch(gene -> {
			String first = young.pair(gene).primary();
			String second = young.pair(gene).secondary();
			return has(queen, gene, first) && has(mate, gene, second) || has(mate, gene, first) && has(queen, gene, second);
		});
	}

	private static boolean has(Genome parent, Gene gene, String allele) {
		return parent.pair(gene).primary().equals(allele) || parent.pair(gene).secondary().equals(allele);
	}

	/**
	 * Nothing pretended: the biome, its tags, the light and the flowers are the world's. With no flower a cycle gives
	 * nothing and does not age the queen; with a poppy she works, makes a comb and plants; with every flower gone she stops.
	 */
	@GameTest(skyAccess = true, maxTicks = 4 * ForestryBeeKit.LIGHT_TICKS)
	public void realFlowersKeepTheApiaryWorking(GameTestHelper helper) {
		BlockPos.betweenClosed(new BlockPos(0, 1, 0), new BlockPos(7, 1, 7)).forEach(pos -> helper.setBlock(pos, Blocks.GRASS_BLOCK));
		ApiaryBlockEntity apiary = ForestryBeeKit.apiaryIn(helper, Biomes.PLAINS);
		Genome forest = ForestryBeeKit.with(Genome.template("forest"), Gene.FLOWERING, "flowering_maximum");
		helper.runAfterDelay(ForestryBeeKit.LIGHT_TICKS, () -> ForestryBeeKit.atNoon(helper, () -> {
			cycleOfANewQueen(helper, apiary, forest, BeeRule.Status.NO_FLOWER, 20);
			check(helper, ForestryBeeKit.products(apiary) == 0 && flowersInTheTerritory(helper).isEmpty(), "work without flowers");

			helper.setBlock(ForestryBeeKit.APIARY.offset(3, 0, -3), Blocks.POPPY);
			for (int cycle = 0; cycle < MANY_CYCLES && (ForestryBeeKit.products(apiary, ForestryBeeProducts.HONEY_COMB) == 0
					|| flowersInTheTerritory(helper).size() < 2); cycle++) {
				cycleOfANewQueen(helper, apiary, forest, BeeRule.Status.OK, 19);
			}
			check(helper, ForestryBeeKit.products(apiary, ForestryBeeProducts.HONEY_COMB) > 0, "no comb in " + MANY_CYCLES + " cycles");
			check(helper, flowersInTheTerritory(helper).size() >= 2, "nothing planted in " + MANY_CYCLES + " cycles");

			flowersInTheTerritory(helper).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
			int combs = ForestryBeeKit.products(apiary);
			cycleOfANewQueen(helper, apiary, forest, BeeRule.Status.NO_FLOWER, 20);
			check(helper, ForestryBeeKit.products(apiary) == combs, "a product without flowers");
			helper.succeed();
		}));
	}

	/** One whole cycle of a queen with 20 cycles to live, and how the apiary and she are after it. */
	private static void cycleOfANewQueen(GameTestHelper helper, ApiaryBlockEntity apiary, Genome genome, BeeRule.Status status, int health) {
		apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(genome, genome, 20));
		ForestryBeeKit.edit(helper, apiary, tag -> tag.putInt("Throttle", 0));
		ForestryBeeKit.ticks(helper, apiary, ApiaryRule.CYCLE_TICKS);
		ForestryBeeKit.checkStatus(helper, apiary, status);
		BeeData queen = Objects.requireNonNull(ForestryBeeKit.beeIn(apiary, ApiaryRule.QUEEN_SLOT));
		check(helper, queen.health() == health, "health " + queen.health() + ", not " + health);
	}

	/** The poppies and dandelions in the 9 x 3 x 9 of the default territory. */
	private static List<BlockPos> flowersInTheTerritory(GameTestHelper helper) {
		return BlockPos.betweenClosedStream(ForestryBeeKit.APIARY.offset(-4, -1, -4), ForestryBeeKit.APIARY.offset(4, 1, 4))
				.filter(pos -> helper.getBlockState(pos).is(Blocks.POPPY) || helper.getBlockState(pos).is(Blocks.DANDELION))
				.map(BlockPos::immutable).toList();
	}

	/** Bees that only the climate stops, in the real biome of each and in one of another climate. */
	@GameTest
	public void realBiomeDecidesWhichBeesWork(GameTestHelper helper) {
		checkBeeIn(helper, Biomes.PLAINS, "forest", BeeRule.Status.OK);
		checkBeeIn(helper, Biomes.PLAINS, "sinister", BeeRule.Status.INVALID_BIOME);
		checkBeeIn(helper, Biomes.DESERT, "modest", BeeRule.Status.OK);
		checkBeeIn(helper, Biomes.DESERT, "forest", BeeRule.Status.INVALID_BIOME);
		checkBeeIn(helper, Biomes.JUNGLE, "tropical", BeeRule.Status.OK);
		checkBeeIn(helper, Biomes.SNOWY_PLAINS, "wintry", BeeRule.Status.OK);
		checkBeeIn(helper, Biomes.SNOWY_PLAINS, "tropical", BeeRule.Status.INVALID_BIOME);
		checkBeeIn(helper, Biomes.NETHER_WASTES, "sinister", BeeRule.Status.OK);
		checkBeeIn(helper, Biomes.NETHER_WASTES, "wintry", BeeRule.Status.INVALID_BIOME);
		checkBeeIn(helper, Biomes.THE_END, "ended", BeeRule.Status.OK);
		helper.succeed();
	}

	private static void checkBeeIn(GameTestHelper helper, ResourceKey<Biome> biome, String species, BeeRule.Status status) {
		ApiaryBlockEntity apiary = ForestryBeeKit.apiaryIn(helper, biome);
		apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(ForestryBeeKit.hardy(species), null, 20));
		ForestryBeeKit.ticks(helper, apiary, 1);
		check(helper, apiary.rule().status() == status, species + " in " + biome.identifier() + ": " + apiary.rule().status());
		apiary.clearContent();
	}

	/** Through the biome tags: sinister young only in the Nether, heroic ones only in a forest. */
	@GameTest
	public void realBiomeAllowsItsMutations(GameTestHelper helper) {
		check(helper, broodsWith(helper, Biomes.NETHER_WASTES, "modest", "cultivated", "sinister") > 0, "no sinister bee in the Nether");
		check(helper, broodsWith(helper, Biomes.DESERT, "modest", "cultivated", "sinister") == 0, "a sinister bee in a desert");
		check(helper, broodsWith(helper, Biomes.FOREST, "steadfast", "valiant", "heroic") > 0, "no heroic bee in a forest");
		check(helper, broodsWith(helper, Biomes.PLAINS, "steadfast", "valiant", "heroic") == 0, "a heroic bee in plains");
		helper.succeed();
	}

	/** In how many of 200 broods, each with its princess and its drones, there is a bee with this species. */
	private static int broodsWith(GameTestHelper helper, ResourceKey<Biome> biome, String queen, String mate, String species) {
		ApiaryBlockEntity apiary = ForestryBeeKit.apiaryIn(helper, biome);
		int found = 0;
		for (int brood = 0; brood < 200; brood++) {
			apiary.clearContent();
			apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(Genome.template(queen), Genome.template(mate), 0));
			ForestryBeeKit.ticks(helper, apiary, 1);
			checkYoung(helper, apiary, 1, Genome.template(queen).fertility());
			found += IntStream.range(ApiaryRule.PRODUCT_SLOT, ApiaryRule.SLOTS).mapToObj(slot -> ForestryBeeKit.beeIn(apiary, slot))
					.anyMatch(bee -> bee != null && bee.genome().asText().contains(species)) ? 1 : 0;
		}
		apiary.clearContent();
		return found;
	}

	/** The queen at work sets fire to a cow in her territory; put out in the same tick. */
	@GameTest
	public void ignitionQueenBurnsACowFromTheApiary(GameTestHelper helper) {
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, ForestryBeeKit.APIARY.offset(2, 0, 2));
		workWithEffect(helper, apiary, "effect_ignition", () -> cow.getRemainingFireTicks() > 0);
		int burning = cow.getRemainingFireTicks();
		cow.clearFire();
		leave(cow);
		apiary.clearContent();
		check(helper, burning == 500 * 20, "ticks on fire " + burning);
		helper.succeed();
	}

	/**
	 * A player near a working creeper queen lights her fuse, and 40 ticks later the apiary blows up and spills the
	 * queen and the combs once each. Only the force is changed, through a save, to stay inside the obsidian.
	 */
	@GameTest
	public void creeperQueenBlowsUpHerApiary(GameTestHelper helper) {
		BlockPos.betweenClosed(ForestryBeeKit.APIARY.offset(-2, -2, -2), ForestryBeeKit.APIARY.offset(2, 2, 2))
				.forEach(pos -> helper.setBlock(pos, Blocks.OBSIDIAN));
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		ServerPlayer player = playerAtTheApiary(helper);
		workWithEffect(helper, apiary, "effect_creeper", () -> litFuse(ForestryBeeKit.effects(helper, apiary)) >= 0);
		leave(helper, player);
		int[] lit = ForestryBeeKit.effects(helper, apiary);
		apiary.clearContent();
		ForestryBeeKit.edit(helper, apiary, tag -> {
			tag.putIntArray("EffectTime", new int[] {0, 2, 1, 0, 0, 0, 0, 0});
			tag.putInt("Throttle", 0);
		});
		int fuse = litFuse(lit);
		check(helper, fuse >= 0 && lit[fuse - 1] == 0 && lit[fuse] == 2 && lit[fuse + 1] == 12, "the fuse " + Arrays.toString(lit));

		apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(pure("effect_creeper"), null, 20));
		apiary.setItem(ApiaryRule.PRODUCT_SLOT, new ItemStack(ForestryBeeProducts.HONEY_COMB, 3));
		ForestryBeeKit.ticks(helper, apiary, 39);
		helper.assertBlockPresent(ForestryApiary.APIARY, ForestryBeeKit.APIARY);
		ForestryBeeKit.ticks(helper, apiary, 1);
		helper.assertBlockPresent(Blocks.AIR, ForestryBeeKit.APIARY);
		List<ItemEntity> fallen = helper.getEntities(EntityTypes.ITEM);
		List<ItemStack> spilled = fallen.stream().map(entity -> entity.getItem().copy()).toList();
		fallen.forEach(ItemEntity::discard);
		for (Item item : List.of(ForestryBees.QUEEN, ForestryBeeProducts.HONEY_COMB, ForestryApiary.APIARY_ITEM)) {
			int count = spilled.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
			check(helper, count == (item == ForestryBeeProducts.HONEY_COMB ? 3 : 1), "spilled " + spilled);
		}
		helper.succeed();
	}

	/** Where the state of the effects has a lit fuse, -1 for none: a pure creeper queen has two, and either may be the first. */
	private static int litFuse(int[] effects) {
		return effects[1] > 0 ? 1 : effects[EffectRule.SLOT + 1] > 0 ? EffectRule.SLOT + 1 : -1;
	}

	/** Runs a pure queen of this effect until it happens, for at most the 550 firings of her life, each with one chance in twenty. */
	private static void workWithEffect(GameTestHelper helper, ApiaryBlockEntity apiary, String effect, BooleanSupplier happened) {
		apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(pure(effect), null, 20));
		for (int tick = 0; tick < 20 * ApiaryRule.CYCLE_TICKS && !happened.getAsBoolean(); tick++) {
			ForestryBeeKit.ticks(helper, apiary, 1);
		}
	}

	private static Genome pure(String effect) {
		return ForestryBeeKit.with(ForestryBeeKit.hardy("forest"), Gene.EFFECT, effect);
	}

	private static final int CROWD = 30;
	private static final int CROWD_CYCLES = 3;
	/** Ticks the hoppers are given after each cycle: 8 an item, and a brood is at most five with its combs. */
	private static final int CROWD_REST = 80;

	/**
	 * Thirty apiaries side by side, a queen of every species but those that destroy blocks or ask for one of Equivalent
	 * Exchange 2 below, some with no flower, some in a wrong climate and some about to die. Ten have a hopper below. What
	 * each made is counted at once, before the hoppers move it, and must all be there at the end.
	 * <p>
	 * The time of a tick is only logged: it went from 101 to 277 microseconds between runs of the same code, too far
	 * apart for a limit.
	 */
	@GameTest(skyAccess = true, maxTicks = 2 * ForestryBeeKit.LIGHT_TICKS + CROWD_CYCLES * (CROWD_REST + 20))
	public void thirtyApiariesWorkSideBySide(GameTestHelper helper) {
		List<String> species = BeeTables.SPECIES.values().stream()
				.filter(row -> row.jubilanceBlock() == null && !row.template().get("effect").equals("effect_radioactive"))
				.map(BeeTables.Species::id).toList();
		List<ApiaryBlockEntity> apiaries = new ArrayList<>();
		List<TestPlace> places = new ArrayList<>();
		List<BlockPos> hoppers = new ArrayList<>();
		for (int i = 0; i < CROWD; i++) {
			BlockPos pos = new BlockPos(1 + i % 6, 3, 1 + i / 6);
			BeeTables.Species row = BeeTables.SPECIES.get(species.get(i % species.size()));
			boolean wrongClimate = i % 10 == 8;
			places.add(new TestPlace(wrongClimate ? null : Temperature.of(row.temperature()), Humidity.of(row.humidity()), Set.of(), i % 10 != 9));
			apiaries.add(ForestryBeeKit.apiary(helper, pos, places.get(i)));
			if (i % 3 == 0) {
				helper.setBlock(pos.below(), Blocks.HOPPER);
				hoppers.add(pos.below());
			}
			// every second one works in any weather, the others as their species does
			Genome genome = i % 2 == 0 ? ForestryBeeKit.hardy(row.id()) : Genome.template(row.id());
			Genome mate = Genome.template(species.get((i + 1) % species.size()));
			apiaries.get(i).setItem(ApiaryRule.QUEEN_SLOT,
					ForestryBeeKit.queen(ForestryBeeKit.with(genome, Gene.SPEED, "speed_fastest"), mate, i % 5 == 0 ? 2 : 20));
		}
		int[] made = new int[1];
		long[] nanos = new long[1];
		GameTestSequence sequence = helper.startSequence().thenIdle(ForestryBeeKit.LIGHT_TICKS);
		for (int cycle = 0; cycle < CROWD_CYCLES; cycle++) {
			sequence.thenExecute(() -> ForestryBeeKit.atNoon(helper, () -> {
				int before = apiaries.stream().mapToInt(ForestryBeeKit::products).sum();
				long start = System.nanoTime();
				// after the cycle, a tick in which an old queen dies and one with her place empty
				for (int tick = 0; tick < ApiaryRule.CYCLE_TICKS + 2; tick++) {
					apiaries.forEach(apiary -> ForestryBeeKit.ticks(helper, apiary, 1));
				}
				nanos[0] += System.nanoTime() - start;
				made[0] += apiaries.stream().mapToInt(ForestryBeeKit::products).sum() - before;
				// not after the rest: a night or a rain of another test hides the lack of flowers until the next cycle ends
				for (int i = 0; i < CROWD; i++) {
					ForestryBeeKit.checkStatus(helper, apiaries.get(i), expected(helper, apiaries.get(i), places.get(i)));
				}
				checkStopped(helper, apiaries.get(species.indexOf("unweary")), BeeRule.Status.INVALID_BIOME);
				checkStopped(helper, apiaries.get(species.indexOf("industrious")), BeeRule.Status.NO_FLOWER);
			})).thenIdle(CROWD_REST);
		}
		sequence.thenExecute(() -> {
			// one of the old queens, with no hopper below to take her young
			ApiaryBlockEntity majestic = apiaries.get(species.indexOf("majestic"));
			check(helper, majestic.getItem(ApiaryRule.QUEEN_SLOT).isEmpty(), "the old majestic queen did not die");
			checkYoung(helper, majestic, 1, Genome.template("majestic").fertility());
			int inHoppers = hoppers.stream().map(pos -> helper.getBlockEntity(pos, HopperBlockEntity.class))
					.mapToInt(hopper -> IntStream.range(0, hopper.getContainerSize()).map(slot -> hopper.getItem(slot).getCount()).sum()).sum();
			int left = apiaries.stream().mapToInt(ForestryBeeKit::products).sum();
			GoodOldTimes.LOGGER.info("thirtyApiariesWorkSideBySide: {} items, {} through the hoppers, {} us for one tick of all",
					made[0], inHoppers, nanos[0] / 1000 / (CROWD_CYCLES * (ApiaryRule.CYCLE_TICKS + 2)));
			check(helper, inHoppers > 0 && left > 0, inHoppers + " items in the hoppers and " + left + " in the apiaries");
			check(helper, inHoppers + left == made[0], "made " + made[0] + ", there are " + (inHoppers + left));
			apiaries.forEach(ApiaryBlockEntity::clearContent);
		}).thenSucceed();
	}

	/** This status, and a queen who made nothing and is as young as she came. */
	private static void checkStopped(GameTestHelper helper, ApiaryBlockEntity apiary, BeeRule.Status status) {
		ForestryBeeKit.checkStatus(helper, apiary, status);
		BeeData queen = Objects.requireNonNull(ForestryBeeKit.beeIn(apiary, ApiaryRule.QUEEN_SLOT));
		check(helper, queen.health() == 20 && ForestryBeeKit.products(apiary) == 0,
				status + ", but health " + queen.health() + " and " + ForestryBeeKit.products(apiary) + " products");
	}

	/** The one status the bee of this apiary may have at the end of a cycle. */
	private static BeeRule.Status expected(GameTestHelper helper, ApiaryBlockEntity apiary, TestPlace place) {
		BeeData queen = ForestryBeeKit.beeIn(apiary, ApiaryRule.QUEEN_SLOT);
		if (queen == null) {
			return BeeRule.Status.NO_QUEEN;
		}
		ServerLevel level = helper.getLevel();
		boolean dry = !level.getBiome(apiary.getBlockPos()).value().hasPrecipitation();
		BeeRule.Status stopped = BeeRule.working(queen.genome(), ApiaryBlockEntity.worldAround(level, apiary.getBlockPos(), level.dimension(), dry,
				place.temperature(), place.humidity()));
		return stopped != BeeRule.Status.OK || place.flower() ? stopped : BeeRule.Status.NO_FLOWER;
	}

	/** Everything of an apiary that a save must keep, but the combs, which are drawn by chance. */
	private record Moment(BeeRule.Status status, int breedingTime, int throttle, List<Integer> effects, List<ApiaryRule.Young> pending,
			Item queenItem, BeeData queen, BeeData drone, int princesses, int drones) {
		static Moment of(GameTestHelper helper, ApiaryBlockEntity apiary) {
			ApiaryRule rule = apiary.rule();
			return new Moment(rule.status(), rule.breedingTime(), rule.throttle(), Arrays.stream(ForestryBeeKit.effects(helper, apiary)).boxed().toList(),
					rule.pending(), apiary.getItem(ApiaryRule.QUEEN_SLOT).getItem(), ForestryBeeKit.beeIn(apiary, ApiaryRule.QUEEN_SLOT),
					ForestryBeeKit.beeIn(apiary, ApiaryRule.DRONE_SLOT), ForestryBeeKit.products(apiary, ForestryBees.PRINCESS),
					ForestryBeeKit.products(apiary, ForestryBees.DRONE));
		}
	}

	/** Ticks both and compares them after every one. */
	private static void together(GameTestHelper helper, ApiaryBlockEntity saved, ApiaryBlockEntity twin, int ticks) {
		for (int tick = 1; tick <= ticks; tick++) {
			ForestryBeeKit.ticks(helper, saved, 1);
			ForestryBeeKit.ticks(helper, twin, 1);
			checkSame(helper, saved, twin, "tick " + tick);
		}
	}

	private static void checkSame(GameTestHelper helper, ApiaryBlockEntity saved, ApiaryBlockEntity twin, String when) {
		Moment one = Moment.of(helper, saved);
		Moment other = Moment.of(helper, twin);
		check(helper, one.equals(other), when + ": " + one + ", the twin " + other);
	}

	private static ApiaryBlockEntity savedAndLoaded(GameTestHelper helper, ApiaryBlockEntity apiary, ApiaryBlockEntity twin) {
		ApiaryBlockEntity back = ForestryBeeKit.reloaded(helper, apiary, ForestryBeeKit.MILD);
		checkSame(helper, back, twin, "just loaded");
		return back;
	}

	/**
	 * An apiary saved and loaded three times beside a twin that never is: in the mating; in a cycle, with young that
	 * have no room; and in the last cycle of a queen. Pure creeper bees, so the counts of two effects are compared too.
	 */
	@GameTest
	public void flowGoesOnAfterSaveAndLoad(GameTestHelper helper) {
		ApiaryBlockEntity saved = ForestryBeeKit.apiary(helper, new BlockPos(2, 2, 4), ForestryBeeKit.MILD);
		ApiaryBlockEntity twin = ForestryBeeKit.apiary(helper, new BlockPos(6, 2, 4), ForestryBeeKit.MILD);
		Genome bee = pure("effect_creeper");
		for (ApiaryBlockEntity apiary : List.of(saved, twin)) {
			apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.bee(ForestryBees.PRINCESS, bee));
			apiary.setItem(ApiaryRule.DRONE_SLOT, ForestryBeeKit.bee(ForestryBees.DRONE, bee));
		}
		together(helper, saved, twin, 60);
		saved = savedAndLoaded(helper, saved, twin);
		together(helper, saved, twin, ApiaryRule.BREEDING_TICKS - 61);
		ForestryBeeKit.checkSlot(helper, saved, ApiaryRule.QUEEN_SLOT, ForestryBees.PRINCESS, 1);
		together(helper, saved, twin, 1);
		ForestryBeeKit.checkSlot(helper, saved, ApiaryRule.QUEEN_SLOT, ForestryBees.QUEEN, 1);

		together(helper, saved, twin, 310);
		for (ApiaryBlockEntity apiary : List.of(saved, twin)) {
			ForestryBeeKit.fillProducts(apiary, new ItemStack(Items.COBBLESTONE));
			apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(bee, bee, 0));
		}
		together(helper, saved, twin, 2);
		for (ApiaryBlockEntity apiary : List.of(saved, twin)) {
			apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(bee, bee, 2));
		}
		ForestryBeeKit.checkStatus(helper, saved, BeeRule.Status.NO_SPACE);
		saved = savedAndLoaded(helper, saved, twin);
		check(helper, saved.rule().throttle() == 310 && saved.rule().pending().size() == 4,
				"throttle " + saved.rule().throttle() + ", waiting " + saved.rule().pending());
		together(helper, saved, twin, 10);
		check(helper, saved.rule().pending().size() == 4, "the young left without room");
		for (ApiaryBlockEntity apiary : List.of(saved, twin)) {
			ForestryBeeKit.fillProducts(apiary, ItemStack.EMPTY);
		}
		together(helper, saved, twin, 4);
		checkYoung(helper, saved, 1, 3);
		together(helper, saved, twin, ApiaryRule.CYCLE_TICKS - 310);

		check(helper, Objects.requireNonNull(ForestryBeeKit.beeIn(saved, ApiaryRule.QUEEN_SLOT)).health() == 1, "she is not one age from death");
		together(helper, saved, twin, 215);
		saved = savedAndLoaded(helper, saved, twin);
		together(helper, saved, twin, ApiaryRule.CYCLE_TICKS - 215);
		ForestryBeeKit.checkSlot(helper, saved, ApiaryRule.QUEEN_SLOT, ForestryBees.QUEEN, 1);
		together(helper, saved, twin, 1);
		check(helper, saved.getItem(ApiaryRule.QUEEN_SLOT).isEmpty(), "the queen stayed");
		check(helper, saved.rule().pending().isEmpty(), "waiting with room " + saved.rule().pending());
		checkYoung(helper, saved, 2, 6);
		saved.clearContent();
		twin.clearContent();
		helper.succeed();
	}

	private static void checkYoung(GameTestHelper helper, ApiaryBlockEntity apiary, int princesses, int drones) {
		int princessesThere = ForestryBeeKit.products(apiary, ForestryBees.PRINCESS);
		int dronesThere = ForestryBeeKit.products(apiary, ForestryBees.DRONE);
		check(helper, princessesThere == princesses && dronesThere == drones, princessesThere + " princesses and " + dronesThere + " drones");
	}

	/** Both princesses of a hive that gave no drone mate with the drones of other hives, and one of them leaves young. */
	@GameTest
	public void twoPrincessHiveStillBreeds(GameTestHelper helper) {
		List<ItemStack> princesses = hiveWith(helper, "forest", 2);
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, ForestryBeeKit.MILD);
		for (ItemStack princess : princesses) {
			ItemStack drone = hiveWith(helper, "meadows", 1).getLast();
			apiary.setItem(ApiaryRule.QUEEN_SLOT, princess.copy());
			apiary.setItem(ApiaryRule.DRONE_SLOT, drone.copy());
			ForestryBeeKit.ticks(helper, apiary, ApiaryRule.BREEDING_TICKS);
			ForestryBeeKit.checkSlot(helper, apiary, ApiaryRule.QUEEN_SLOT, ForestryBees.QUEEN, 1);
			check(helper, apiary.getItem(ApiaryRule.DRONE_SLOT).isEmpty(), "the drone stayed");
			BeeData queen = Objects.requireNonNull(ForestryBeeKit.beeIn(apiary, ApiaryRule.QUEEN_SLOT));
			check(helper, queen.genome().equals(genome(princess)) && queen.mate().orElseThrow().equals(genome(drone)), "the queen is another");
		}
		Genome queen = genome(princesses.getLast());
		apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.queen(queen, Genome.template("meadows"), 0));
		ForestryBeeKit.ticks(helper, apiary, 1);
		checkYoung(helper, apiary, 1, queen.fertility());
		apiary.clearContent();
		helper.succeed();
	}

	private static Genome genome(ItemStack bee) {
		return Objects.requireNonNull(bee.get(ForestryBees.BEE)).genome();
	}

	/** The two bees of the first hive of this kind that gives that many princesses; one hive in ten gives two. */
	private static List<ItemStack> hiveWith(GameTestHelper helper, String kind, int princesses) {
		for (int hive = 0; hive < 1000; hive++) {
			List<ItemStack> bees = Block.getDrops(ForestryBees.hive(kind).defaultBlockState(), helper.getLevel(),
					helper.absolutePos(ForestryBeeKit.APIARY), null, null, new ItemStack(ForestryBees.SCOOP));
			if (bees.stream().filter(bee -> bee.is(ForestryBees.PRINCESS)).count() == princesses) {
				return bees;
			}
		}
		throw helper.assertionException(Component.literal("no " + kind + " hive with " + princesses + " princesses"));
	}

	/** One tick of a pure effect whose count stands at {@code ticks}. */
	private static int[] apply(GameTestHelper helper, String effect, int[] territory, int ticks) {
		BlockPos apiary = helper.absolutePos(APIARY);
		return BeeEffects.apply(helper.getLevel(), apiary, ForestryBees.levelOf(ForestryBees.TEMPERATURE, helper.getLevel().getBiome(apiary)),
				effect, "effect_none", territory, new int[] {ticks, 0, 0, 0, 0, 0, 0, 0});
	}

	/** Leave with {@link #leave(GameTestHelper, ServerPlayer)} in the same tick. */
	private static ServerPlayer playerAtTheApiary(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		player.snapTo(helper.absoluteVec(Vec3.atBottomCenterOf(APIARY)));
		return player;
	}

	private static void leave(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
	}

	private static void leave(LivingEntity... animals) {
		for (LivingEntity animal : animals) {
			animal.discard();
		}
	}

	private static boolean hasFlower(GameTestHelper helper, String provider) {
		return BeeFlowers.hasFlower(helper.getLevel(), helper.absolutePos(APIARY), provider, area());
	}

	private static boolean grow(GameTestHelper helper, String provider, int flowering, int[] territory) {
		return BeeFlowers.grow(helper.getLevel(), helper.absolutePos(APIARY), provider, flowering, territory);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
