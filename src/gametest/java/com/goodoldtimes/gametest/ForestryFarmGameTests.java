package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.ForestryFarmKit.check;
import static com.goodoldtimes.gametest.ForestryFarmKit.lying;

import com.goodoldtimes.forestry.ForestryResources;
import com.goodoldtimes.forestry.ForestrySoil;
import com.goodoldtimes.forestry.GermlingBlock;
import com.goodoldtimes.forestry.HumusBlock;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.RubberWoodBlock;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * In-world checks of Forestry's farm soils (humus, bog earth) and of the whole farm flow from planter to harvester.
 */
public final class ForestryFarmGameTests {
	/** The germling under test, with three blocks free on every side. */
	private static final BlockPos GERMLING = new BlockPos(4, 2, 4);
	private static final BlockPos GROUND = GERMLING.below();
	/** Ticks the light engine is given to follow the blocks placed. */
	private static final int LIGHT_TICKS = 10;
	/** Random ticks after which a draw of one in 70 has come three times, but for one case in more than 10^20. */
	private static final int MANY_TICKS = 5000;
	/** Least and most trunk blocks of a farm tree. */
	private static final int SHORTEST = 4;
	private static final int TALLEST = 6;

	@GameTest(skyAccess = true)
	public void humusUnderAFarmTreeBecomesSand(GameTestHelper helper) {
		plant(helper, ForestrySoil.HUMUS, ForestrySoil.SAPLING_GERMLING, false);
		boneMeal(helper, 1);
		helper.assertBlockPresent(Blocks.SAND, GROUND);
		int height = trunk(helper, Blocks.OAK_LOG);
		check(helper, height >= SHORTEST && height <= TALLEST, "trunk of " + height);
		BlockPos crown = GERMLING.above(height);
		for (BlockPos leaf : new BlockPos[] {crown, crown.north(), crown.below().west(), crown.below(2).east(2), crown.below(3).south(2)}) {
			helper.assertBlockPresent(Blocks.OAK_LEAVES, leaf);
			check(helper, helper.getBlockState(leaf).getValue(LeavesBlock.DISTANCE) < LeavesBlock.DECAY_DISTANCE, "a leaf may decay at " + leaf);
		}
		check(helper, lying(helper, Items.OAK_SAPLING) == 0, "the germling dropped its sapling");
		helper.succeed();
	}

	/** The tick of a mature germling in the light grows it, without bone meal. */
	@GameTest(skyAccess = true)
	public void matureGermlingGrowsOnItsTick(GameTestHelper helper) {
		plant(helper, ForestrySoil.HUMUS, ForestrySoil.SAPLING_GERMLING, true);
		helper.setBlock(GERMLING.east(2), Blocks.GLOWSTONE);
		helper.runAfterDelay(LIGHT_TICKS, () -> {
			for (int i = 0; i < MANY_TICKS && helper.getBlockState(GERMLING).is(ForestrySoil.SAPLING_GERMLING); i++) {
				helper.randomTick(GERMLING);
			}
			helper.assertBlockPresent(Blocks.OAK_LOG, GERMLING);
			helper.assertBlockPresent(Blocks.SAND, GROUND);
			helper.succeed();
		});
	}

	@GameTest(skyAccess = true)
	public void failedGrowthMakesTheGermlingImmature(GameTestHelper helper) {
		plant(helper, ForestrySoil.HUMUS, ForestrySoil.SAPLING_GERMLING, true);
		helper.setBlock(GERMLING.above(), Blocks.STONE);
		boneMeal(helper, 1);
		checkImmature(helper, ForestrySoil.SAPLING_GERMLING);
		helper.assertBlockPresent(ForestrySoil.HUMUS, GROUND);
		helper.succeed();
	}

	@GameTest(skyAccess = true)
	public void failedBoneMealIsNotSpent(GameTestHelper helper) {
		plant(helper, ForestrySoil.HUMUS, ForestrySoil.SAPLING_GERMLING, true);
		helper.setBlock(GERMLING.above(), Blocks.STONE);
		int left = boneMeal(helper, 3);
		check(helper, left == 3, left + " bone meal left");
		helper.succeed();
	}

	@GameTest(skyAccess = true)
	public void boneMealThatGrowsSpendsOne(GameTestHelper helper) {
		plant(helper, ForestrySoil.HUMUS, ForestrySoil.SAPLING_GERMLING, false);
		int left = boneMeal(helper, 3);
		helper.assertBlockPresent(Blocks.OAK_LOG, GERMLING);
		check(helper, left == 2, left + " bone meal left");
		helper.succeed();
	}

