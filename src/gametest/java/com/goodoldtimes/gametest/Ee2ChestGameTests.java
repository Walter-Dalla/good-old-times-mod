package com.goodoldtimes.gametest;

import com.goodoldtimes.ee2.AlchemicalChestBlock;
import com.goodoldtimes.ee2.AlchemicalChestBlockEntity;
import com.goodoldtimes.ee2.AlchemicalStorageGeometry;
import com.goodoldtimes.ee2.AlchemicalStorageMenu;
import com.goodoldtimes.ee2.Ee2Chest;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Passive;
import com.goodoldtimes.ee2.KleinStarItem;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the alchemical chest of Equivalent Exchange 2. */
public class Ee2ChestGameTests {
	private static final BlockPos CHEST = new BlockPos(3, 2, 3);
	private static final int LAST = AlchemicalStorageGeometry.SLOTS - 1;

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

	@GameTest
	public void theMenuShowsTheStorageAndThePlayerAtTheirPositions(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		AlchemicalStorageMenu menu = new AlchemicalStorageMenu(1, player.getInventory(), chest, chest::stillValid);
		check(helper, menu.slots.size() == AlchemicalStorageGeometry.SLOTS + 36, "slots: " + menu.slots.size());
		checkSlot(helper, menu.slots.get(0), 0, 12, 5);
		checkSlot(helper, menu.slots.get(LAST), LAST, 228, 131);
		checkSlot(helper, menu.slots.get(LAST + 1), 9, 48, 152);
		checkSlot(helper, menu.slots.get(LAST + 27), 35, 192, 188);
		checkSlot(helper, menu.slots.get(LAST + 28), 0, 48, 210);
		checkSlot(helper, menu.slots.get(LAST + 36), 8, 192, 210);
		menu.removed(player);
		helper.succeed();
	}

	private static void checkSlot(GameTestHelper helper, Slot slot, int index, int x, int y) {
		check(helper, slot.getContainerSlot() == index && slot.x == x && slot.y == y,
				"slot " + slot.getContainerSlot() + " at " + slot.x + ", " + slot.y + ", expected " + index + " at " + x + ", " + y);
	}

	@GameTest
	public void aShiftClickMovesBothWays(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		AlchemicalStorageMenu menu = new AlchemicalStorageMenu(1, player.getInventory(), chest, chest::stillValid);
		chest.setItem(0, new ItemStack(Items.STICK));
		player.getInventory().setItem(2, new ItemStack(Items.APPLE, 12));
		menu.quickMoveStack(player, LAST + 28 + 2);
		check(helper, player.getInventory().getItem(2).isEmpty(), "the hotbar kept " + player.getInventory().getItem(2));
		check(helper, ItemStack.matches(chest.getItem(1), new ItemStack(Items.APPLE, 12)), "slot 1 holds " + chest.getItem(1));
		menu.quickMoveStack(player, 1);
		check(helper, chest.getItem(1).isEmpty(), "slot 1 kept " + chest.getItem(1));
		check(helper, ItemStack.matches(player.getInventory().getItem(8), new ItemStack(Items.APPLE, 12)), "hotbar 8 holds " + player.getInventory().getItem(8));
		menu.removed(player);
		helper.succeed();
	}

	/** Through a real click on the block: a talisman laid in the menu is in the chest; the lid follows the open menu. */
	@GameTest(maxTicks = 60)
	public void theLidOpensWithTheMenuAndClosesAfterIt(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		helper.runBeforeTestEnd(() -> helper.getLevel().getServer().getPlayerList().remove(player));
		player.setGameMode(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 2.0, 5.5)));
		player.setShiftKeyDown(true);
		helper.useBlock(CHEST, player);
		check(helper, !(player.containerMenu instanceof AlchemicalStorageMenu), "a sneaking player opened the chest");
		player.setShiftKeyDown(false);
		helper.useBlock(CHEST, player);
		check(helper, player.containerMenu instanceof AlchemicalStorageMenu, "the menu is " + player.containerMenu);
		check(helper, chest.openCount() == 1 && chest.getOpenNess(1.0F) == 0.0F, "open count " + chest.openCount());
		player.containerMenu.setCarried(new ItemStack(Ee2Passive.TALISMAN_OF_REPAIR));
		player.containerMenu.clicked(LAST, 0, ContainerInput.PICKUP, player);
		check(helper, chest.getItem(LAST).is(Ee2Passive.TALISMAN_OF_REPAIR), "the last slot holds " + chest.getItem(LAST));
		helper.runAfterDelay(5, () -> check(helper, Math.abs(chest.getOpenNess(1.0F) - 0.5F) < 1.0E-4F, "lid after 5 ticks: " + chest.getOpenNess(1.0F)));
		helper.runAfterDelay(12, () -> {
			check(helper, chest.getOpenNess(1.0F) == 1.0F, "lid after 12 ticks: " + chest.getOpenNess(1.0F));
			player.closeContainer();
			check(helper, chest.openCount() == 0, "still open for " + chest.openCount());
		});
		helper.runAfterDelay(24, () -> {
			check(helper, chest.getOpenNess(1.0F) == 0.0F, "lid 12 ticks after closing: " + chest.getOpenNess(1.0F));
			helper.succeed();
		});
	}

	@GameTest
	public void itIsUsableWithinEightBlocks(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		Vec3 centre = Vec3.atCenterOf(helper.absolutePos(CHEST));
		player.snapTo(centre.add(7.9, 0, 0));
		check(helper, chest.stillValid(player), "not usable at 7.9 blocks");
		player.snapTo(centre.add(8.1, 0, 0));
		check(helper, !chest.stillValid(player), "usable at 8.1 blocks");
		player.snapTo(centre);
		helper.setBlock(CHEST, Blocks.AIR);
		check(helper, !chest.stillValid(player), "usable after it was broken");
		helper.succeed();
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
