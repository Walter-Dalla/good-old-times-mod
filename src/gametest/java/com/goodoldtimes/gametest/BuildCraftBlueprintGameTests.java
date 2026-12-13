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
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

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

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
