package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.goodoldtimes.ic2.GeneratorBlock;
import com.goodoldtimes.ic2.GeneratorBlockEntity;
import com.goodoldtimes.ic2.Ic2Generators;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.generator.FuelBurner;
import com.goodoldtimes.ic2.generator.GeneratorKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the IndustrialCraft 2 plain materials: the empty cell, the filled tin can, the fuel values, the UU-matter grid and the scrap box. */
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

	/**
	 * The fuel values of 1.95b: scrap 350 furnace ticks, rubber sapling 80, sugar cane and cactus 50
	 * each, read from the items' furnace-fuel component; a fuel generator fed one of each takes a
	 * quarter of that as its burn time (350 ÷ 4 = 87 ticks of 10 EU for a scrap).
	 */
	@GameTest
	public void scrapBurnsLikeTheSpecSays(GameTestHelper helper) {
		Map<Item, Integer> ticks = Map.of(Ic2Materials.SCRAP, 350, Ic2Resources.RUBBER_SAPLING_ITEM, 80, Items.SUGAR_CANE, 50, Items.CACTUS, 50);
		Map<Item, GeneratorBlockEntity> generators = new LinkedHashMap<>();
		int x = 1;
		for (Map.Entry<Item, Integer> fuel : ticks.entrySet()) {
			check(helper, furnaceTicks(fuel.getKey()) == fuel.getValue(), fuel.getKey() + " burns " + furnaceTicks(fuel.getKey()));
			BlockPos pos = new BlockPos(x, 1, 1);
			helper.setBlock(pos, Ic2Generators.block(GeneratorKind.GENERATOR).defaultBlockState().setValue(GeneratorBlock.FACING, Direction.NORTH));
			GeneratorBlockEntity generator = helper.getBlockEntity(pos, GeneratorBlockEntity.class);
			generator.setItem(GeneratorBlockEntity.FUEL_SLOT, new ItemStack(fuel.getKey()));
			generators.put(fuel.getKey(), generator);
			x += 2;
		}
		helper.succeedWhen(() -> generators.forEach((item, generator) -> {
			check(helper, generator.getItem(GeneratorBlockEntity.FUEL_SLOT).isEmpty(), item + " is still in the slot");
			int expected = ticks.get(item) / FuelBurner.BURN_DIVISOR;
			check(helper, generator.gaugeFull() == expected, item + " gave " + generator.gaugeFull() + " generator ticks, not " + expected);
		}));
	}

	/** A survival player using a scrap box spends one box and gets one stack thrown in front of him. */
	@GameTest
	public void scrapBoxGivesOneStackAndIsConsumed(GameTestHelper helper) {
		Player player = scrapBoxUser(helper, GameType.SURVIVAL);
		ItemStack boxes = player.getItemInHand(InteractionHand.MAIN_HAND);
		check(helper, boxes.is(Ic2Materials.SCRAP_BOX) && boxes.getCount() == 1, "boxes left: " + boxes);
		List<ItemEntity> drops = helper.getEntities(EntityTypes.ITEM, LIQUID, 4.0);
		check(helper, drops.size() == 1 && drops.get(0).getItem().getCount() == 1, "dropped: " + drops.stream().map(ItemEntity::getItem).toList());
		helper.succeed();
	}

	/** In creative mode the box is not spent, and the stack still drops. */
	@GameTest
	public void scrapBoxIsNotSpentInCreative(GameTestHelper helper) {
		Player player = scrapBoxUser(helper, GameType.CREATIVE);
		check(helper, player.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 2, "boxes left: " + player.getItemInHand(InteractionHand.MAIN_HAND));
		check(helper, helper.getEntities(EntityTypes.ITEM, LIQUID, 4.0).size() == 1, "no stack dropped");
		helper.succeed();
	}

	/** A player of {@code mode} at {@link #LIQUID} who has just used one of two scrap boxes. */
	private static Player scrapBoxUser(GameTestHelper helper, GameType mode) {
		Player player = helper.makeMockServerPlayer(mode);
		helper.moveTo(player, Vec3.atBottomCenterOf(LIQUID));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ic2Materials.SCRAP_BOX, 2));
		Ic2Materials.SCRAP_BOX.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		return player;
	}

	/**
	 * The game hands a crafting recipe the grid already cut to its occupied rectangle, so one
	 * UU-matter in the centre and one in the top middle (stone and log in 1.2.5) are the same input
	 * and both give 16 stone.
	 */
	@GameTest
	public void uuMatterGridIsCutToItsShape(GameTestHelper helper) {
		for (int slot : new int[] {4, 1}) {
			List<ItemStack> grid = new ArrayList<>();
			for (int i = 0; i < 9; i++) {
				grid.add(i == slot ? new ItemStack(Ic2Materials.UU_MATTER) : ItemStack.EMPTY);
			}
			CraftingInput input = CraftingInput.of(3, 3, grid);
			check(helper, input.width() == 1 && input.height() == 1, "slot " + slot + ": the input is " + input.width() + " x " + input.height());
			ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
					.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
			check(helper, result.is(Items.STONE) && result.getCount() == 16, "slot " + slot + " gives " + result);
		}
		helper.succeed();
	}

	/** The furnace burn time of {@code item}'s fuel component when it is a plain number, -1 otherwise. */
	private static int furnaceTicks(Item item) {
		CookingFuel fuel = new ItemStack(item).get(DataComponents.COOKING_FUEL);
		return fuel != null && fuel.burnTime() instanceof ResolvableInt.Constant constant ? constant.value() : -1;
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
