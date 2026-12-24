package com.goodoldtimes.gametest;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.FlaxBlock;
import com.goodoldtimes.redpower.RedPowerPlants;
import com.goodoldtimes.redpower.world.FlaxRule;

import java.util.List;
import java.util.Objects;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the RedPower 2 flax and indigo flower. */
public class RedPowerPlantsGameTests {
	/** The lower block of the flax under test, on farmland. */
	private static final BlockPos PLANT = new BlockPos(3, 2, 3);

	private static final long NOON = 6000L;
	private static final long MIDNIGHT = 18000L;

	/** Side of the empty structure of a gametest. */
	private static final int BOX = 8;

	/** Dry farmland, one block of air and a side face refuse the seed; moist farmland with two blocks of air takes one. */
	@GameTest
	public void seedsNeedMoistFarmlandAndTwoAirBlocks(GameTestHelper helper) {
		ItemStack seeds = new ItemStack(RedPowerPlants.FLAX_SEEDS, 2);
		farmland(helper, 0);
		useOnFarmland(helper, seeds, Direction.UP);
		check(helper, helper.getBlockState(PLANT).isAir() && seeds.getCount() == 2, "dry farmland took the seed");
		farmland(helper, FarmlandBlock.MAX_MOISTURE);
		helper.setBlock(PLANT.above(), Blocks.STONE);
		useOnFarmland(helper, seeds, Direction.UP);
		check(helper, helper.getBlockState(PLANT).isAir() && seeds.getCount() == 2, "a single block of air took the seed");
		helper.setBlock(PLANT.above(), Blocks.AIR);
		useOnFarmland(helper, seeds, Direction.NORTH);
		check(helper, helper.getBlockState(PLANT).isAir() && seeds.getCount() == 2, "a side face took the seed");
		useOnFarmland(helper, seeds, Direction.UP);
		checkFlax(helper, PLANT, FlaxRule.PLANTED);
		check(helper, seeds.getCount() == 1, "planting left " + seeds.getCount() + " of 2 seeds");
		helper.succeed();
	}

	/** One bone meal takes a planted flax to its two blocks; on the grown plant it is refused and not used up. */
	@GameTest(maxTicks = 100)
	public void boneMealGrowsFlaxToTwoBlocks(GameTestHelper helper) {
		farmland(helper, FarmlandBlock.MAX_MOISTURE);
		helper.setBlock(PLANT, flax(FlaxRule.PLANTED));
		ItemStack boneMeal = new ItemStack(Items.BONE_MEAL, 2);
		// the light of the glowstone takes some ticks to arrive: until then the bone meal is refused
		helper.setBlock(PLANT.above().south(), Blocks.GLOWSTONE);
		helper.succeedWhen(() -> {
			use(helper, boneMeal, PLANT, Direction.UP);
			checkFlax(helper, PLANT, FlaxRule.LOWER_HALF);
			checkFlax(helper, PLANT.above(), FlaxRule.UPPER_HALF);
			use(helper, boneMeal, PLANT, Direction.UP);
			use(helper, boneMeal, PLANT.above(), Direction.UP);
			check(helper, boneMeal.getCount() == 1, "one growth left " + boneMeal.getCount() + " of 2 bone meals");
		});
	}

	/** Random ticks take a planted flax through its stages to the two blocks. */
	@GameTest(maxTicks = 100)
	public void randomTicksGrowFlaxToTwoBlocks(GameTestHelper helper) {
		farmland(helper, FarmlandBlock.MAX_MOISTURE);
		helper.setBlock(PLANT, flax(FlaxRule.PLANTED));
		helper.setBlock(PLANT.above().south(), Blocks.GLOWSTONE);
		helper.succeedWhen(() -> {
			randomTicks(helper, 100);
			checkFlax(helper, PLANT, FlaxRule.LOWER_HALF);
			checkFlax(helper, PLANT.above(), FlaxRule.UPPER_HALF);
		});
	}

