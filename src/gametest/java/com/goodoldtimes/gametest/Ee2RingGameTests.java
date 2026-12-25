package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.goodoldtimes.ee2.CovalenceRepairRecipe;
import com.goodoldtimes.ee2.Ee2Bag;
import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Elements;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.Ee2Passive;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.Ee2Rings;
import com.goodoldtimes.ee2.LootBallEntity;
import com.goodoldtimes.ee2.LootBallItem;
import com.goodoldtimes.ee2.area.Shape.Look;
import com.goodoldtimes.ee2.element.ElementComponents;
import com.goodoldtimes.ee2.element.EssenceEntity;
import com.goodoldtimes.ee2.element.HotbarGift.Lift;
import com.goodoldtimes.ee2.element.PyrokinesisEntity;
import com.goodoldtimes.ee2.element.WindEssenceEntity;
import com.goodoldtimes.ee2.power.HotbarTicker;
import com.goodoldtimes.ee2.power.Ee2HotbarItem;
import com.goodoldtimes.ee2.power.PowerPayer;
import com.goodoldtimes.ee2.ring.ArcaneRingItem.Mode;
import com.goodoldtimes.ee2.ring.ArcaneRingItem;
import com.goodoldtimes.ee2.ring.GrimArrowEntity;
import com.goodoldtimes.ee2.ring.Harvest;
import com.goodoldtimes.ee2.ring.Harvest.Garden;
import com.goodoldtimes.ee2.ring.RepairTalismanItem;
import com.goodoldtimes.ee2.ring.RepairTalismanItem.Mending;
import com.goodoldtimes.ee2.ring.SwitchedItem;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow.Pickup;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.saveddata.WeatherData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the rings of Equivalent Exchange 2. */
public class Ee2RingGameTests {
	private static final Logger LOGGER = LoggerFactory.getLogger(Ee2RingGameTests.class);
	/** Room around the tests that reach past their structure. */
	private static final int PADDING = 16;
	/** Where the scans of the plant tests are centred. */
	private static final BlockPos CENTRE = new BlockPos(4, 3, 4);

	/** Draws the test decides, and which were asked for. */
	private static final class Draws implements RandomSource {
		private final RandomSource other = RandomSource.create(7);
		private final IntUnaryOperator ints;
		private final float luck;
		private final List<Integer> asked = new ArrayList<>();

		private Draws(IntUnaryOperator ints, float luck) {
			this.ints = ints;
			this.luck = luck;
		}

		@Override
		public int nextInt(int bound) {
			asked.add(bound);
			return Math.min(ints.applyAsInt(bound), bound - 1);
		}

		@Override
		public float nextFloat() {
			return luck;
		}

		@Override
		public RandomSource fork() {
			return other.fork();
		}

		@Override
		public PositionalRandomFactory forkPositional() {
			return other.forkPositional();
		}

		@Override
		public void setSeed(long seed) {
			other.setSeed(seed);
		}

		@Override
		public int nextInt() {
			return other.nextInt();
		}

		@Override
		public long nextLong() {
			return other.nextLong();
		}

		@Override
		public boolean nextBoolean() {
			return other.nextBoolean();
		}

		@Override
		public double nextDouble() {
			return other.nextDouble();
		}

		@Override
		public double nextGaussian() {
			return other.nextGaussian();
		}
	}

	private static Draws always() {
		return new Draws(bound -> 0, 0.5F);
	}

	private static Draws never() {
		return new Draws(bound -> bound - 1, 0.5F);
	}

	/** A garden that ends at the walls of the structure. */
	private static Garden garden(GameTestHelper helper, RandomSource random) {
		AABB bounds = helper.getBounds();
		return new Garden(helper.getLevel(), pos -> bounds.contains(Vec3.atCenterOf(pos)), random, Garden.BAND_SMOKES);
	}

	/** What one tick of growth asks for around one block, and leaves in its place. */
	private static void growOne(GameTestHelper helper, BlockState state, BlockPos seen, Block expected, Integer... asked) {
		helper.setBlock(CENTRE, state);
		Draws draws = always();
		Harvest.grow(garden(helper, draws), helper.absolutePos(CENTRE));
		BlockState left = helper.getBlockState(seen);
		check(helper, left.is(expected), state + " left " + left);
		check(helper, draws.asked.equals(List.of(asked)), state + " asked for " + draws.asked);
		helper.setBlock(seen, Blocks.AIR);
		helper.setBlock(CENTRE, Blocks.AIR);
	}

