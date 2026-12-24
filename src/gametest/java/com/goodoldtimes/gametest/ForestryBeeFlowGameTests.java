package com.goodoldtimes.gametest;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.ApiaryBlockEntity;
import com.goodoldtimes.forestry.BeeData;
import com.goodoldtimes.forestry.BeeEffects;
import com.goodoldtimes.forestry.BeeFlowers;
import com.goodoldtimes.forestry.BeeTracker;
import com.goodoldtimes.forestry.CentrifugeBlockEntity;
import com.goodoldtimes.forestry.ForestryBeeProducts;
import com.goodoldtimes.forestry.ForestryBees;
import com.goodoldtimes.forestry.ForestryWorkshop;
import com.goodoldtimes.forestry.apiculture.ApiaryRule;
import com.goodoldtimes.forestry.apiculture.BeeRule;
import com.goodoldtimes.forestry.apiculture.Genome;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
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
		setBiome(helper, Biomes.DESERT);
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
		helper.setBiome(Biomes.FOREST);
		helper.setBlock(hopper.below(), ForestryWorkshop.CENTRIFUGE);
		CentrifugeBlockEntity centrifuge = helper.getBlockEntity(hopper.below(), CentrifugeBlockEntity.class);
		helper.setBlock(hopper, Blocks.HOPPER);
		BlockPos flower = ForestryBeeKit.APIARY.offset(2, 0, -2);
		helper.setBlock(flower.below(), Blocks.GRASS_BLOCK);
		helper.setBlock(flower, Blocks.POPPY);
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, null);
		List<ItemStack> bees = forestBeesFromAHive(helper);
		apiary.setItem(ApiaryRule.QUEEN_SLOT, bees.getFirst());
		apiary.setItem(ApiaryRule.DRONE_SLOT, bees.getLast());
		BeeTracker tracker = BeeTracker.get(helper.getLevel());
		int queens = tracker.queens();
		helper.startSequence().thenIdle(ForestryBeeKit.LIGHT_TICKS)
				.thenWaitUntil(() -> check(helper, apiary.getItem(ApiaryRule.QUEEN_SLOT).is(ForestryBees.QUEEN), "still no queen"))
				.thenExecute(() -> {
					check(helper, helper.getTick() >= ApiaryRule.BREEDING_TICKS, "mated by tick " + helper.getTick());
					check(helper, apiary.getItem(ApiaryRule.DRONE_SLOT).isEmpty(), "the drone stayed");
					check(helper, tracker.queens() > queens, "the queen is not in the record");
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
		return Objects.requireNonNull(bee.get(ForestryBees.BEE)).genome().species();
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
		check(helper, tracker.species().contains("forest"), "no forest bee in the record");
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