	/** The open sky at midnight is too dark for flax; the same plant grows under it at noon. */
	@GameTest
	public void flaxWaitsAtNightUnderTheSky(GameTestHelper helper) {
		farmland(helper, FarmlandBlock.MAX_MOISTURE);
		helper.setBlock(PLANT, flax(FlaxRule.PLANTED));
		int sky = helper.getLevel().getBrightness(LightLayer.SKY, helper.absolutePos(PLANT.above()));
		check(helper, sky == 15, "the plant is not under the open sky: " + sky);
		at(helper, MIDNIGHT, () -> randomTicks(helper, 300));
		checkFlax(helper, PLANT, FlaxRule.PLANTED);
		at(helper, NOON, () -> randomTicks(helper, 3000));
		checkFlax(helper, PLANT, FlaxRule.LOWER_HALF);
		helper.succeed();
	}

	/** A torch gives flax its light at midnight. */
	@GameTest(maxTicks = 100)
	public void flaxGrowsAtNightBesideATorch(GameTestHelper helper) {
		farmland(helper, FarmlandBlock.MAX_MOISTURE);
		helper.setBlock(PLANT, flax(FlaxRule.PLANTED));
		helper.setBlock(PLANT.south(), Blocks.STONE);
		helper.setBlock(PLANT.above().south(), Blocks.TORCH);
		// the light of the torch takes some ticks to arrive
		helper.succeedWhen(() -> {
			at(helper, MIDNIGHT, () -> randomTicks(helper, 100));
			checkFlax(helper, PLANT, FlaxRule.LOWER_HALF);
			checkFlax(helper, PLANT.above(), FlaxRule.UPPER_HALF);
		});
	}

	/** Bone meal reads the same light: refused and not used up at midnight under the open sky, taken at noon. */
	@GameTest
	public void flaxRefusesBoneMealAtNightUnderTheSky(GameTestHelper helper) {
		farmland(helper, FarmlandBlock.MAX_MOISTURE);
		helper.setBlock(PLANT, flax(FlaxRule.PLANTED));
		ItemStack boneMeal = new ItemStack(Items.BONE_MEAL, 2);
		at(helper, MIDNIGHT, () -> use(helper, boneMeal, PLANT, Direction.UP));
		checkFlax(helper, PLANT, FlaxRule.PLANTED);
		check(helper, boneMeal.getCount() == 2, "the refusal left " + boneMeal.getCount() + " of 2 bone meals");
		at(helper, NOON, () -> use(helper, boneMeal, PLANT, Direction.UP));
		checkFlax(helper, PLANT, FlaxRule.LOWER_HALF);
		check(helper, boneMeal.getCount() == 1, "one growth left " + boneMeal.getCount() + " of 2 bone meals");
		helper.succeed();
	}

	/**
	 * With the End's sky, the open sky by day gives flax no light and a torch beside it does. In the
	 * End itself, where the sky light is full, flax reads the block light.
	 */
	@GameTest(maxTicks = 100)
	public void flaxInTheEndCountsOnlyBlockLight(GameTestHelper helper) {
		ServerLevel end = Objects.requireNonNull(helper.getLevel().getServer().getLevel(Level.END));
		end.getChunk(0, 0);
		BlockPos ground = end.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(8, 0, 8));
		int endSky = end.getBrightness(LightLayer.SKY, ground.above());
		int endBlock = end.getBrightness(LightLayer.BLOCK, ground.above());
		check(helper, endSky > endBlock, "in the End the sky gives " + endSky + " and the blocks " + endBlock);
		check(helper, FlaxBlock.lightAbove(end, ground) == endBlock, "flax in the End reads " + FlaxBlock.lightAbove(end, ground));

