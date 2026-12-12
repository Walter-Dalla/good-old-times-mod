package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.ic2.Ic2Materials;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the IndustrialCraft 2 plain materials: the empty cell and the filled tin can. */
public class Ic2MaterialGameTests {
	/** The liquid under test, walled in by stone so that it does not spread. */
	private static final BlockPos LIQUID = new BlockPos(3, 1, 3);

	/** An empty cell used while looking down at a water source takes it: the source is gone, one cell became a water cell. */
	@GameTest
	public void emptyCellTakesAWaterSource(GameTestHelper helper) {
		pool(helper);
		helper.setBlock(LIQUID, Blocks.WATER);
		Player player = playerAbove(helper, new ItemStack(Ic2Materials.EMPTY_CELL, 3));
		Ic2Materials.EMPTY_CELL.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, helper.getBlockState(LIQUID).isAir(), "the source is still there: " + helper.getBlockState(LIQUID));
		check(helper, count(player, Ic2Materials.EMPTY_CELL) == 2, "empty cells left: " + count(player, Ic2Materials.EMPTY_CELL));
		check(helper, count(player, Ic2Materials.WATER_CELL) == 1, "water cells: " + count(player, Ic2Materials.WATER_CELL));
		helper.succeed();
	}

	/** Flowing water is not a source: the cell does nothing and the water stays. */
	@GameTest
	public void emptyCellIgnoresFlowingWater(GameTestHelper helper) {
		pool(helper);
		helper.setBlock(LIQUID, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 2));
		Player player = playerAbove(helper, new ItemStack(Ic2Materials.EMPTY_CELL, 3));
		Ic2Materials.EMPTY_CELL.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, helper.getBlockState(LIQUID).getBlock() == Blocks.WATER, "the flowing water is gone: " + helper.getBlockState(LIQUID));
		check(helper, count(player, Ic2Materials.EMPTY_CELL) == 3, "empty cells left: " + count(player, Ic2Materials.EMPTY_CELL));
		check(helper, count(player, Ic2Materials.WATER_CELL) == 0, "water cells: " + count(player, Ic2Materials.WATER_CELL));
		helper.succeed();
	}

	/** The line of sight passes through flowing water to the source behind it, which the cell takes. */
	@GameTest
	public void emptyCellReachesTheSourceBehindFlowingWater(GameTestHelper helper) {
		pool(helper);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			helper.setBlock(LIQUID.above().relative(side), Blocks.STONE);
		}
		helper.setBlock(LIQUID, Blocks.WATER);
		helper.setBlock(LIQUID.above(), Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 8));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.moveTo(player, Vec3.atBottomCenterOf(LIQUID.above(2)));
		player.setXRot(90.0F);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ic2Materials.EMPTY_CELL, 3));
		Ic2Materials.EMPTY_CELL.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, helper.getBlockState(LIQUID).isAir(), "the source is still there: " + helper.getBlockState(LIQUID));
		check(helper, helper.getBlockState(LIQUID.above()).getBlock() == Blocks.WATER,
				"the flowing water was taken: " + helper.getBlockState(LIQUID.above()));
		check(helper, count(player, Ic2Materials.EMPTY_CELL) == 2, "empty cells left: " + count(player, Ic2Materials.EMPTY_CELL));
		check(helper, count(player, Ic2Materials.WATER_CELL) == 1, "water cells: " + count(player, Ic2Materials.WATER_CELL));
		helper.succeed();
	}

	/** A lava source becomes a lava cell. */
	@GameTest
	public void emptyCellTakesALavaSource(GameTestHelper helper) {
		pool(helper);
		helper.setBlock(LIQUID, Blocks.LAVA);
		Player player = playerAbove(helper, new ItemStack(Ic2Materials.EMPTY_CELL, 3));
		Ic2Materials.EMPTY_CELL.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, helper.getBlockState(LIQUID).isAir(), "the source is still there: " + helper.getBlockState(LIQUID));
		check(helper, count(player, Ic2Materials.EMPTY_CELL) == 2, "empty cells left: " + count(player, Ic2Materials.EMPTY_CELL));
		check(helper, count(player, Ic2Materials.LAVA_CELL) == 1, "lava cells: " + count(player, Ic2Materials.LAVA_CELL));
		helper.succeed();
	}

	/** With no room for the filled cell, nothing happens: the source stays and no empty cell is used. */
	@GameTest
	public void emptyCellDoesNothingWithAFullInventory(GameTestHelper helper) {
		pool(helper);
		helper.setBlock(LIQUID, Blocks.WATER);
		Player player = playerAbove(helper, new ItemStack(Ic2Materials.EMPTY_CELL, 3));
		fillAllButTheHand(player);
		Ic2Materials.EMPTY_CELL.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, helper.getBlockState(LIQUID).getBlock() == Blocks.WATER, "the source was taken: " + helper.getBlockState(LIQUID));
		check(helper, count(player, Ic2Materials.EMPTY_CELL) == 3, "empty cells left: " + count(player, Ic2Materials.EMPTY_CELL));
		check(helper, count(player, Ic2Materials.WATER_CELL) == 0, "water cells: " + count(player, Ic2Materials.WATER_CELL));
		helper.succeed();
	}

	/** With no room for the empty tin can, it falls at the player's feet. */
	@GameTest
	public void filledTinCanDropsTheCanWhenTheInventoryIsFull(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.moveTo(player, Vec3.atBottomCenterOf(LIQUID));
		ItemStack food = new ItemStack(Ic2Materials.FILLED_TIN_CAN, 2);
		player.setItemInHand(InteractionHand.MAIN_HAND, food);
		fillAllButTheHand(player);
		Ic2Materials.FILLED_TIN_CAN.finishUsingItem(food, helper.getLevel(), player);
		check(helper, count(player, Ic2Materials.TIN_CAN) == 0, "empty tin cans in the inventory: " + count(player, Ic2Materials.TIN_CAN));
		List<ItemEntity> drops = helper.getEntities(EntityTypes.ITEM, LIQUID, 1.5);
		int cans = drops.stream().map(ItemEntity::getItem).filter(stack -> stack.is(Ic2Materials.TIN_CAN)).mapToInt(ItemStack::getCount).sum();
		check(helper, cans == 1, "tin cans dropped at the feet: " + cans);
		helper.succeed();
	}

	/** Eating a filled tin can feeds 2, heals 2 and leaves an empty tin can in the inventory. */
	@GameTest
	public void filledTinCanGivesTheCanBack(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack food = new ItemStack(Ic2Materials.FILLED_TIN_CAN, 2);
		player.setItemInHand(InteractionHand.MAIN_HAND, food);
		player.setHealth(10.0F);
		player.getFoodData().setFoodLevel(10);
		ItemStack left = Ic2Materials.FILLED_TIN_CAN.finishUsingItem(food, helper.getLevel(), player);
		check(helper, left.getCount() == 1, "filled cans left: " + left.getCount());
		check(helper, count(player, Ic2Materials.TIN_CAN) == 1, "empty tin cans: " + count(player, Ic2Materials.TIN_CAN));
		check(helper, player.getFoodData().getFoodLevel() == 12, "food level " + player.getFoodData().getFoodLevel());
		check(helper, player.getHealth() == 12.0F, "health " + player.getHealth());
		helper.succeed();
	}

	/** Stone under and around {@link #LIQUID}, so the liquid put there stays as it is. */
	private static void pool(GameTestHelper helper) {
		helper.setBlock(LIQUID.below(), Blocks.STONE);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			helper.setBlock(LIQUID.relative(side), Blocks.STONE);
		}
	}

	/** A survival player standing just above {@link #LIQUID}, looking straight down, holding {@code stack}. */
	private static Player playerAbove(GameTestHelper helper, ItemStack stack) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.moveTo(player, Vec3.atBottomCenterOf(LIQUID.above()));
		player.setXRot(90.0F);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		return player;
	}

	/** Every main-inventory slot but the selected one (the hand) holds a full stack of stone. */
	private static void fillAllButTheHand(Player player) {
		Inventory inventory = player.getInventory();
		for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
			if (slot != inventory.getSelectedSlot()) {
				inventory.setItem(slot, new ItemStack(Items.STONE, 64));
			}
		}
	}

	private static int count(Player player, Item item) {
		Inventory inventory = player.getInventory();
		int total = 0;
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.is(item)) {
				total += stack.getCount();
			}
		}
		return total;
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
