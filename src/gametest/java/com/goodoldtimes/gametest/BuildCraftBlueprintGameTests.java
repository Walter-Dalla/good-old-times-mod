package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.buildcraft.BlueprintBlockRules;
import com.goodoldtimes.buildcraft.BlueprintCell;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** In-world checks of the blueprints, the architect and the library of BuildCraft Builders. */
public class BuildCraftBlueprintGameTests {
	private static final BlockPos FROM = new BlockPos(1, 1, 1);
	private static final BlockPos TO = new BlockPos(5, 1, 1);

	/** A barrel with items is captured and built elsewhere holding the same items (owner decision 1). */
	@GameTest
	public void defaultRuleCopiesStateAndBlockEntityData(GameTestHelper helper) {
		BlockState state = Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP);
		helper.setBlock(FROM, state);
		BarrelBlockEntity barrel = helper.getBlockEntity(FROM, BarrelBlockEntity.class);
		ItemStack first = new ItemStack(Items.EMERALD, 7);
		ItemStack last = new ItemStack(Items.APPLE, 13);
		barrel.setItem(0, first.copy());
		barrel.setItem(26, last.copy());
		ServerLevel level = helper.getLevel();

		BlueprintCell cell = BlueprintBlockRules.capture(level, helper.absolutePos(FROM));
		check(helper, cell != null && cell.state() == state, "captured " + cell);
		check(helper, cell.hasBlockEntityData(), "no block entity data captured");
		List<ItemStack> cost = BlueprintBlockRules.requirements(cell);
		check(helper, cost.size() == 1 && ItemStack.matches(cost.get(0), new ItemStack(Items.BARREL)), "cost " + cost);
		check(helper, BlueprintBlockRules.valid(cell, level, helper.absolutePos(FROM)), "the barrel is not valid where it stands");
		check(helper, !BlueprintBlockRules.valid(cell, level, helper.absolutePos(TO)), "air is valid for a barrel");

		BlueprintBlockRules.build(cell, level, helper.absolutePos(TO));
		helper.assertBlockState(TO, built -> built == state, built -> Component.literal("built " + built));
		BarrelBlockEntity copy = helper.getBlockEntity(TO, BarrelBlockEntity.class);
		check(helper, ItemStack.matches(copy.getItem(0), first), "slot 0 holds " + copy.getItem(0));
		check(helper, ItemStack.matches(copy.getItem(26), last), "slot 26 holds " + copy.getItem(26));
		check(helper, ItemStack.matches(barrel.getItem(0), first), "the captured barrel lost its items");
		helper.succeed();
	}

	/** One left turn of a blueprint turns a furnace facing north to face east (one turn of the original). */
	@GameTest
	public void oneLeftTurnTurnsAFurnaceFromNorthToEast(GameTestHelper helper) {
		helper.setBlock(FROM, Blocks.FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, Direction.NORTH));
		BlueprintCell cell = BlueprintBlockRules.capture(helper.getLevel(), helper.absolutePos(FROM));
		BlueprintCell turned = BlueprintBlockRules.rotateLeft(cell);
		Direction facing = turned.state().getValue(AbstractFurnaceBlock.FACING);
		check(helper, facing == Direction.EAST, "turned furnace faces " + facing);
		helper.succeed();
	}

	/** A chest with items is captured with them, built at its new place empty, and costs one chest. */
	@GameTest
	public void chestIsBuiltEmpty(GameTestHelper helper) {
		helper.setBlock(FROM, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST));
		helper.getBlockEntity(FROM, ChestBlockEntity.class).setItem(3, new ItemStack(Items.DIAMOND, 5));
		ServerLevel level = helper.getLevel();

		BlueprintCell cell = BlueprintBlockRules.capture(level, helper.absolutePos(FROM));
		List<ItemStack> cost = BlueprintBlockRules.requirements(cell);
		check(helper, cost.size() == 1 && ItemStack.matches(cost.get(0), new ItemStack(Items.CHEST)), "cost " + cost);

		BlueprintBlockRules.build(cell, level, helper.absolutePos(TO));
		helper.assertBlockProperty(TO, ChestBlock.FACING, Direction.EAST);
		check(helper, helper.getBlockEntity(TO, ChestBlockEntity.class).isEmpty(), "the built chest is not empty");
		check(helper, !helper.getBlockEntity(FROM, ChestBlockEntity.class).isEmpty(), "the captured chest was emptied");
		helper.succeed();
	}

	/** The lower half of a door builds both halves and costs one door; the upper half is ignored and free. */
	@GameTest
	public void doorIsBuiltOnceFromItsLowerHalf(GameTestHelper helper) {
		helper.setBlock(FROM.below(), Blocks.STONE);
		helper.setBlock(TO.below(), Blocks.STONE);
		BlockState lower = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
		helper.setBlock(FROM, lower);
		helper.setBlock(FROM.above(), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
		ServerLevel level = helper.getLevel();

		BlueprintCell lowerCell = BlueprintBlockRules.capture(level, helper.absolutePos(FROM));
		BlueprintCell upperCell = BlueprintBlockRules.capture(level, helper.absolutePos(FROM.above()));
		check(helper, !BlueprintBlockRules.ignored(lowerCell), "the lower half is ignored");
		check(helper, BlueprintBlockRules.ignored(upperCell), "the upper half is not ignored");
		check(helper, BlueprintBlockRules.requirements(upperCell).isEmpty(), "the upper half costs " + BlueprintBlockRules.requirements(upperCell));
		List<ItemStack> cost = BlueprintBlockRules.requirements(lowerCell);
		check(helper, cost.size() == 1 && ItemStack.matches(cost.get(0), new ItemStack(Items.OAK_DOOR)), "cost " + cost);

		BlueprintBlockRules.build(upperCell, level, helper.absolutePos(TO.above()));
		helper.assertBlockPresent(Blocks.AIR, TO.above());
		BlueprintBlockRules.build(lowerCell, level, helper.absolutePos(TO));
		helper.assertBlockState(TO, state -> state == lower, state -> Component.literal("lower " + state));
		helper.assertBlockState(TO.above(), state -> state == lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER),
				state -> Component.literal("upper " + state));
		helper.succeed();
	}

	/** Flowing water is ignored, valid anywhere and free; a source costs a water bucket and is built as a source. */
	@GameTest
	public void flowingWaterIsIgnored(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlueprintCell flowing = BlueprintCell.of(Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 3));
		check(helper, BlueprintBlockRules.ignored(flowing), "flowing water is not ignored");
		check(helper, BlueprintBlockRules.valid(flowing, level, helper.absolutePos(TO)), "flowing water is not valid over air");
		check(helper, BlueprintBlockRules.requirements(flowing).isEmpty(), "flowing water costs " + BlueprintBlockRules.requirements(flowing));
		BlueprintBlockRules.build(flowing, level, helper.absolutePos(TO));
		helper.assertBlockPresent(Blocks.AIR, TO);

		BlueprintCell source = BlueprintCell.of(Blocks.WATER.defaultBlockState());
		check(helper, !BlueprintBlockRules.ignored(source), "a source is ignored");
		check(helper, !BlueprintBlockRules.valid(source, level, helper.absolutePos(TO)), "a source is valid over air");
		List<ItemStack> cost = BlueprintBlockRules.requirements(source);
		check(helper, cost.size() == 1 && ItemStack.matches(cost.get(0), new ItemStack(Items.WATER_BUCKET)), "cost " + cost);
		BlueprintBlockRules.build(source, level, helper.absolutePos(TO));
		check(helper, BlueprintBlockRules.valid(source, level, helper.absolutePos(TO)), "the built source is not valid");
		helper.succeed();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