		ServerLevel level = helper.getLevel();
		BlockPos plant = helper.absolutePos(PLANT);
		farmland(helper, FarmlandBlock.MAX_MOISTURE);
		helper.setBlock(PLANT, flax(FlaxRule.PLANTED));
		at(helper, NOON, () -> {
			check(helper, FlaxBlock.lightAbove(level, plant) >= FlaxRule.MIN_LIGHT, "by day the overworld gives " + FlaxBlock.lightAbove(level, plant));
			check(helper, FlaxBlock.lightAbove(level, plant, true) == 0, "the End's sky gives " + FlaxBlock.lightAbove(level, plant, true));
		});
		helper.setBlock(PLANT.south(), Blocks.STONE);
		helper.setBlock(PLANT.above().south(), Blocks.TORCH);
		// the light of the torch takes some ticks to arrive
		helper.succeedWhen(() -> check(helper, FlaxBlock.lightAbove(level, plant, true) >= FlaxRule.MIN_LIGHT,
				"with a torch the End gives " + FlaxBlock.lightAbove(level, plant, true)));
	}

	/** Breaking the lower half takes the upper with it, and each drops at least one string. */
	@GameTest
	public void grownFlaxDropsStringFromBothHalves(GameTestHelper helper) {
		grown(helper);
		helper.getLevel().destroyBlock(helper.absolutePos(PLANT), true);
		check(helper, helper.getBlockState(PLANT.above()).isAir(), "the upper half stayed up");
		int strings = dropped(helper, Items.STRING);
		check(helper, strings >= 2 && strings <= 6, "the two halves dropped " + strings + " string");
		helper.succeed();
	}

	/** Fortune III on the tool gives more string than the 3 a half gives at most without it, and never more than 6. */
	@GameTest
	public void fortuneGivesMoreString(GameTestHelper helper) {
		grown(helper);
		ServerLevel level = helper.getLevel();
		ItemStack hoe = new ItemStack(Items.DIAMOND_HOE);
		hoe.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), 3);
		int plain = 0;
		int fortunate = 0;
		for (int roll = 0; roll < 500; roll++) {
			plain = Math.max(plain, stringOfOneRoll(helper, ItemStack.EMPTY));
			fortunate = Math.max(fortunate, stringOfOneRoll(helper, hoe));
		}
		check(helper, plain == 3 && fortunate == 6, "at most " + plain + " string by hand and " + fortunate + " with Fortune III");
		helper.succeed();
	}

	/** Without the lower half the upper breaks and drops; without the upper the lower stays. */
	@GameTest
	public void upperHalfBreaksWithoutTheLower(GameTestHelper helper) {
		grown(helper);
		helper.setBlock(PLANT, Blocks.AIR);
		check(helper, helper.getBlockState(PLANT.above()).isAir(), "the upper half stayed up");
		check(helper, dropped(helper, Items.STRING) >= 1, "the upper half dropped no string");
		grown(helper);
		helper.setBlock(PLANT.above(), Blocks.AIR);
		checkFlax(helper, PLANT, FlaxRule.LOWER_HALF);
		helper.succeed();
	}

	/** A block over a growing flax breaks it; over a lower half it does not. */
	@GameTest
	public void youngFlaxBreaksWhenCovered(GameTestHelper helper) {
		farmland(helper, FarmlandBlock.MAX_MOISTURE);
		helper.setBlock(PLANT, flax(2));
		helper.setBlock(PLANT.above(), Blocks.STONE);
		check(helper, helper.getBlockState(PLANT).isAir(), "the covered flax is " + helper.getBlockState(PLANT));
		helper.setBlock(PLANT, flax(FlaxRule.LOWER_HALF));
		helper.setBlock(PLANT.above(), Blocks.GLASS);
		checkFlax(helper, PLANT, FlaxRule.LOWER_HALF);
		helper.succeed();
	}

	/** An indigo flower alone in the crafting grid makes two indigo dyes. */
	@GameTest
	public void indigoFlowerCraftsTwoDye(GameTestHelper helper) {
		CraftingInput input = CraftingInput.of(1, 1, List.of(new ItemStack(RedPowerPlants.INDIGO_FLOWER_ITEM)));
		ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
		check(helper, result.is(RedPowerPlants.INDIGO_DYE) && result.getCount() == 2, "the flower gives " + result);
		helper.succeed();
	}

	/** The dye turns a white sheep blue and is used up; a blue sheep takes no second one. */
	@GameTest
	public void indigoDyeDyesASheepBlue(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack dye = new ItemStack(RedPowerPlants.INDIGO_DYE, 2);
		player.setItemInHand(InteractionHand.MAIN_HAND, dye);
		Sheep sheep = helper.spawnWithNoFreeWill(EntityTypes.SHEEP, PLANT);
		sheep.setColor(DyeColor.WHITE);
		player.interactOn(sheep, InteractionHand.MAIN_HAND, Vec3.ZERO);
		check(helper, sheep.getColor() == DyeColor.BLUE, "the sheep is " + sheep.getColor());
		player.interactOn(sheep, InteractionHand.MAIN_HAND, Vec3.ZERO);
		check(helper, dye.getCount() == 1, dye.getCount() + " of 2 dyes left");
		helper.succeed();
	}

	/**
	 * One patch of the plains' placed feature, as its data says it (what comes after the biome
	 * filter: the tries, their spread and the air filter), around the centre of a floor of grass with
	 * a stone block in every second cell: flowers come up on the grass only.
	 */
	@GameTest
	public void indigoFlowerFeaturePlacesFlowersOnGrass(GameTestHelper helper) {
		for (int x = 0; x < BOX; x++) {
			for (int z = 0; z < BOX; z++) {
				helper.setBlock(new BlockPos(x, PLANT.getY() - 1, z), (x + z) % 2 == 0 ? Blocks.GRASS_BLOCK : Blocks.STONE);
			}
		}
		ServerLevel level = helper.getLevel();
		PlacedFeature plains = level.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE)
				.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, GoodOldTimes.id("indigo_flower_plains"))).value();
		List<PlacementModifier> steps = plains.placement();
		int biome = 0;
		while (!(steps.get(biome) instanceof BiomeFilter)) {
			biome++;
		}
		PlacedFeature patch = new PlacedFeature(plains.feature(), steps.subList(biome + 1, steps.size()));
		check(helper, patch.place(level, level.getChunkSource().getGenerator(), RandomSource.create(56L), helper.absolutePos(PLANT)), "nothing placed");
		int flowers = 0;
		// the patch reaches past the structure: what fell outside is taken away, for the neighbouring tests
		for (BlockPos pos : BlockPos.betweenClosed(PLANT.offset(-BOX, -BOX, -BOX), PLANT.offset(BOX, BOX, BOX))) {
			if (!helper.getBlockState(pos).is(RedPowerPlants.INDIGO_FLOWER)) {
				continue;
			}
			if (pos.getX() < 0 || pos.getX() >= BOX || pos.getZ() < 0 || pos.getZ() >= BOX || pos.getY() < 0 || pos.getY() >= BOX) {
				helper.setBlock(pos, Blocks.AIR);
				continue;
			}
			BlockState ground = helper.getBlockState(pos.below());
			check(helper, ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.DIRT), "a flower at " + pos + " stands on " + ground);
			flowers++;
		}
		check(helper, flowers > 0, "no flower on the grass");
		helper.succeed();
	}

	/** Bone meal on a floor of grass in the plains, up to 200 times, brings up an indigo flower at least once. */
	@GameTest
	public void boneMealOnGrassCanPlantIndigoFlower(GameTestHelper helper) {
		helper.setBiome(Biomes.PLAINS);
		// high in the structure, so the bone meal does not spread to the ground around it
		int floor = 4;
		for (int x = 0; x < BOX; x++) {
			for (int z = 0; z < BOX; z++) {
				helper.setBlock(new BlockPos(x, floor, z), Blocks.GRASS_BLOCK);
			}
		}
		int flowers = 0;
		for (int round = 0; round < 200 && flowers == 0; round++) {
			use(helper, new ItemStack(Items.BONE_MEAL), new BlockPos(BOX / 2, floor, BOX / 2), Direction.UP);
			for (BlockPos pos : BlockPos.betweenClosed(0, floor + 1, 0, BOX - 1, floor + 2, BOX - 1)) {
				if (helper.getBlockState(pos).is(RedPowerPlants.INDIGO_FLOWER)) {
					flowers++;
				}
				helper.setBlock(pos, Blocks.AIR);
			}
		}
		check(helper, flowers > 0, "200 bone meals planted no indigo flower");
		helper.succeed();
	}

	/** In 2000 rolls short grass and fern give flax seeds about once in 24, and never to shears. */
	@GameTest
	public void shortGrassCanDropFlaxSeeds(GameTestHelper helper) {
		for (Block plant : List.of(Blocks.SHORT_GRASS, Blocks.FERN)) {
			int seeds = seedsIn2000Rolls(helper, plant, ItemStack.EMPTY);
			check(helper, seeds >= 50 && seeds <= 120, plant + " gave " + seeds + " flax seeds in 2000 rolls, not about 83");
			int sheared = seedsIn2000Rolls(helper, plant, new ItemStack(Items.SHEARS));
			check(helper, sheared == 0, plant + " gave " + sheared + " flax seeds to shears");
		}
		helper.succeed();
	}

	private static int seedsIn2000Rolls(GameTestHelper helper, Block plant, ItemStack tool) {
		ServerLevel level = helper.getLevel();
		LootTable table = level.getServer().reloadableRegistries().getLootTable(plant.getLootTable().orElseThrow());
		LootParams params = new LootParams.Builder(level)
				.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(helper.absolutePos(PLANT)))
				.withParameter(LootContextParams.BLOCK_STATE, plant.defaultBlockState())
				.withParameter(LootContextParams.TOOL, tool)
				.create(LootContextParamSets.BLOCK);
		RandomSource random = RandomSource.create(24L);
		int seeds = 0;
		for (int roll = 0; roll < 2000; roll++) {
			seeds += count(table.getRandomItems(params, random), RedPowerPlants.FLAX_SEEDS);
		}
		return seeds;
	}

	/** Runs {@code action} at {@code time} and sets the clock back at once: the tests running beside this one share it. */
	private static void at(GameTestHelper helper, long time, Runnable action) {
		long before = helper.getLevel().getOverworldClockTime();
		setTime(helper, time);
		try {
			action.run();
		} finally {
			setTime(helper, before);
		}
	}

	/** The clock, and the darkness of the sky, which the level would otherwise work out only on its next tick. */
	private static void setTime(GameTestHelper helper, long time) {
		helper.setTime(time);
		helper.getLevel().environmentAttributes().invalidateTickCache();
		helper.getLevel().updateSkyBrightness();
	}

	private static void randomTicks(GameTestHelper helper, int ticks) {
		ServerLevel level = helper.getLevel();
		BlockPos plant = helper.absolutePos(PLANT);
		for (int tick = 0; tick < ticks; tick++) {
			level.getBlockState(plant).randomTick(level, plant, level.getRandom());
		}
	}

	private static void farmland(GameTestHelper helper, int moisture) {
		helper.setBlock(PLANT.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, moisture));
	}

	/** A grown flax on moist farmland. */
	private static void grown(GameTestHelper helper) {
		farmland(helper, FarmlandBlock.MAX_MOISTURE);
		helper.setBlock(PLANT, flax(FlaxRule.LOWER_HALF));
		helper.setBlock(PLANT.above(), flax(FlaxRule.UPPER_HALF));
	}

	private static BlockState flax(int age) {
		return RedPowerPlants.FLAX.defaultBlockState().setValue(FlaxBlock.AGE, age);
	}

	private static void useOnFarmland(GameTestHelper helper, ItemStack held, Direction face) {
		use(helper, held, PLANT.below(), face);
	}

	private static void use(GameTestHelper helper, ItemStack held, BlockPos pos, Direction face) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		BlockPos absolute = helper.absolutePos(pos);
		held.useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, held,
				new BlockHitResult(Vec3.atCenterOf(absolute), face, absolute, false)));
	}

	/** The string one roll of the lower half's drops gives. */
	private static int stringOfOneRoll(GameTestHelper helper, ItemStack tool) {
		return count(Block.getDrops(helper.getBlockState(PLANT), helper.getLevel(), helper.absolutePos(PLANT), null, null, tool), Items.STRING);
	}

	private static int count(List<ItemStack> stacks, Item item) {
		return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	/** How many of {@code item} lie around the plant. */
	private static int dropped(GameTestHelper helper, Item item) {
		return count(helper.getEntities(EntityTypes.ITEM, PLANT, 3.0).stream().map(ItemEntity::getItem).toList(), item);
	}

	private static void checkFlax(GameTestHelper helper, BlockPos pos, int age) {
		check(helper, helper.getBlockState(pos).equals(flax(age)), "no flax of age " + age + " at " + pos + " but " + helper.getBlockState(pos));
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
