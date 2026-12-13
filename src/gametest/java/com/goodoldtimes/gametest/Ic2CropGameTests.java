package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.ic2.CropBlockEntity;
import com.goodoldtimes.ic2.Ic2Crops;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;

/** In-world checks of the IndustrialCraft 2 crop area. */
public class Ic2CropGameTests {
	/** The crop stick under test, on farmland. */
	private static final BlockPos STICK = new BlockPos(3, 2, 3);

	/** The sticks stand on farmland only; with the farmland gone they break and drop one stick. */
	@GameTest
	public void cropStickStandsOnFarmland(GameTestHelper helper) {
		BlockPos stone = new BlockPos(5, 2, 5);
		helper.setBlock(stone.below(), Blocks.STONE);
		check(helper, !Ic2Crops.CROP.defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(stone)),
				"the sticks stand on stone");
		plant(helper);
		check(helper, Ic2Crops.CROP.defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(STICK)),
				"the sticks do not stand on farmland");
		check(helper, helper.getBlockEntity(STICK, CropBlockEntity.class).crop().species < 0, "a new stick holds a plant");
		helper.setBlock(STICK.below(), Blocks.DIRT);
		check(helper, helper.getBlockState(STICK).isAir(), "the sticks stayed on dirt: " + helper.getBlockState(STICK));
		check(helper, dropped(helper, Ic2Crops.CROP_ITEM) == 1, "sticks dropped: " + dropped(helper, Ic2Crops.CROP_ITEM));
		helper.succeed();
	}

	/** Wet farmland with a crop stick on it at {@link #STICK}. */
	private static void plant(GameTestHelper helper) {
		helper.setBlock(STICK.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE));
		helper.setBlock(STICK, Ic2Crops.CROP);
	}

	/** How many of {@code item} lie around {@link #STICK}. */
	private static int dropped(GameTestHelper helper, Item item) {
		List<ItemEntity> items = helper.getEntities(EntityTypes.ITEM, STICK, 2.0);
		return items.stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
