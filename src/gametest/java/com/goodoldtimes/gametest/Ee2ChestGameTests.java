package com.goodoldtimes.gametest;

import com.goodoldtimes.ee2.AlchemicalChestBlock;
import com.goodoldtimes.ee2.AlchemicalChestBlockEntity;
import com.goodoldtimes.ee2.Ee2Chest;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Passive;
import com.goodoldtimes.ee2.KleinStarItem;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;

/** In-world checks of the alchemical chest of Equivalent Exchange 2. */
public class Ee2ChestGameTests {
	private static final BlockPos CHEST = new BlockPos(3, 2, 3);
	private static final int LAST = AlchemicalChestBlockEntity.SLOTS - 1;

	@GameTest
	public void theFrontFacesThePlayerWhoPlacesIt(GameTestHelper helper) {
		helper.setBlock(CHEST.below(), Blocks.STONE);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		for (Direction look : Direction.Plane.HORIZONTAL) {
			helper.setBlock(CHEST, Blocks.AIR);
			player.setYRot(look.toYRot());
			helper.placeAt(player, new ItemStack(Ee2Chest.ALCHEMICAL_CHEST_ITEM), CHEST.below(), Direction.UP);
			helper.assertBlockProperty(CHEST, AlchemicalChestBlock.FACING, player.getDirection().getOpposite());
		}
		helper.succeed();
	}

	@GameTest
	public void contentAndDirectionSurviveSaveAndLoad(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		ItemStack star = new ItemStack(Ee2Klein.KLEIN_STAR_EIN);
		KleinStarItem.setPoints(star, 1234);
		chest.setItem(0, star.copy());
		chest.setItem(LAST, new ItemStack(Items.APPLE, 13));

		CompoundTag saved = chest.saveWithFullMetadata(helper.getLevel().registryAccess());
		AlchemicalChestBlockEntity loaded = new AlchemicalChestBlockEntity(helper.absolutePos(CHEST), helper.getBlockState(CHEST));
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		helper.getLevel().setBlockEntity(loaded);

		AlchemicalChestBlockEntity again = helper.getBlockEntity(CHEST, AlchemicalChestBlockEntity.class);
		check(helper, again != chest, "the chest was not loaded again");
		check(helper, ItemStack.matches(again.getItem(0), star), "slot 0 holds " + again.getItem(0));
		check(helper, ItemStack.matches(again.getItem(LAST), new ItemStack(Items.APPLE, 13)), "the last slot holds " + again.getItem(LAST));
		check(helper, again.countItem(Items.APPLE) == 13, "the apples were copied");
		helper.assertBlockProperty(CHEST, AlchemicalChestBlock.FACING, Direction.EAST);
		helper.succeed();
	}

	@GameTest
	public void breakingItDropsTheContentWithItsComponents(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		ItemStack star = new ItemStack(Ee2Klein.KLEIN_STAR_EIN);
		KleinStarItem.setPoints(star, 1234);
		chest.setItem(5, star.copy());
		chest.setItem(LAST, new ItemStack(Items.APPLE, 64));
		helper.destroyBlock(CHEST);
		int apples = 0;
		int stars = 0;
		for (ItemEntity entity : helper.getEntities(EntityTypes.ITEM, CHEST, 3.0)) {
			ItemStack stack = entity.getItem();
			apples += stack.is(Items.APPLE) ? stack.getCount() : 0;
			stars += ItemStack.matches(stack, star) ? 1 : 0;
		}
		check(helper, apples == 64 && stars == 1, "dropped " + apples + " apples and " + stars + " charged stars");
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void aTalismanRepairsOnTheTwentyFirstTickAndThenEveryTwenty(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
		pickaxe.setDamageValue(10);
		chest.setItem(0, new ItemStack(Ee2Passive.TALISMAN_OF_REPAIR));
		chest.setItem(LAST, pickaxe);
		for (int[] expected : new int[][] {{20, 10}, {21, 9}, {40, 9}, {41, 8}}) {
			helper.runAfterDelay(expected[0], () -> check(helper, chest.getItem(LAST).getDamageValue() == expected[1],
					"after " + expected[0] + " ticks the damage is " + chest.getItem(LAST).getDamageValue()));
		}
		helper.runAfterDelay(42, helper::succeed);
	}

	/** An alchemical chest whose front faces east. */
	private static AlchemicalChestBlockEntity chest(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Ee2Chest.ALCHEMICAL_CHEST.defaultBlockState().setValue(AlchemicalChestBlock.FACING, Direction.EAST));
		return helper.getBlockEntity(pos, AlchemicalChestBlockEntity.class);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, message);
	}
}
