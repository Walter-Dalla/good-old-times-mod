package com.goodoldtimes.gametest;

import java.util.List;
import java.util.function.Predicate;

import com.goodoldtimes.forestry.BogEarthBlock;
import com.goodoldtimes.forestry.BogEarthRule;
import com.goodoldtimes.forestry.ForestryResources;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

/** In-world checks of the Forestry base: the apatite ore, bog earth and peat. */
public class ForestryGameTests {
	/** The block under test. */
	private static final BlockPos BLOCK = new BlockPos(3, 1, 3);
	/** More moistened random ticks than the bog earth needs to reach its last maturity. */
	private static final int FORCED_TICKS = 5;

	/** A stone pickaxe is the right tool and the ore gives one apatite; a wooden pickaxe is not enough. */
	@GameTest
	public void apatiteOreDropsOneApatiteToAStonePickaxe(GameTestHelper helper) {
		helper.setBlock(BLOCK, ForestryResources.APATITE_ORE);
		BlockState ore = helper.getBlockState(BLOCK);
		ItemStack pickaxe = new ItemStack(Items.STONE_PICKAXE);
		check(helper, ore.requiresCorrectToolForDrops(), "the ore drops without a tool");
		check(helper, pickaxe.isCorrectToolForDrops(ore), "a stone pickaxe is not the right tool");
		check(helper, !new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(ore), "a wooden pickaxe is enough");
		List<ItemStack> drops = drops(helper, pickaxe);
		check(helper, drops.size() == 1 && drops.get(0).is(ForestryResources.APATITE) && drops.get(0).getCount() == 1, "drops " + drops);
		helper.succeed();
	}

	/**
	 * Water beside it: each forced random tick whose draw comes out 0 raises the maturity, up to the
	 * last, which shows peat and drops one peat and one dirt.
	 */
	@GameTest
	public void bogEarthMaturesBesideWater(GameTestHelper helper) {
		helper.setBlock(BLOCK, ForestryResources.BOG_EARTH);
		pool(helper, BLOCK.east());
		helper.setBlock(BLOCK.east(), Blocks.WATER);
		forceTicks(helper);
		check(helper, maturity(helper) == BogEarthRule.MAX_MATURITY, "maturity " + maturity(helper));
		List<ItemStack> drops = drops(helper, new ItemStack(Items.WOODEN_SHOVEL));
		check(helper, drops.size() == 2 && drops.get(0).is(ForestryResources.PEAT) && drops.get(0).getCount() == 1
				&& drops.get(1).is(Items.DIRT) && drops.get(1).getCount() == 1, "drops " + drops);
		helper.succeed();
	}

	/** Flowing water on a corner of the 3 x 3 counts too. */
	@GameTest
	public void bogEarthMaturesBesideFlowingWaterOnACorner(GameTestHelper helper) {
		helper.setBlock(BLOCK, ForestryResources.BOG_EARTH);
		BlockPos corner = BLOCK.north().west();
		pool(helper, corner);
		helper.setBlock(corner, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 1));
		forceTicks(helper);
		check(helper, maturity(helper) == BogEarthRule.MAX_MATURITY, "maturity " + maturity(helper));
		helper.succeed();
	}

	/** With no water in its layer (water above it does not count) it never matures and drops itself. */
	@GameTest
	public void bogEarthWithoutWaterNeverMatures(GameTestHelper helper) {
		helper.setBlock(BLOCK, ForestryResources.BOG_EARTH);
		helper.setBlock(BLOCK.above(), Blocks.WATER);
		forceTicks(helper);
		check(helper, maturity(helper) == 0, "maturity " + maturity(helper));
		List<ItemStack> drops = drops(helper, ItemStack.EMPTY);
		check(helper, drops.size() == 1 && drops.get(0).is(ForestryResources.BOG_EARTH_ITEM), "drops " + drops);
		helper.succeed();
	}

	/** Peat is a furnace fuel of 1600 ticks. */
	@GameTest
	public void peatBurns1600TicksInAFurnace(GameTestHelper helper) {
		CookingFuel fuel = new ItemStack(ForestryResources.PEAT).get(DataComponents.COOKING_FUEL);
		check(helper, fuel != null && fuel.burnTime() instanceof ResolvableInt.Constant constant && constant.value() == 1600,
				"peat fuel " + fuel);
		helper.succeed();
	}

	/** Random ticks on {@link #BLOCK}, each with a random whose 1-in-13 draw comes out 0. */
	private static void forceTicks(GameTestHelper helper) {
		long seed = seedWhere(random -> random.nextInt(BogEarthRule.MATURE_CHANCE) == 0);
		for (int i = 0; i < FORCED_TICKS; i++) {
			helper.getBlockState(BLOCK).randomTick(helper.getLevel(), helper.absolutePos(BLOCK), RandomSource.create(seed));
		}
	}

	/** Stone under and around {@code water}, so the water put there stays as it is. */
	private static void pool(GameTestHelper helper, BlockPos water) {
		helper.setBlock(water.below(), Blocks.STONE);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (!water.relative(side).equals(BLOCK)) {
				helper.setBlock(water.relative(side), Blocks.STONE);
			}
		}
	}

	private static int maturity(GameTestHelper helper) {
		return helper.getBlockState(BLOCK).getValue(BogEarthBlock.MATURITY);
	}

	/** What {@link #BLOCK} drops to a survival player holding {@code tool}. */
	private static List<ItemStack> drops(GameTestHelper helper, ItemStack tool) {
		ServerLevel level = helper.getLevel();
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		return Block.getDrops(helper.getBlockState(BLOCK), level, helper.absolutePos(BLOCK), null, player, tool);
	}

	/** The first seed whose fresh random passes {@code rolls}. */
	private static long seedWhere(Predicate<RandomSource> rolls) {
		for (long seed = 0; ; seed++) {
			if (rolls.test(RandomSource.create(seed))) {
				return seed;
			}
		}
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
