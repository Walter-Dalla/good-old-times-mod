package com.goodoldtimes.gametest;

import com.goodoldtimes.forestry.BeeFlowers;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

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
