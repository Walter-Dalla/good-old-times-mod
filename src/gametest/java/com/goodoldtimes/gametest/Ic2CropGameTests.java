package com.goodoldtimes.gametest;

import java.util.List;
import java.util.Random;

import com.goodoldtimes.ic2.CropBlock;
import com.goodoldtimes.ic2.CropBlockEntity;
import com.goodoldtimes.ic2.Ic2Crops;
import com.goodoldtimes.ic2.crop.CropRule;
import com.goodoldtimes.ic2.crop.CropSpecies;
import com.goodoldtimes.ic2.crop.CropState;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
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

	/**
	 * Wheat seeds on an empty stick plant wheat of size 1 with stats 1, 1, 1 and scan level 1, using
	 * one seed; three poppies are one short of a rose.
	 */
	@GameTest
	public void wheatSeedPlantsWheatOnTheStick(GameTestHelper helper) {
		CropBlockEntity stick = litStick(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack poppies = new ItemStack(Items.POPPY, 3);
		check(helper, !stick.rightClick(player, poppies) && poppies.getCount() == 3, "three poppies planted a rose");
		ItemStack seeds = new ItemStack(Items.WHEAT_SEEDS, 3);
		check(helper, stick.rightClick(player, seeds), "the wheat seeds were refused");
		CropState crop = stick.crop();
		check(helper, crop.species == CropSpecies.WHEAT.id() && crop.size == 1, "planted " + crop.species + " size " + crop.size);
		check(helper, crop.growth == 1 && crop.gain == 1 && crop.resistance == 1 && crop.scanLevel == 1,
				"stats " + crop.growth + " " + crop.gain + " " + crop.resistance + " scan " + crop.scanLevel);
		check(helper, seeds.getCount() == 2, "seeds left: " + seeds.getCount());
		check(helper, !stick.rightClick(player, seeds) && seeds.getCount() == 2, "a second plant went on the stick");
		helper.succeedWhen(() -> check(helper,
				helper.getBlockState(STICK).getValue(CropBlock.SPECIES) == CropSpecies.WHEAT.id() + 1,
				"the block shows " + helper.getBlockState(STICK)));
	}

	/** Driven tick by tick, wheat in good light reaches size 2 after some crop ticks, never before the first. */
	@GameTest
	public void cropGrowsOneSizeAfterEnoughTicks(GameTestHelper helper) {
		CropBlockEntity stick = litStick(helper);
		check(helper, stick.tryPlantIn(CropSpecies.WHEAT.id(), 1, 1, 1, 1, 1), "the wheat could not be planted");
		BlockPos absolute = helper.absolutePos(STICK);
		int ticks = 0;
		while (stick.crop().size == 1 && ticks < CropRule.TICK_RATE * 200) {
			CropBlockEntity.serverTick(helper.getLevel(), absolute, helper.getBlockState(STICK), stick);
			ticks++;
		}
		check(helper, stick.crop().size == 2, "size after " + ticks + " ticks: " + stick.crop().size);
		check(helper, ticks > CropRule.TICK_RATE, "grew after " + ticks + " ticks");
		check(helper, stick.crop().growthPoints == 0, "growth points after growing: " + stick.crop().growthPoints);
		check(helper, helper.getBlockState(STICK).getValue(CropBlock.SIZE) == 2, "the block shows " + helper.getBlockState(STICK));
		helper.succeed();
	}

	/**
	 * Ripe wheat with gain 31 (harvest chance 0.95 x 1.03^31, above 2) gives at least two wheat on a
	 * right click and goes back to size 2.
	 */
	@GameTest
	public void harvestGivesTheGainAndReturnsToSizeAfterHarvest(GameTestHelper helper) {
		CropBlockEntity stick = litStick(helper);
		stick.setRandomForTest(new Random(7));
		check(helper, stick.tryPlantIn(CropSpecies.WHEAT.id(), 1, 1, 31, 1, 1), "the wheat could not be planted");
		stick.crop().size = 7;
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		check(helper, stick.rightClick(player, ItemStack.EMPTY), "the ripe wheat was not harvested");
		check(helper, stick.crop().size == 2, "size after harvest: " + stick.crop().size);
		check(helper, stick.crop().species == CropSpecies.WHEAT.id(), "the plant is gone: " + stick.crop().species);
		int wheat = dropped(helper, Items.WHEAT);
		check(helper, wheat >= 2, "wheat harvested: " + wheat);
		check(helper, !stick.rightClick(player, ItemStack.EMPTY), "unripe wheat was harvested");
		helper.succeed();
	}

	/** A stick on wet farmland with glowstone beside it (light 14 at the stick). */
	private static CropBlockEntity litStick(GameTestHelper helper) {
		plant(helper);
		helper.setBlock(STICK.south(), Blocks.GLOWSTONE);
		return helper.getBlockEntity(STICK, CropBlockEntity.class);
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
