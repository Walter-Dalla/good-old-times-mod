package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.Ee2Rings;
import com.goodoldtimes.ee2.area.Shape.Look;
import com.goodoldtimes.ee2.power.HotbarTicker;
import com.goodoldtimes.ee2.power.Ee2HotbarItem;
import com.goodoldtimes.ee2.power.PowerPayer;
import com.goodoldtimes.ee2.ring.Harvest;
import com.goodoldtimes.ee2.ring.Harvest.Garden;
import com.goodoldtimes.ee2.ring.SwitchedItem;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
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