	@GameTest
	public void eachPlantGrowsByItsOwnChance(GameTestHelper helper) {
		clear(helper);
		growOne(helper, Blocks.GRASS_BLOCK.defaultBlockState(), CENTRE.above(), Blocks.SHORT_GRASS, 4000);
		growOne(helper, Blocks.DIRT.defaultBlockState(), CENTRE, Blocks.GRASS_BLOCK, 800);
		growOne(helper, Blocks.WHEAT.defaultBlockState(), CENTRE, Blocks.WHEAT, 600);
		growOne(helper, Blocks.CARROTS.defaultBlockState(), CENTRE, Blocks.CARROTS, 600);
		growOne(helper, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7), CENTRE, Blocks.WHEAT);
		growOne(helper, Blocks.DANDELION.defaultBlockState(), CENTRE, Blocks.DANDELION, 2);
		helper.succeed();
	}

	/** The scan rises, so the block a cane has just grown grows in its turn, up to five. */
	@GameTest
	public void aCaneGrowsSeveralBlocksInOneScan(GameTestHelper helper) {
		clear(helper);
		helper.setBlock(new BlockPos(4, 1, 4), Blocks.SUGAR_CANE);
		Draws draws = always();
		Harvest.grow(garden(helper, draws), helper.absolutePos(CENTRE));
		check(helper, stalk(helper, Blocks.SUGAR_CANE) == 5, "cane of " + stalk(helper, Blocks.SUGAR_CANE));
		check(helper, draws.asked.equals(List.of(600, 8, 600, 8, 600, 8, 600, 8)), "asked for " + draws.asked);
		helper.succeed();
	}

	@GameTest
	public void aFlowerSpreadsWestAndElseNorthOverGrass(GameTestHelper helper) {
		clear(helper);
		BlockPos ground = CENTRE.below();
		// Soil the flower stands on, and which itself never changes.
		helper.setBlock(ground, Blocks.COARSE_DIRT);
		helper.setBlock(ground.north(), Blocks.GRASS_BLOCK);
		helper.setBlock(CENTRE, Blocks.POPPY);
		// Only the flower is in the scan's luck: the grass would sprout into the flower's room.
		Draws north = new Draws(bound -> bound == 4000 ? 1 : 0, 0.5F);
		Harvest.grow(garden(helper, north), helper.absolutePos(CENTRE));
		check(helper, helper.getBlockState(CENTRE.north()).is(Blocks.POPPY), "nothing spread north, asked for " + north.asked);
		check(helper, north.asked.contains(1800) && !north.asked.contains(800), "asked for " + north.asked);
		helper.setBlock(CENTRE.north(), Blocks.AIR);
		helper.setBlock(ground.north(), Blocks.STONE);
		helper.setBlock(ground.west(), Blocks.GRASS_BLOCK);
		Draws west = new Draws(bound -> bound == 4000 ? 1 : 0, 0.5F);
		Harvest.grow(garden(helper, west), helper.absolutePos(CENTRE));
		check(helper, helper.getBlockState(CENTRE.west()).is(Blocks.POPPY), "nothing spread west, asked for " + west.asked);
		check(helper, west.asked.contains(800) && !west.asked.contains(1800), "asked for " + west.asked);
		helper.succeed();
	}

	@GameTest
	public void withoutLuckNothingGrows(GameTestHelper helper) {
		clear(helper);
		helper.setBlock(new BlockPos(2, 2, 2), Blocks.WHEAT);
		helper.setBlock(new BlockPos(4, 2, 4), Blocks.CACTUS);
		helper.setBlock(new BlockPos(6, 2, 6), Blocks.DIRT);
		Harvest.grow(garden(helper, never()), helper.absolutePos(CENTRE));
		check(helper, helper.getBlockState(new BlockPos(2, 2, 2)).getValue(CropBlock.AGE) == 0, "the wheat grew");
		check(helper, helper.getBlockState(new BlockPos(4, 3, 4)).isAir(), "the cactus grew");
		check(helper, helper.getBlockState(new BlockPos(6, 2, 6)).is(Blocks.DIRT), "the dirt turned green");
		helper.succeed();
	}

	/** Reaps with the given luck; how many of the item fell. */
	private static int reap(GameTestHelper helper, float luck, Item item) {
		Harvest.reap(garden(helper, new Draws(bound -> bound - 1, luck)), helper.absolutePos(CENTRE));
		List<ItemEntity> fallen = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1.0));
		int count = fallen.stream().filter(drop -> drop.getItem().is(item)).mapToInt(drop -> drop.getItem().getCount()).sum();
		fallen.forEach(ItemEntity::discard);
		return count;
	}

	@GameTest
	public void whatIsReapedDropsTwiceWithLuck(GameTestHelper helper) {
		clear(helper);
		for (Block flower : List.of(Blocks.DANDELION, Blocks.RED_MUSHROOM)) {
			for (float luck : new float[] {0.05F, 0.06F}) {
				helper.setBlock(CENTRE, flower);
				int fallen = reap(helper, luck, flower.asItem());
				check(helper, fallen == (luck > 0.05F ? 1 : 2), flower + " dropped " + fallen + " at " + luck);
				check(helper, helper.getBlockState(CENTRE).isAir(), flower + " stands");
			}
		}
		helper.setBlock(CENTRE, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7));
		int wheat = reap(helper, 0.05F, Items.WHEAT);
		check(helper, wheat == 2 && helper.getBlockState(CENTRE).isAir(), "wheat dropped " + wheat);
		helper.setBlock(CENTRE, Blocks.WHEAT);
		int young = reap(helper, 0.05F, Items.WHEAT_SEEDS);
		check(helper, young == 0 && helper.getBlockState(CENTRE).is(Blocks.WHEAT), "young wheat was reaped");
		helper.succeed();
	}

	/** A cane is cut above its lowest block, a cactus at the root; what stood above falls once. */
	@GameTest
	public void aStalkOfFiveIsCutAndOneOfFourIsNot(GameTestHelper helper) {
		clear(helper);
		for (Block stalk : List.of(Blocks.SUGAR_CANE, Blocks.CACTUS)) {
			boolean cane = stalk == Blocks.SUGAR_CANE;
			raise(helper, stalk, 4);
			int none = reap(helper, 0.25F, stalk.asItem());
			check(helper, none == 0 && stalk(helper, stalk) == 4, stalk + " of four dropped " + none);
			raise(helper, stalk, 5);
			int lucky = reap(helper, 0.25F, stalk.asItem());
			check(helper, lucky == (cane ? 5 : 6) && stalk(helper, stalk) == (cane ? 1 : 0), stalk + " dropped " + lucky + ", left " + stalk(helper, stalk));
			raise(helper, stalk, 5);
			int plain = reap(helper, 0.26F, stalk.asItem());
			check(helper, plain == (cane ? 4 : 5), stalk + " dropped " + plain);
			clear(helper);
		}
		helper.succeed();
	}

	/** Two stalks in one column, four blocks apart: the cane drops all the same, and what lies between them stays. */
	@GameTest
	public void whatLiesBetweenTwoStalksIsNotCut(GameTestHelper helper) {
		clear(helper);
		BlockPos low = new BlockPos(4, 1, 4);
		for (Block stalk : List.of(Blocks.SUGAR_CANE, Blocks.CACTUS)) {
			boolean cane = stalk == Blocks.SUGAR_CANE;
			for (Block between : List.of(Blocks.CHEST, Blocks.AIR)) {
				put(helper, low, stalk);
				put(helper, low.above(), between);
				put(helper, low.above(2), Blocks.STONE);
				put(helper, low.above(4), stalk);
				if (between == Blocks.CHEST) {
					helper.getBlockEntity(low.above(), ChestBlockEntity.class).setItem(3, new ItemStack(Items.DIAMOND, 5));
				}
				int fallen = reap(helper, 0.26F, stalk.asItem());
				String what = stalk + " over " + between;
				check(helper, fallen == 1, what + " dropped " + fallen);
				check(helper, helper.getBlockState(low.above()).is(between) && helper.getBlockState(low.above(2)).is(Blocks.STONE), what + ": a block is gone");
				check(helper, helper.getBlockState(low.above(4)).is(stalk) && helper.getBlockState(low).is(cane ? stalk : Blocks.AIR), what + ": the wrong stalk was cut");
				if (between == Blocks.CHEST) {
					ItemStack kept = helper.getBlockEntity(low.above(), ChestBlockEntity.class).getItem(3);
					check(helper, kept.is(Items.DIAMOND) && kept.getCount() == 5, what + ": the chest holds " + kept);
					helper.getBlockEntity(low.above(), ChestBlockEntity.class).clearContent();
				}
				clear(helper);
			}
		}
		helper.succeed();
	}

	/** A cane on soil that lies over another cane: the soil stays, and the upper cane comes down once each time it has grown. */
	@GameTest
	public void aCaneOverTheSoilOfAnotherFallsOnce(GameTestHelper helper) {
		clear(helper);
		BlockPos low = new BlockPos(4, 1, 4);
		put(helper, low, Blocks.SUGAR_CANE);
		put(helper, low.above(), Blocks.DIRT);
		for (int growth = 0; growth < 2; growth++) {
			for (int y = 2; y <= 4; y++) {
				put(helper, low.above(y), Blocks.SUGAR_CANE);
			}
			int first = reap(helper, 0.26F, Items.SUGAR_CANE);
			check(helper, first == 4, "the cut and the three canes above it dropped " + first);
			check(helper, helper.getBlockState(low).is(Blocks.SUGAR_CANE) && helper.getBlockState(low.above()).is(Blocks.DIRT), "the soil or the lower cane is gone");
			for (int y = 2; y <= 4; y++) {
				check(helper, helper.getBlockState(low.above(y)).isAir(), "the upper cane stands at " + y);
			}
			int second = reap(helper, 0.26F, Items.SUGAR_CANE);
			check(helper, second == 0, "with nothing grown it dropped " + second);
		}
		helper.succeed();
	}

	private static void put(GameTestHelper helper, BlockPos pos, Block block) {
		helper.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
	}

	private static void raise(GameTestHelper helper, Block stalk, int height) {
		for (int y = 1; y <= height; y++) {
			helper.setBlock(new BlockPos(4, y, 4), stalk.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	private static int stalk(GameTestHelper helper, Block stalk) {
		int height = 0;
		while (helper.getBlockState(new BlockPos(4, 1 + height, 4)).is(stalk)) {
			height++;
		}
		return height;
	}

	@GameTest
	public void oneFertilisingIsPaidOnce(GameTestHelper helper) {
		clear(helper);
		helper.setBlock(new BlockPos(2, 2, 4), Blocks.FARMLAND);
		helper.setBlock(new BlockPos(2, 3, 4), Blocks.WHEAT);
		helper.setBlock(new BlockPos(4, 2, 4), Blocks.COARSE_DIRT);
		helper.setBlock(new BlockPos(4, 3, 4), Blocks.DANDELION);
		helper.setBlock(new BlockPos(6, 1, 4), Blocks.SUGAR_CANE);
		int[] asked = new int[2];
		Garden garden = garden(helper, never());
		Harvest.fertilise(garden, helper.absolutePos(CENTRE), () -> {
			asked[0]++;
			return false;
		}, () -> asked[1]++);
		check(helper, asked[0] == 3 && asked[1] == 0, "unpaid: asked " + asked[0] + ", flashed " + asked[1]);
		check(helper, helper.getBlockState(new BlockPos(3, 3, 4)).isAir(), "the flower spread unpaid");
		Harvest.fertilise(garden, helper.absolutePos(CENTRE), () -> ++asked[0] > 0, () -> asked[1]++);
		check(helper, asked[0] == 4 && asked[1] == 0, "a crop paid first: asked " + asked[0] + ", flashed " + asked[1]);
		check(helper, helper.getBlockState(new BlockPos(2, 3, 4)).getValue(CropBlock.AGE) == 1, "the wheat did not grow by one");
		check(helper, helper.getBlockState(new BlockPos(3, 3, 4)).is(Blocks.DANDELION), "the flower did not spread");
		check(helper, helper.getBlockState(new BlockPos(6, 5, 4)).is(Blocks.SUGAR_CANE) && helper.getBlockState(new BlockPos(6, 6, 4)).isAir(),
				"the cane is not five high");
		helper.setBlock(new BlockPos(2, 3, 4), Blocks.AIR);
		Harvest.fertilise(garden, helper.absolutePos(CENTRE), () -> true, () -> asked[1]++);
		check(helper, asked[1] == 1, "a flower paid first: flashed " + asked[1]);
		helper.succeed();
	}

	/** The sapling is far from the centre, past the reach of the other plants. */
	@GameTest(padding = PADDING, skyAccess = true)
	public void aFertilisedSaplingIsATreeOneTimeInFour(GameTestHelper helper) {
		clear(helper);
		BlockPos soil = new BlockPos(4, 1, 4);
		helper.setBlock(soil, Blocks.DIRT);
		helper.setBlock(soil.above(), Blocks.OAK_SAPLING);
		BlockPos centre = helper.absolutePos(soil.above()).offset(12, 0, 0);
		Harvest.fertilise(garden(helper, new Draws(bound -> bound == 100 ? 25 : 0, 0.5F)), centre, () -> true, () -> {
		});
		check(helper, helper.getBlockState(soil.above()).equals(Blocks.OAK_SAPLING.defaultBlockState()), "grew at 25 of 100");
		Harvest.fertilise(garden(helper, new Draws(bound -> bound == 100 ? 24 : RandomSource.create().nextInt(bound), 0.5F)), centre, () -> true, () -> {
		});
		check(helper, helper.getBlockState(soil.above()).is(Blocks.OAK_LOG), "at 24 of 100 there is " + helper.getBlockState(soil.above()));
		helper.succeed();
	}

	/** Every crop of a full 31 blocks to each side costs a look; the time goes to the log. */
	@GameTest
	public void theWholeFertilisingIsMeasured(GameTestHelper helper) {
		clear(helper);
		for (int run = 0; run < 3; run++) {
			long start = System.nanoTime();
			Harvest.fertilise(garden(helper, never()), helper.absolutePos(CENTRE), () -> false, () -> {
			});
			LOGGER.info("fertilise scan of 31^3, run {}: {} us", run, (System.nanoTime() - start) / 1000);
		}
		helper.succeed();
	}

	@GameTest
	public void aClickOnEachSoilPlantsItsOwn(GameTestHelper helper) {
		clear(helper);
		int floor = 2;
		fill(helper, floor, Blocks.FARMLAND);
		check(helper, plant(helper, floor, Items.WHEAT_SEEDS, Look.DOWN) == 64, "wheat");
		check(helper, count(helper, floor + 1, Blocks.WHEAT) == 64, "wheat stands " + count(helper, floor + 1, Blocks.WHEAT));
		clear(helper);
		fill(helper, floor, Blocks.SAND);
		check(helper, plant(helper, floor, Items.CACTUS, Look.DOWN) == 1, "a cactus in the middle only");
		check(helper, helper.getBlockState(new BlockPos(4, floor + 1, 4)).is(Blocks.CACTUS), "no cactus in the middle");
		clear(helper);
		// Looking west the middle of the grid is five blocks away, out of the structure, and its edge is the click.
		fill(helper, floor, Blocks.SAND);
		check(helper, plant(helper, floor, Items.CACTUS, Look.WEST) == 1, "a cactus at the click");
		clear(helper);
		fill(helper, floor, Blocks.DIRT);
		helper.setBlock(new BlockPos(0, floor + 1, 0), Blocks.SHORT_GRASS);
		check(helper, plant(helper, floor, Items.BIRCH_SAPLING, Look.DOWN) == 4, "a sapling every four blocks");
		check(helper, helper.getBlockState(new BlockPos(0, floor + 1, 0)).is(Blocks.BIRCH_SAPLING), "the grass was not replaced");
		clear(helper);
		fill(helper, floor, Blocks.DIRT);
		check(helper, plant(helper, floor, Items.JUNGLE_SAPLING, Look.DOWN) == 0, "the jungle sapling is never planted");
		helper.setBlock(new BlockPos(5, floor, 4), Blocks.WATER);
		check(helper, plant(helper, floor, Items.SUGAR_CANE, Look.DOWN) == 4, "cane beside the water only");
		clear(helper);
		helper.succeed();
	}

	/** Plants at the middle of the floor, paying with {@code seed} alone; how many were paid. */
	private static int plant(GameTestHelper helper, int floor, Item seed, Look look) {
		int[] paid = new int[1];
		Harvest.plant(garden(helper, never()), helper.absolutePos(new BlockPos(4, floor, 4)), look, item -> {
			if (item == seed) {
				paid[0]++;
			}
			return item == seed;
		});
		return paid[0];
	}

	private static void fill(GameTestHelper helper, int y, Block block) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				helper.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		}
	}

	private static int count(GameTestHelper helper, int y, Block block) {
		int count = 0;
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				count += helper.getBlockState(new BlockPos(x, y, z)).is(block) ? 1 : 0;
			}
		}
		return count;
	}

	@GameTest(padding = PADDING)
	public void theBandReapsWhileItsTimeIsPaid(GameTestHelper helper) {
		clear(helper);
		inWorld(helper, player -> {
			ItemStack band = new ItemStack(Ee2Rings.HARVEST_GODDESS_BAND);
			player.getInventory().setItem(0, band);
			player.getInventory().setItem(20, new ItemStack(Items.CHARCOAL));
			helper.setBlock(CENTRE, Blocks.DANDELION);
			tick(player);
			check(helper, helper.getBlockState(CENTRE).is(Blocks.DANDELION), "reaped while switched off");
			Ee2Rings.HARVEST_GODDESS_BAND.onToggle(band, helper.getLevel(), player);
			check(helper, SwitchedItem.isActive(band), "not switched on");
			tick(player);
			check(helper, helper.getBlockState(CENTRE).isAir(), "not reaped");
			int left = PowerPayer.duration(player, Ee2Rings.HARVEST_GODDESS_BAND);
			check(helper, left == 64 && player.getInventory().getItem(20).isEmpty(), "ticks left " + left);
			PowerPayer.setDuration(player, Ee2Rings.HARVEST_GODDESS_BAND, 1);
			tick(player);
			check(helper, ItemStack.matches(band, new ItemStack(Ee2Rings.HARVEST_GODDESS_BAND)), "unpaid, it is " + band.getComponentsPatch());
		});
	}

	@GameTest(padding = PADDING)
	public void theBandTakesTheSeedsAndTheBoneMeal(GameTestHelper helper) {
		clear(helper);
		inWorld(helper, player -> {
			ItemStack band = new ItemStack(Ee2Rings.HARVEST_GODDESS_BAND);
			player.getInventory().setItem(0, band);
			player.getInventory().setItem(9, new ItemStack(Items.WHEAT_SEEDS, 3));
			player.getInventory().setItem(10, new ItemStack(Items.BONE_MEAL, 5));
			for (int z = 1; z <= 5; z++) {
				helper.setBlock(new BlockPos(4, 2, z), Blocks.FARMLAND);
			}
			InteractionResult used = click(helper, player, new BlockPos(4, 2, 3));
			check(helper, used.consumesAction() && count(helper, 3, Blocks.WHEAT) == 3, "planted " + count(helper, 3, Blocks.WHEAT));
			check(helper, player.getInventory().getItem(9).isEmpty(), "seeds left " + player.getInventory().getItem(9));
			check(helper, !click(helper, player, new BlockPos(4, 7, 3)).consumesAction(), "a click on air was taken");
			Ee2Rings.HARVEST_GODDESS_BAND.onLeftClick(band, helper.getLevel(), player);
			check(helper, player.getInventory().getItem(10).getCount() == 1, "bone meal left " + player.getInventory().getItem(10));
			check(helper, helper.getBlockState(new BlockPos(4, 3, 1)).getValue(CropBlock.AGE) == 1, "the wheat did not grow");
			check(helper, band.getDestroySpeed(Blocks.DIRT.defaultBlockState()) == 0.0F, "the band digs");
			SwitchedItem item = Ee2Rings.HARVEST_GODDESS_BAND;
			item.onToggle(band, helper.getLevel(), player);
			check(helper, ItemStack.matches(item.getCraftingRemainder(band).create(), new ItemStack(item)), "what stays in the grid is not a new band");
		});
	}

	/** Switches a new one of the item on, in the first slot. */
	private static ItemStack on(GameTestHelper helper, ServerPlayer player, SwitchedItem item) {
		ItemStack stack = new ItemStack(item);
		player.getInventory().setItem(0, stack);
		item.onToggle(stack, helper.getLevel(), player);
		return stack;
	}

	/** The band pulls all three forms a dropped thing has, for nothing, and leaves experience where it is. */
	@GameTest(padding = PADDING)
	public void theBandPullsItemsAndLootBalls(GameTestHelper helper) {
		clear(helper);
		for (SwitchedItem item : List.of(Ee2Passive.BLACK_HOLE_BAND, Ee2Passive.VOID_RING)) {
			inWorld(helper, player -> {
				on(helper, player, item);
				Vec3 eye = player.getEyePosition();
				ItemEntity near = add(helper, new ItemEntity(helper.getLevel(), eye.x + 3.5, eye.y, eye.z + 0.5, new ItemStack(Items.STICK), 0, 0, 0));
				ItemStack packed = new ItemStack(Ee2Bag.LOOT_BALL);
				LootBallItem.setContents(packed, List.of(new ItemStack(Items.APPLE)));
				ItemEntity ballItem = add(helper, new ItemEntity(helper.getLevel(), eye.x + 3.5, eye.y, eye.z + 0.5, packed, 0, 0, 0));
				LootBallEntity ball = add(helper, new LootBallEntity(helper.getLevel(), eye.x + 3.5, eye.y, eye.z + 0.5, List.of(new ItemStack(Items.APPLE))));
				ball.setDeltaMovement(Vec3.ZERO);
				ItemEntity far = add(helper, new ItemEntity(helper.getLevel(), eye.x + 6.6, eye.y, eye.z + 0.5, new ItemStack(Items.STICK), 0, 0, 0));
				ExperienceOrb orb = add(helper, new ExperienceOrb(helper.getLevel(), eye.x + 2, eye.y, eye.z, 1));
				orb.setDeltaMovement(Vec3.ZERO);
				tick(player);
				for (Entity pulled : List.of(near, ballItem, ball)) {
					check(helper, Math.abs(pulled.getDeltaMovement().x + 0.12) < 1e-6, item + " pulled " + pulled + " at " + pulled.getDeltaMovement());
				}
				check(helper, far.getDeltaMovement().equals(Vec3.ZERO) && orb.getDeltaMovement().equals(Vec3.ZERO), item + " pulled what it leaves alone");
				near.setNoPickUpDelay();
				ballItem.setNoPickUpDelay();
				near.playerTouch(player);
				ballItem.playerTouch(player);
				check(helper, player.getInventory().countItem(Items.STICK) == 1, "the item did not enter");
				check(helper, player.getInventory().countItem(Items.APPLE) == 1 && player.getInventory().countItem(Ee2Bag.LOOT_BALL) == 0, "the ball did not open");
				for (Entity left : List.of(near, ballItem, ball, far, orb)) {
					left.discard();
				}
			});
		}
	}

	private static <E extends Entity> E add(GameTestHelper helper, E entity) {
		helper.getLevel().addFreshEntity(entity);
		return entity;
	}

	/** The loot ball flies to the player and opens in his inventory. */
	@GameTest(maxTicks = 100, padding = PADDING)
	@SuppressWarnings("removal")
	public void aLootBallPulledByTheBandOpensInTheInventory(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		helper.runBeforeTestEnd(() -> {
			player.level().getServer().getPlayerList().remove(player);
			Ee2Power.forget(player);
		});
		player.getInventory().clearContent();
		player.getInventory().setSelectedSlot(0);
		player.snapTo(helper.absoluteVec(new Vec3(2.5, 2.0, 4.5)));
		on(helper, player, Ee2Passive.BLACK_HOLE_BAND);
		Vec3 at = helper.absoluteVec(new Vec3(5.5, 3.0, 4.5));
		LootBallEntity ball = add(helper, new LootBallEntity(helper.getLevel(), at.x, at.y, at.z, List.of(new ItemStack(Items.APPLE, 3), new ItemStack(Items.STICK))));
		helper.onEachTick(() -> {
			// The game moves no mock player and touches nothing for it.
			if (ball.isAlive() && ball.getBoundingBox().intersects(player.getBoundingBox().inflate(1.0, 0.5, 1.0))) {
				ball.playerTouch(player);
			}
		});
		helper.succeedWhen(() -> check(helper, player.getInventory().countItem(Items.APPLE) == 3 && player.getInventory().countItem(Items.STICK) == 1,
				"in the inventory " + player.getInventory().getNonEquipmentItems()));
	}

	@GameTest(padding = PADDING)
	public void aClickRemovesOneBlockOfLiquid(GameTestHelper helper) {
		clear(helper);
		for (SwitchedItem item : List.of(Ee2Passive.BLACK_HOLE_BAND, Ee2Passive.VOID_RING)) {
			for (Block liquid : List.of(Blocks.WATER, Blocks.LAVA)) {
				inWorld(helper, player -> {
					player.getInventory().setItem(0, new ItemStack(item));
					player.setXRot(90.0F);
					BlockPos floor = new BlockPos(4, 0, 4);
					helper.setBlock(floor, Blocks.STONE);
					helper.setBlock(floor.above(), liquid.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
					check(helper, item.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).consumesAction(), item + " left " + liquid);
					check(helper, helper.getBlockState(floor.above()).isAir(), liquid + " is there");
					check(helper, !item.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).consumesAction(), item + " took a click on stone");
					check(helper, helper.getBlockState(floor).is(Blocks.STONE), "the stone is gone");
				});
			}
		}
	}

	private static long stored(ItemStack stack) {
		return stack.getOrDefault(Ee2Components.STORED_EMC, 0L);
	}

	/** One item a tick, at the price of nothing but itself, and the product the tick after it is paid. */
	@GameTest(padding = PADDING)
	public void theGemMakesIronOfCobblestone(GameTestHelper helper) {
		for (SwitchedItem item : List.of(Ee2Passive.GEM_OF_ETERNAL_DENSITY, Ee2Passive.VOID_RING)) {
			inWorld(helper, player -> {
				ItemStack gem = on(helper, player, item);
				for (int slot = 10; slot < 15; slot++) {
					player.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
				}
				player.getInventory().setItem(20, new ItemStack(Items.OAK_LOG, 5));
				for (int i = 0; i < 256; i++) {
					tick(player);
				}
				check(helper, stored(gem) == 256 && player.getInventory().countItem(Items.COBBLESTONE) == 64, stored(gem) + " EMC held");
				tick(player);
				// The new ingot is the only thing to eat now, so the last 64 stay.
				check(helper, player.getInventory().countItem(Items.COBBLESTONE) == 64, "ate the last 64");
				check(helper, player.getInventory().countItem(Items.IRON_INGOT) == 0 && stored(gem) == 256, "the ingot is not eaten in its turn");
				check(helper, player.getInventory().countItem(Items.OAK_LOG) == 5, "ate logs");
			});
		}
	}

	/** The last 64 cobblestones are only not chosen: chosen before, they are eaten to the end, and become EMC. */
	@GameTest(padding = PADDING)
	public void theLastCobblestonesGoWhenNothingElseIsChosen(GameTestHelper helper) {
		inWorld(helper, player -> {
			ItemStack gem = on(helper, player, Ee2Passive.GEM_OF_ETERNAL_DENSITY);
			player.getInventory().setItem(10, new ItemStack(Items.COBBLESTONE, 64));
			tick(player);
			check(helper, player.getInventory().countItem(Items.COBBLESTONE) == 64 && stored(gem) == 0, "64 were not spared");
			player.getInventory().setItem(11, new ItemStack(Items.COBBLESTONE, 1));
			for (int i = 0; i < 65; i++) {
				tick(player);
			}
			check(helper, player.getInventory().countItem(Items.COBBLESTONE) == 0 && stored(gem) == 65, "left " + stored(gem) + " EMC");
		});
	}

	@GameTest(padding = PADDING)
	public void switchedOffTheGemGivesTheMatterBack(GameTestHelper helper) {
		for (SwitchedItem item : List.of(Ee2Passive.GEM_OF_ETERNAL_DENSITY, Ee2Passive.VOID_RING)) {
			inWorld(helper, player -> {
				ItemStack gem = new ItemStack(item);
				player.getInventory().setItem(0, gem);
				gem.set(Ee2Components.STORED_EMC, 466944L + 139264 + 2 * 8192 + 2048 + 256 + 70);
				tick(player);
				check(helper, stored(gem) == 0 && !gem.has(Ee2Components.STORED_EMC), "still holds " + stored(gem));
				check(helper, count(player, Ee2Materials.RED_MATTER, Ee2Materials.DARK_MATTER, Items.DIAMOND, Items.GOLD_INGOT, Items.IRON_INGOT,
						Items.COBBLESTONE).equals(List.of(1, 1, 2, 1, 1, 70)), "gave " + player.getInventory().getNonEquipmentItems());
				for (int slot = 1; slot < 36; slot++) {
					player.getInventory().setItem(slot, new ItemStack(Items.BEDROCK));
				}
				gem.set(Ee2Components.STORED_EMC, 300L);
				tick(player);
				check(helper, stored(gem) == 300, "without room it kept " + stored(gem));
			});
		}
	}

	private static List<Integer> count(ServerPlayer player, Item... items) {
		return List.of(items).stream().map(player.getInventory()::countItem).toList();
	}

	@GameTest(padding = PADDING)
	public void theVoidRingTeleportsToWhereThePlayerLooks(GameTestHelper helper) {
		clear(helper);
		inWorld(helper, player -> {
			player.getInventory().setItem(0, new ItemStack(Ee2Passive.VOID_RING));
			player.setYRot(-90.0F);
			BlockPos wall = new BlockPos(7, 3, 4);
			helper.setBlock(wall, Blocks.STONE);
			player.fallDistance = 10;
			Ee2Passive.VOID_RING.onRelease(player.getMainHandItem(), helper.getLevel(), player);
			Vec3 corner = Vec3.atLowerCornerOf(helper.absolutePos(wall.west()));
			check(helper, player.position().equals(corner) && player.fallDistance == 0, "went to " + helper.relativeVec(player.position()));
			player.snapTo(helper.absoluteVec(new Vec3(2.5, 2.0, 4.5)), -90.0F, 0.0F);
			helper.setBlock(wall.west().above(), Blocks.TORCH.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			Vec3 before = player.position();
			Ee2Passive.VOID_RING.onRelease(player.getMainHandItem(), helper.getLevel(), player);
			check(helper, player.position().equals(before), "went where there is no room");
		});
	}

	@GameTest(padding = PADDING)
	public void theTalismanMendsOneDustPerItemAndTick(GameTestHelper helper) {
		inWorld(helper, player -> {
			ItemStack talisman = new ItemStack(Ee2Passive.TALISMAN_OF_REPAIR);
			player.getInventory().setItem(30, talisman);
			ItemStack pickaxe = worn(Items.IRON_PICKAXE, 170);
			ItemStack boots = worn(Items.DIAMOND_BOOTS, 64);
			ItemStack sword = worn(Items.IRON_SWORD, 124);
			player.getInventory().setItem(3, pickaxe);
			player.getInventory().setItem(4, sword);
			player.setItemSlot(EquipmentSlot.FEET, boots);
			player.getInventory().setItem(20, new ItemStack(Ee2Materials.MEDIUM_COVALENCE_DUST, 5));
			player.getInventory().setItem(21, new ItemStack(Ee2Materials.HIGH_COVALENCE_DUST, 5));
			player.getInventory().tick();
			check(helper, pickaxe.getDamageValue() == 85 && boots.getDamageValue() == 0 && sword.getDamageValue() == 124,
					"after a tick " + pickaxe.getDamageValue() + ", " + boots.getDamageValue() + ", " + sword.getDamageValue());
			player.getInventory().tick();
			player.getInventory().tick();
			check(helper, pickaxe.getDamageValue() == 0 && count(player, Ee2Materials.MEDIUM_COVALENCE_DUST, Ee2Materials.HIGH_COVALENCE_DUST).equals(List.of(3, 4)),
					"mended for " + count(player, Ee2Materials.MEDIUM_COVALENCE_DUST, Ee2Materials.HIGH_COVALENCE_DUST));
		});
	}

	private static ItemStack worn(Item item, int damage) {
		ItemStack stack = new ItemStack(item);
		stack.setDamageValue(damage);
		return stack;
	}

	/** Every item the covalence dust repairs has a row; those of the mods take as many dusts as in the crafting grid. */
	@GameTest
	public void theTalismanKnowsTheItemsOfTheMods(GameTestHelper helper) {
		CovalenceRepairRecipe.Table.rows().forEach((id, row) -> {
			Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
			Mending mending = RepairTalismanItem.mending(item);
			check(helper, mending != null && mending.wear() > 0, "no row for " + id);
			if (!id.startsWith("minecraft:")) {
				int lasts = new ItemStack(item).getMaxDamage();
				check(helper, mending.wear() * row.count() >= lasts && (mending.wear() - 1) * row.count() < lasts, id + " mends " + mending.wear() + " of " + lasts);
			}
		});
		check(helper, RepairTalismanItem.mending(Items.NETHERITE_PICKAXE) == null, "mends netherite");
		helper.succeed();
	}

	private static List<GrimArrowEntity> arrows(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(GrimArrowEntity.class, helper.getBounds().inflate(8.0));
	}

	private static int arrowsShot(GameTestHelper helper) {
		List<GrimArrowEntity> arrows = arrows(helper);
		arrows.forEach(Entity::discard);
		return arrows.size();
	}

	@GameTest(padding = PADDING)
	public void theSmiteShootsWhatIsPaid(GameTestHelper helper) {
		clear(helper);
		inWorld(helper, player -> {
			ItemStack smite = new ItemStack(Ee2Rings.ARCHANGELS_SMITE);
			player.getInventory().setItem(0, smite);
			player.getInventory().setItem(9, new ItemStack(Items.ARROW, 2));
			player.getInventory().setItem(10, new ItemStack(Items.COBBLESTONE, 15));
			player.getInventory().setItem(11, new ItemStack(Items.SAND, 14));
			player.getInventory().setItem(12, new ItemStack(Items.DIRT, 27));
			smite.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
			check(helper, arrowsShot(helper) == 1 && player.getInventory().countItem(Items.ARROW) == 1, "a click takes one arrow");
			Ee2Rings.ARCHANGELS_SMITE.onLeftClick(smite, helper.getLevel(), player);
			int shot = arrowsShot(helper);
			check(helper, shot == 4 && count(player, Items.ARROW, Items.DIRT, Items.SAND, Items.COBBLESTONE).equals(List.of(0, 13, 0, 1)),
					shot + " shot, left " + player.getInventory().getNonEquipmentItems());
			player.getInventory().setItem(9, new ItemStack(Items.ARROW, 12));
			Ee2Rings.ARCHANGELS_SMITE.onLeftClick(smite, helper.getLevel(), player);
			check(helper, arrowsShot(helper) == 10 && player.getInventory().countItem(Items.ARROW) == 2, "a volley is of ten");
			Ee2Rings.ARCHANGELS_SMITE.onRelease(smite, helper.getLevel(), player);
			for (int i = 0; i < 3; i++) {
				tick(player);
			}
			check(helper, arrowsShot(helper) == 2 && SwitchedItem.isActive(smite), "switched on it shoots one a tick while it is paid");
			Ee2Rings.ARCHANGELS_SMITE.onRelease(smite, helper.getLevel(), player);
			check(helper, !SwitchedItem.isActive(smite), "the release key did not switch it off");
		});
	}

	/** Shot past the cow, the arrows turn to it, and each one hurts. */
	@GameTest(maxTicks = 100, padding = PADDING)
	@SuppressWarnings("removal")
	public void everyArrowOfAVolleyFindsTheCow(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		helper.runBeforeTestEnd(() -> {
			player.level().getServer().getPlayerList().remove(player);
			Ee2Power.forget(player);
			arrows(helper).forEach(Entity::discard);
		});
		player.getInventory().clearContent();
		player.getInventory().setSelectedSlot(0);
		player.snapTo(helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)), 0.0F, -60.0F);
		ItemStack smite = new ItemStack(Ee2Rings.ARCHANGELS_SMITE);
		player.getInventory().setItem(0, smite);
		player.getInventory().setItem(9, new ItemStack(Items.ARROW, 2));
		LivingEntity cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(6.5, 1.0, 6.5));
		Ee2Rings.ARCHANGELS_SMITE.onLeftClick(smite, helper.getLevel(), player);
		helper.succeedWhen(() -> check(helper, cow.getHealth() == cow.getMaxHealth() - 8, "health " + cow.getHealth()));
	}

	/** An arrow let go by a pedestal starts at rest, spares its owner and is never taken; a player's is, as a plain arrow. */
	@GameTest(maxTicks = 100, padding = PADDING)
	public void anArrowOfThePedestalIsNotTaken(GameTestHelper helper) {
		clear(helper);
		fill(helper, 0, Blocks.STONE);
		LivingEntity owner = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(1.5, 1.0, 1.5));
		GrimArrowEntity arrow = GrimArrowEntity.shootAt(helper.getLevel(), helper.absoluteVec(new Vec3(5.5, 3.0, 5.5)), owner);
		check(helper, arrow.getDeltaMovement().equals(Vec3.ZERO) && arrow.pickup == Pickup.DISALLOWED, "it starts at " + arrow.getDeltaMovement());
		helper.runAfterDelay(60, () -> {
			check(helper, owner.getHealth() == owner.getMaxHealth() && arrow.isAlive(), "it went for its owner");
			check(helper, arrow.getY() < helper.absoluteVec(new Vec3(0, 1.5, 0)).y, "it did not fall");
			inWorld(helper, player -> {
				arrow.playerTouch(player);
				check(helper, player.getInventory().countItem(Items.ARROW) == 0, "the arrow of a pedestal was taken");
				arrow.pickup = Pickup.ALLOWED;
				arrow.playerTouch(player);
				check(helper, player.getInventory().countItem(Items.ARROW) == 1, "the arrow of a player was not taken");
			});
		});
	}

	/** Only a blow of 8 or more, and then it goes after who shot it. */
	@GameTest(maxTicks = 100, padding = PADDING)
	public void aStrongBlowSendsTheArrowBack(GameTestHelper helper) {
		clear(helper);
		LivingEntity shooter = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(1.5, 2.0, 4.5));
		LivingEntity attacker = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(6.5, 2.0, 4.5));
		shooter.setNoGravity(true);
		attacker.setNoGravity(true);
		GrimArrowEntity arrow = GrimArrowEntity.shootAt(helper.getLevel(), helper.absoluteVec(new Vec3(4.5, 5.0, 4.5)), shooter);
		var blow = helper.getLevel().damageSources().mobAttack(attacker);
		check(helper, !arrow.hurtServer(helper.getLevel(), blow, 7.9F) && arrow.getOwner() == shooter, "a weak blow sent it back");
		check(helper, arrow.hurtServer(helper.getLevel(), blow, 8.0F) && arrow.getOwner() == attacker, "a strong blow did not");
		check(helper, arrow.pickup == Pickup.DISALLOWED, "the blow made it a plain arrow");
		helper.succeedWhen(() -> check(helper, shooter.getHealth() == shooter.getMaxHealth() - 4 && attacker.getHealth() == attacker.getMaxHealth(),
				"shooter " + shooter.getHealth() + ", attacker " + attacker.getHealth()));
	}

	/** Who may not build changes nothing with a ring and pays nothing; the same in survival does. */
	@GameTest(padding = PADDING)
	public void inAdventureTheRingsChangeAndChargeNothing(GameTestHelper helper) {
		for (GameType mode : List.of(GameType.ADVENTURE, GameType.SURVIVAL)) {
			boolean may = mode == GameType.SURVIVAL;
			clear(helper);
			inWorld(helper, player -> {
				player.setGameMode(mode);
				ItemStack band = new ItemStack(Ee2Rings.HARVEST_GODDESS_BAND);
				player.getInventory().setItem(0, band);
				player.getInventory().setItem(10, new ItemStack(Items.BONE_MEAL, 4));
				BlockPos wheat = new BlockPos(2, 3, 2);
				helper.setBlock(wheat.below(), Blocks.FARMLAND);
				helper.setBlock(wheat, Blocks.WHEAT);
				Ee2Rings.HARVEST_GODDESS_BAND.onLeftClick(band, helper.getLevel(), player);
				check(helper, helper.getBlockState(wheat).getValue(CropBlock.AGE) == (may ? 1 : 0), mode + ": fertilised " + helper.getBlockState(wheat));
				check(helper, player.getInventory().countItem(Items.BONE_MEAL) == (may ? 0 : 4), mode + ": bone meal left " + player.getInventory().getItem(10));

				helper.setBlock(wheat, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7));
				Ee2Rings.HARVEST_GODDESS_BAND.active(band, helper.getLevel(), player);
				check(helper, helper.getBlockState(wheat).isAir() == may, mode + ": harvested, there is " + helper.getBlockState(wheat));
				List<ItemEntity> fallen = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1.0));
				check(helper, fallen.isEmpty() != may, mode + ": fell " + fallen);
				fallen.forEach(ItemEntity::discard);
				helper.setBlock(wheat, Blocks.AIR);

				for (SwitchedItem item : List.of(Ee2Passive.BLACK_HOLE_BAND, Ee2Passive.VOID_RING)) {
					player.getInventory().setItem(0, new ItemStack(item));
					player.setXRot(90.0F);
					put(helper, new BlockPos(4, 0, 4), Blocks.STONE);
					put(helper, new BlockPos(4, 1, 4), Blocks.WATER);
					item.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
					check(helper, helper.getBlockState(new BlockPos(4, 1, 4)).isAir() == may, mode + ": " + item + " and the water");
				}
			});
		}
	}

	/** A Ring of Arcana in the player's hand, on or off, that already has its element. */
	private static ItemStack arcana(ServerPlayer player, Mode mode, boolean on) {
		ItemStack ring = new ItemStack(Ee2Rings.RING_OF_ARCANA);
		ring.set(Ee2Rings.ARCANE_MODE, mode);
		if (on) {
			ring.set(Ee2Components.ACTIVE, true);
		}
		player.getInventory().setItem(0, ring);
		return ring;
	}

	/** Fire on its first tick in an inventory, then wind, earth, ice and fire again; the element is saved, and works after it. */
	@GameTest(padding = PADDING)
	public void theRingOfArcanaKeepsItsElement(GameTestHelper helper) {
		clear(helper);
		inWorld(helper, player -> {
			ItemStack ring = new ItemStack(Ee2Rings.RING_OF_ARCANA);
			player.getInventory().setItem(0, ring);
			check(helper, ArcaneRingItem.mode(ring) == Mode.ICE, "never carried, it is " + ArcaneRingItem.mode(ring));
			ring.inventoryTick(helper.getLevel(), player, EquipmentSlot.MAINHAND);
			ring.inventoryTick(helper.getLevel(), player, EquipmentSlot.MAINHAND);
			check(helper, ArcaneRingItem.mode(ring) == Mode.FIRE, "first carried, it is " + ArcaneRingItem.mode(ring));
			for (Mode mode : List.of(Mode.WIND, Mode.EARTH, Mode.ICE)) {
				Ee2Power.handle(player, Ee2Power.KEY_EXTRA);
				check(helper, ArcaneRingItem.mode(ring) == mode, "the key made it " + ArcaneRingItem.mode(ring));
			}
			RegistryOps<Tag> ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
			ItemStack loaded = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, ring).getOrThrow()).getOrThrow();
			player.getInventory().setItem(0, loaded);
			loaded.inventoryTick(helper.getLevel(), player, EquipmentSlot.MAINHAND);
			for (int x : new int[] {5, 6}) {
				put(helper, new BlockPos(x, 2, 4), Blocks.WATER);
			}
			Ee2Power.handle(player, Ee2Power.KEY_RELEASE);
			check(helper, helper.getBlockState(new BlockPos(5, 2, 4)).is(Blocks.ICE), "loaded, it does not freeze");
			check(helper, helper.getBlockState(new BlockPos(6, 2, 4)).is(Blocks.WATER), "it froze two blocks away");
			clear(helper);
		});
	}

	/** The use button in the air shoots by the element; the click on soil plants in any. */
	@GameTest(padding = PADDING)
	public void theRingOfArcanaShootsByItsElementAndPlantsInAny(GameTestHelper helper) {
		clear(helper);
		inWorld(helper, player -> {
			for (Mode mode : Mode.values()) {
				arcana(player, mode, false).use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
				List<Projectile> shots = helper.getLevel().getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(2.0));
				List<EssenceEntity> essences = helper.getLevel().getEntitiesOfClass(EssenceEntity.class, player.getBoundingBox().inflate(2.0));
				boolean right = switch (mode) {
					case ICE -> shots.size() == 1 && shots.getFirst() instanceof Snowball;
					case FIRE -> essences.size() == 1 && essences.getFirst() instanceof PyrokinesisEntity;
					case WIND -> essences.size() == 1 && essences.getFirst() instanceof WindEssenceEntity;
					case EARTH -> shots.isEmpty() && essences.isEmpty();
				};
				check(helper, right, mode + " shot " + shots + essences);
				shots.forEach(Entity::discard);
				essences.forEach(Entity::discard);
				BlockPos soil = new BlockPos(4, 1, 4);
				helper.setBlock(soil, Blocks.FARMLAND);
				player.getInventory().setItem(9, new ItemStack(Items.WHEAT_SEEDS));
				check(helper, click(helper, player, soil).consumesAction() && helper.getBlockState(soil.above()).is(Blocks.WHEAT), mode + " did not plant");
				check(helper, player.getInventory().getItem(9).isEmpty(), mode + " planted for nothing");
				clear(helper);
				check(helper, !click(helper, player, soil).consumesAction(), mode + ": a click on air was taken");
			}
		});
	}

	/** Its wall of fire is that of a charge of 10, wider than any the Ring of Ignition makes, though it has no charge. */
	@GameTest(padding = PADDING)
	public void theRingOfArcanaRaisesAWideWallOfFire(GameTestHelper helper) {
		clear(helper);
		inWorld(helper, player -> {
			// High up, where nothing but these two blocks can carry fire.
			player.snapTo(player.position().add(0.0, 40.0, 0.0), 0.0F, 0.0F);
			BlockPos head = BlockPos.containing(player.position().add(0.0, 1.62, 0.0));
			List<BlockPos> bases = List.of(head.offset(13, -2, 0), head.offset(-13, -2, 1), head.offset(13, -2, 2));
			bases.forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.NETHERRACK.defaultBlockState()));
			arcana(player, Mode.FIRE, false);
			Ee2Power.handle(player, Ee2Power.KEY_RELEASE);
			List<Boolean> burning = bases.stream().map(pos -> helper.getLevel().getBlockState(pos.above()).is(Blocks.FIRE)).toList();
			for (BlockPos pos : bases) {
				helper.getLevel().setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
				helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			}
			check(helper, burning.equals(List.of(true, true, false)), "burning at 13 blocks: " + burning);
		});
	}

	/** Each tick of wind costs two; it pushes, brings a storm of 300 ticks, and without fuel goes off. */
	@GameTest(padding = PADDING)
	public void theWindOfTheRingOfArcanaIsPaidTwice(GameTestHelper helper) {
		clear(helper);
		Weather before = new Weather(helper);
		Mob zombie = still(helper, new Vec3(6.5, 2.0, 4.5));
		try {
			inWorld(helper, player -> {
				WeatherData weather = helper.getLevel().getWeatherData();
				weather.setThundering(false);
				ItemStack ring = arcana(player, Mode.WIND, true);
				PowerPayer.setDuration(player, Ee2Rings.RING_OF_ARCANA, 10);
				tick(player);
				check(helper, PowerPayer.duration(player, Ee2Rings.RING_OF_ARCANA) == 8, "left " + PowerPayer.duration(player, Ee2Rings.RING_OF_ARCANA));
				check(helper, Math.abs(zombie.getDeltaMovement().x - 0.12) < 1e-6, "pushed at " + zombie.getDeltaMovement());
				check(helper, weather.isThundering() && weather.getThunderTime() == 300, "thunder for " + weather.getThunderTime());
				PowerPayer.setDuration(player, Ee2Rings.RING_OF_ARCANA, 0);
				zombie.setDeltaMovement(Vec3.ZERO);
				tick(player);
				check(helper, !SwitchedItem.isActive(ring) && zombie.getDeltaMovement().equals(Vec3.ZERO), "unpaid, it goes on");
			});
		} finally {
			before.restore();
			zombie.discard();
			bolts(helper);
		}
	}

	/** The release key of the wind strikes one monster under the sky, in fine weather too, and not again for 20 ticks. */
	@GameTest(padding = PADDING)
	public void theRingOfArcanaCallsOneBoltAtATime(GameTestHelper helper) {
		clear(helper);
		Mob one = still(helper, new Vec3(6.5, 2.0, 4.5));
		Mob other = still(helper, new Vec3(2.5, 2.0, 4.5));
		try {
			inWorld(helper, player -> {
				ItemStack ring = arcana(player, Mode.WIND, false);
				Ee2Power.handle(player, Ee2Power.KEY_RELEASE);
				int first = bolts(helper);
				Ee2Power.handle(player, Ee2Power.KEY_RELEASE);
				int second = bolts(helper);
				check(helper, first == 1 && second == 0, "bolts " + first + ", then " + second);
				ring.set(ElementComponents.READY, helper.getLevel().getGameTime());
				tick(player);
				check(helper, !ring.has(ElementComponents.READY), "the wait stays on the ring");
				Ee2Power.handle(player, Ee2Power.KEY_RELEASE);
				int third = bolts(helper);
				check(helper, third == 1, "after the wait, bolts " + third);
			});
		} finally {
			one.discard();
			other.discard();
		}
	}

	/** Ice acts before its tick is paid, so once for nothing; the earth puts out fire and reaps, the other elements do neither. */
	@GameTest(padding = PADDING)
	public void theRingOfArcanaWorksOnTheHotbar(GameTestHelper helper) {
		clear(helper);
		Mob zombie = still(helper, new Vec3(6.5, 2.0, 4.5));
		try {
			inWorld(helper, player -> {
				zombie.setDeltaMovement(0.5, 0.0, 0.0);
				ItemStack ring = arcana(player, Mode.ICE, true);
				tick(player);
				check(helper, Math.abs(zombie.getDeltaMovement().x - 0.1) < 1e-6, "slowed to " + zombie.getDeltaMovement());
				check(helper, !SwitchedItem.isActive(ring), "unpaid, it stays on");
				zombie.discard();

				BlockPos fire = new BlockPos(5, 2, 4);
				for (Mode mode : List.of(Mode.ICE, Mode.FIRE, Mode.WIND, Mode.EARTH)) {
					put(helper, fire.below(), Blocks.NETHERRACK);
					put(helper, fire, Blocks.FIRE);
					arcana(player, mode, false);
					player.fallDistance = 9.0;
					tick(player);
					check(helper, helper.getBlockState(fire).isAir() == (mode == Mode.EARTH), mode + " and the fire: " + helper.getBlockState(fire));
					check(helper, player.fallDistance == 0.0, mode + " and the fall: " + player.fallDistance);
				}
				clear(helper);

				helper.setBlock(CENTRE, Blocks.DANDELION);
				arcana(player, Mode.EARTH, false);
				tick(player);
				check(helper, helper.getBlockState(CENTRE).is(Blocks.DANDELION), "reaped while switched off");
				PowerPayer.setDuration(player, Ee2Rings.RING_OF_ARCANA, 10);
				arcana(player, Mode.EARTH, true);
				tick(player);
				check(helper, helper.getBlockState(CENTRE).isAir(), "not reaped");
				check(helper, PowerPayer.duration(player, Ee2Rings.RING_OF_ARCANA) == 9, "left " + PowerPayer.duration(player, Ee2Rings.RING_OF_ARCANA));
				helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1.0)).forEach(ItemEntity::discard);
			});
		} finally {
			zombie.discard();
		}
	}

	/** Off, in any element, on the hotbar: no fire, no fall, and leave to fly for nothing. */
	@GameTest(padding = PADDING)
	public void theRingOfArcanaProtectsWhateverItsElement(GameTestHelper helper) {
		inWorld(helper, player -> {
			DamageSources sources = helper.getLevel().damageSources();
			for (Mode mode : Mode.values()) {
				arcana(player, mode, false);
				check(helper, !allows(player, sources.inFire()) && !allows(player, sources.fall()), mode + " lets fire or falls hurt");
				check(helper, Ee2Rings.RING_OF_ARCANA.lift(player) == Lift.MAY_FLY, mode + " lifts " + Ee2Rings.RING_OF_ARCANA.lift(player));
			}
			player.getInventory().setItem(0, ItemStack.EMPTY);
			check(helper, allows(player, sources.inFire()) && allows(player, sources.fall()), "protected without the ring");
		});
	}

	private static boolean allows(ServerPlayer player, DamageSource source) {
		return ServerLivingEntityEvents.ALLOW_DAMAGE.invoker().allowDamage(player, source, 1.0F);
	}

	/** Making it leaves the two rings the original leaves in the grid, as new ones, and uses up the others. */
	@GameTest
	public void theRingOfArcanaIsMadeOfFourRings(GameTestHelper helper) {
		List<ItemStack> grid = new ArrayList<>();
		for (Item ring : List.of(Ee2Elements.RING_OF_IGNITION, Ee2Elements.ZERO_RING, Ee2Elements.SWIFTWOLFS_RENDING_GALE, Ee2Rings.HARVEST_GODDESS_BAND)) {
			ItemStack stack = new ItemStack(ring);
			stack.set(Ee2Components.ACTIVE, true);
			grid.add(stack);
		}
		while (grid.size() < 9) {
			grid.add(new ItemStack(Ee2Materials.RED_MATTER));
		}
		CraftingInput input = CraftingInput.of(3, 3, grid);
		CraftingRecipe recipe = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel()).orElseThrow().value();
		check(helper, ItemStack.matches(recipe.assemble(input), new ItemStack(Ee2Rings.RING_OF_ARCANA)), "made " + recipe.assemble(input));
		List<ItemStack> left = recipe.getRemainingItems(input);
		for (int i = 0; i < left.size(); i++) {
			ItemStack expected = i == 1 ? new ItemStack(Ee2Elements.ZERO_RING) : i == 3 ? new ItemStack(Ee2Rings.HARVEST_GODDESS_BAND) : ItemStack.EMPTY;
			check(helper, ItemStack.matches(left.get(i), expected), "in place " + i + " stays " + left.get(i));
		}
		helper.succeed();
	}

	private static Mob still(GameTestHelper helper, Vec3 pos) {
		Mob mob = helper.spawn(EntityTypes.ZOMBIE, pos);
		mob.setNoAi(true);
		mob.setDeltaMovement(Vec3.ZERO);
		return mob;
	}

	/** The lightning just called near the structure, taken out before it strikes. */
	static int bolts(GameTestHelper helper) {
		List<LightningBolt> bolts = helper.getLevel().getEntitiesOfClass(LightningBolt.class, helper.getBounds().inflate(4.0));
		bolts.forEach(LightningBolt::discard);
		return bolts.size();
	}

	/** The one weather of the world, changed and put back in the same tick. */
	static final class Weather {
		private final WeatherData data;
		private final int clear;
		private final boolean rain;
		private final int rainTime;
		private final boolean thunder;
		private final int thunderTime;

		Weather(GameTestHelper helper) {
			data = helper.getLevel().getWeatherData();
			clear = data.getClearWeatherTime();
			rain = data.isRaining();
			rainTime = data.getRainTime();
			thunder = data.isThundering();
			thunderTime = data.getThunderTime();
		}

		void restore() {
			data.setClearWeatherTime(clear);
			data.setRaining(rain);
			data.setRainTime(rainTime);
			data.setThundering(thunder);
			data.setThunderTime(thunderTime);
		}
	}

	private static InteractionResult click(GameTestHelper helper, ServerPlayer player, BlockPos at) {
		BlockPos pos = helper.absolutePos(at);
		return player.getMainHandItem().getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
	}

	private static void tick(ServerPlayer player) {
		HotbarTicker.tick(player, stack -> stack.getItem() instanceof Ee2HotbarItem item ? item : null);
	}

	/** Nothing in the structure, not even its floor. */
	private static void clear(GameTestHelper helper) {
		for (int y = 7; y >= 0; y--) {
			fill(helper, y, Blocks.AIR);
		}
	}

	/** Runs the test in one tick on a player with nothing, whose eyes are at the centre and who then leaves. */
	@SuppressWarnings("removal")
	private static void inWorld(GameTestHelper helper, Consumer<ServerPlayer> test) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getInventory().clearContent();
		player.getInventory().setSelectedSlot(0);
		player.snapTo(helper.absoluteVec(new Vec3(4.5, 2.0, 4.5)));
		try {
			test.accept(player);
		} finally {
			player.level().getServer().getPlayerList().remove(player);
			Ee2Power.forget(player);
		}
		helper.succeed();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