	/** The cell beside the fourth trunk block has leaves in a tree of any height. */
	@GameTest(skyAccess = true)
	public void spruceLeavesInTheCanopyStayAndAcaciaLeavesBlockTheTree(GameTestHelper helper) {
		BlockPos leaf = GERMLING.above(3).east();
		plant(helper, ForestrySoil.HUMUS, ForestrySoil.SAPLING_GERMLING, true);
		helper.setBlock(leaf, Blocks.ACACIA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		boneMeal(helper, 1);
		checkImmature(helper, ForestrySoil.SAPLING_GERMLING);
		helper.setBlock(leaf, Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		boneMeal(helper, 1);
		helper.assertBlockPresent(Blocks.OAK_LOG, GERMLING);
		helper.assertBlockPresent(Blocks.SPRUCE_LEAVES, leaf);
		helper.assertBlockPresent(Blocks.OAK_LEAVES, GERMLING.above(3).west());
		helper.succeed();
	}

	/** A block on the corner of the 7 x 7 one layer up stops it; one beside its foot does not. */
	@GameTest(skyAccess = true)
	public void mushroomNeedsSevenBySeven(GameTestHelper helper) {
		BlockPos corner = GERMLING.offset(-3, 1, 3);
		plant(helper, Blocks.MYCELIUM, ForestrySoil.MUSHROOM_GERMLING, true);
		helper.setBlock(GERMLING.east(), Blocks.STONE);
		helper.setBlock(corner, Blocks.STONE);
		boneMeal(helper, 1);
		checkImmature(helper, ForestrySoil.MUSHROOM_GERMLING);
		helper.setBlock(corner, Blocks.AIR);
		boneMeal(helper, 1);
		helper.assertBlockPresent(Blocks.MUSHROOM_STEM, GERMLING);
		helper.assertBlockPresent(Blocks.MUSHROOM_STEM, GERMLING.above());
		helper.assertBlockPresent(Blocks.DIRT, GROUND);
		BlockPos middle = GERMLING.above(2);
		BlockState top = helper.getBlockState(middle);
		check(helper, top.is(Blocks.BROWN_MUSHROOM_BLOCK) || top.is(Blocks.RED_MUSHROOM_BLOCK), "the cap is " + top);
		BlockState side = helper.getBlockState(middle.north());
		check(helper, side.is(top.getBlock()) && side.getValue(HugeMushroomBlock.UP) && side.getValue(HugeMushroomBlock.NORTH),
				"no skin outside " + side);
		// only the red one has a ring around the stem
		check(helper, helper.getBlockState(GERMLING.above().north()).is(Blocks.RED_MUSHROOM_BLOCK) == top.is(Blocks.RED_MUSHROOM_BLOCK),
				"the ring of " + top);
		helper.succeed();
	}

	/** Twenty trees: every trunk block is bare or has a wet hole, at most three to a tree. */
	@GameTest(skyAccess = true)
	public void rubberGermlingGrowsRubberWoodWithNoResinOutsideItsHoles(GameTestHelper helper) {
		int bare = 0;
		int wet = 0;
		for (int tree = 0; tree < 20; tree++) {
			clear(helper);
			plant(helper, ForestrySoil.HUMUS, ForestrySoil.RUBBER_GERMLING, false);
			boneMeal(helper, 1);
			helper.assertBlockPresent(Blocks.SAND, GROUND);
			int height = trunk(helper, Ic2Resources.RUBBER_WOOD);
			check(helper, height >= SHORTEST && height <= TALLEST, "trunk of " + height);
			helper.assertBlockPresent(Ic2Resources.RUBBER_LEAVES, GERMLING.above(height));
			int holes = 0;
			for (int dy = 0; dy < height; dy++) {
				RubberWoodBlock.Resin resin = helper.getBlockState(GERMLING.above(dy)).getValue(RubberWoodBlock.RESIN);
				if (resin == RubberWoodBlock.Resin.WET) {
					holes++;
				} else {
					check(helper, resin == RubberWoodBlock.Resin.NONE, "a trunk block is " + resin);
					bare++;
				}
			}
			check(helper, holes <= 3, holes + " holes");
			wet += holes;
		}
		check(helper, bare > 0 && wet > 0, bare + " bare blocks and " + wet + " holes in twenty trees");
		helper.succeed();
	}

	/** Walled in: its own ticks leave it there, a change beside it drops one mushroom. */
	@GameTest
	public void mushroomGermlingFallsInTheDarkWhenANeighbourChanges(GameTestHelper helper) {
		helper.setBlock(GROUND, ForestrySoil.HUMUS);
		helper.setBlock(GERMLING.above(), Blocks.STONE);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			helper.setBlock(GERMLING.relative(side), Blocks.STONE);
		}
		// last, so that no wall is the change that drops it
		helper.setBlock(GERMLING, ForestrySoil.MUSHROOM_GERMLING);
		helper.runAfterDelay(LIGHT_TICKS, () -> {
			for (int i = 0; i < 200; i++) {
				helper.randomTick(GERMLING);
			}
			helper.assertBlockPresent(ForestrySoil.MUSHROOM_GERMLING, GERMLING);
			helper.setBlock(GERMLING.north(), Blocks.COBBLESTONE);
			helper.assertBlockPresent(Blocks.AIR, GERMLING);
			int mushrooms = lying(helper, Items.BROWN_MUSHROOM) + lying(helper, Items.RED_MUSHROOM);
			check(helper, mushrooms == 1, mushrooms + " mushrooms on the ground");
			helper.succeed();
		});
	}

	@GameTest(skyAccess = true)
	public void germlingStandsOnHumusBogEarthAndMycelium(GameTestHelper helper) {
		helper.runAfterDelay(LIGHT_TICKS, () -> {
			for (GermlingBlock germling : germlings()) {
				for (Block ground : new Block[] {ForestrySoil.HUMUS, ForestryResources.BOG_EARTH, Blocks.MYCELIUM}) {
					check(helper, stands(helper, germling, ground), germling + " falls on " + ground);
				}
				for (Block ground : new Block[] {Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.SAND}) {
					check(helper, !stands(helper, germling, ground), germling + " stands on " + ground);
				}
			}
			helper.succeed();
		});
	}

	@GameTest(skyAccess = true)
	public void treeGermlingOnBogEarthGrowsAndLeavesSand(GameTestHelper helper) {
		plant(helper, ForestryResources.BOG_EARTH, ForestrySoil.SAPLING_GERMLING, false);
		boneMeal(helper, 1);
		helper.assertBlockPresent(Blocks.OAK_LOG, GERMLING);
		helper.assertBlockPresent(Blocks.SAND, GROUND);
		helper.succeed();
	}

	@GameTest(skyAccess = true)
	public void mushroomGermlingOnHumusNeverGrows(GameTestHelper helper) {
		plant(helper, ForestrySoil.HUMUS, ForestrySoil.MUSHROOM_GERMLING, true);
		int left = boneMeal(helper, 1);
		check(helper, left == 1, "the bone meal was spent");
		checkImmature(helper, ForestrySoil.MUSHROOM_GERMLING);
		helper.assertBlockPresent(ForestrySoil.HUMUS, GROUND);
		helper.succeed();
	}

	@GameTest
	public void humusBesideALogDegradesAndUnderItDoesNot(GameTestHelper helper) {
		BlockPos beside = GROUND.east();
		helper.setBlock(beside.below(), Blocks.STONE);
		helper.setBlock(GROUND, ForestrySoil.HUMUS);
		helper.setBlock(beside, ForestrySoil.HUMUS);
		helper.setBlock(GERMLING, Blocks.OAK_LOG);
		for (int i = 0; i < MANY_TICKS; i++) {
			helper.randomTick(GROUND);
			if (helper.getBlockState(beside).is(ForestrySoil.HUMUS)) {
				helper.randomTick(beside);
			}
		}
		helper.assertBlockPresent(ForestrySoil.HUMUS, GROUND);
		helper.assertBlockProperty(GROUND, HumusBlock.GRADE, 0);
		helper.assertBlockPresent(Blocks.SAND, beside);
		helper.succeed();
	}

	private static GermlingBlock[] germlings() {
		return new GermlingBlock[] {ForestrySoil.SAPLING_GERMLING, ForestrySoil.RUBBER_GERMLING, ForestrySoil.MUSHROOM_GERMLING};
	}

	private static void plant(GameTestHelper helper, Block ground, GermlingBlock germling, boolean mature) {
		helper.setBlock(GROUND.below(), Blocks.STONE);
		helper.setBlock(GROUND, ground);
		helper.setBlock(GERMLING, germling.defaultBlockState().setValue(GermlingBlock.MATURE, mature));
	}

	private static boolean stands(GameTestHelper helper, GermlingBlock germling, Block ground) {
		helper.setBlock(GROUND.below(), Blocks.STONE);
		helper.setBlock(GROUND, ground);
		return germling.defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(GERMLING));
	}

	/** Clicks the germling with {@code count} bone meal in hand, in survival, and gives what is left. */
	private static int boneMeal(GameTestHelper helper, int count) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE_MEAL, count));
		helper.useBlock(GERMLING, player);
		return player.getItemInHand(InteractionHand.MAIN_HAND).getCount();
	}

	private static void checkImmature(GameTestHelper helper, GermlingBlock germling) {
		helper.assertBlockPresent(germling, GERMLING);
		helper.assertBlockProperty(GERMLING, GermlingBlock.MATURE, false);
	}

	/** How many blocks of {@code wood} stand on each other from the germling up. */
	private static int trunk(GameTestHelper helper, Block wood) {
		int height = 0;
		while (helper.getBlockState(GERMLING.above(height)).is(wood)) {
			height++;
		}
		return height;
	}

	/** Empties the box a farm tree may fill. */
	private static void clear(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(GERMLING.offset(-2, 0, -2), GERMLING.offset(2, TALLEST, 2))) {
			helper.setBlock(pos, Blocks.AIR);
		}
	}
}
