package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.ee2.AlchemicalChestBlock;
import com.goodoldtimes.ee2.AlchemicalChestBlockEntity;
import com.goodoldtimes.ee2.AlchemicalStorageGeometry;
import com.goodoldtimes.ee2.AlchemicalStorageMenu;
import com.goodoldtimes.ee2.Ee2Chest;
import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.Ee2Passive;
import com.goodoldtimes.ee2.Ee2Torch;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.storage.StorageAdapter;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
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

		reload(helper, chest);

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

	/** The numbers of the rule's own test: the ingot comes on the 26th tick, 4 EMC and 40 cobblestone are left. */
	@GameTest(maxTicks = 60)
	public void aGemTurnsCobblestoneIntoAnIronIngot(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		for (int slot = 0; slot < 4; slot++) {
			chest.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
		}
		chest.setItem(4, new ItemStack(Items.COBBLESTONE, 44));
		chest.setItem(LAST, new ItemStack(Ee2Passive.GEM_OF_ETERNAL_DENSITY));
		check(helper, chest.getItem(LAST).getOrDefault(Ee2Components.ACTIVE, false), "the gem was not switched on");
		helper.runAfterDelay(25, () -> check(helper, chest.countItem(Items.IRON_INGOT) == 0, "an ingot before the 26th tick"));
		helper.runAfterDelay(26, () -> check(helper, chest.countItem(Items.IRON_INGOT) == 1, "no ingot on the 26th tick"));
		helper.runAfterDelay(40, () -> {
			checkGem(helper, chest.getItem(LAST), 4);
			check(helper, chest.countItem(Items.IRON_INGOT) == 1 && chest.countItem(Items.COBBLESTONE) == 40,
					chest.countItem(Items.IRON_INGOT) + " ingots, " + chest.countItem(Items.COBBLESTONE) + " cobblestone");
			helper.succeed();
		});
	}

	/** A name and a stored EMC make the gem a stack unlike a new one; it works all the same, and so after a reload. */
	@GameTest
	public void aNamedGemWithStoredEmcKeepsCondensing(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		ItemStack gem = gem(250);
		gem.set(DataComponents.CUSTOM_NAME, Component.literal("Old Faithful"));
		chest.setItem(0, gem);
		chest.setItem(1, new ItemStack(Items.COBBLESTONE, 10));
		AlchemicalChestBlockEntity loaded = reload(helper, chest);
		helper.runAfterDelay(3, () -> {
			checkGem(helper, loaded.getItem(0), 4);
			check(helper, loaded.getItem(0).has(DataComponents.CUSTOM_NAME), "the gem lost its name");
			check(helper, loaded.countItem(Items.IRON_INGOT) == 1 && loaded.countItem(Items.COBBLESTONE) == 0, "the ingot was not made");
			helper.succeed();
		});
	}

	@GameTest
	public void aFullChestMakesNothingAndTheGemKeepsItsEmc(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		fill(chest);
		chest.setItem(0, gem(300));
		helper.runAfterDelay(5, () -> {
			checkGem(helper, chest.getItem(0), 300);
			check(helper, chest.countItem(Items.IRON_INGOT) == 0 && chest.countItem(Items.BEDROCK) == 64 * LAST, "the content changed");
			chest.setItem(7, ItemStack.EMPTY);
		});
		helper.runAfterDelay(8, () -> {
			checkGem(helper, chest.getItem(0), 44);
			check(helper, ItemStack.matches(chest.getItem(7), new ItemStack(Items.IRON_INGOT)), "slot 7 holds " + chest.getItem(7));
			helper.succeed();
		});
	}

	@GameTest
	public void theCondenserEatsSigns(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		chest.setItem(0, gem(0));
		chest.setItem(1, new ItemStack(Items.OAK_SIGN, 16));
		helper.runAfterDelay(8, () -> {
			check(helper, chest.countItem(Items.OAK_SIGN) == 0 && chest.countItem(Items.IRON_INGOT) == 1, "the signs were not condensed");
			helper.succeed();
		});
	}

	/** Told by the original's blocks: the note block and the matter blocks have no block entity today. */
	@GameTest
	public void theCondenserSparesWhatHadABlockEntityInTheOriginal(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		List<Item> kept = List.of(Items.NOTE_BLOCK, Items.CHEST, Items.FURNACE, Ee2Materials.DARK_MATTER_BLOCK_ITEM, Ee2Materials.RED_MATTER_BLOCK_ITEM,
				Ee2Materials.RED_MATTER, Ee2Klein.KLEIN_STAR_EIN);
		chest.setItem(0, gem(465_000));
		for (int i = 0; i < kept.size(); i++) {
			chest.setItem(i + 1, new ItemStack(kept.get(i)));
		}
		helper.runAfterDelay(8, () -> {
			for (int i = 0; i < kept.size(); i++) {
				check(helper, chest.getItem(i + 1).is(kept.get(i)), kept.get(i) + " was condensed");
			}
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void aBandPullsAnItemFourBlocksAwayIntoTheChest(GameTestHelper helper) {
		for (int x = 0; x < 8; x++) {
			helper.setBlock(x, 1, 3, Blocks.STONE);
		}
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		chest.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		drop(helper, new ItemStack(Items.EMERALD, 5), new Vec3(7.5, 2.0, 3.5));
		helper.succeedWhen(() -> {
			check(helper, ItemStack.matches(chest.getItem(1), new ItemStack(Items.EMERALD, 5)), "slot 1 holds " + chest.getItem(1));
			chest.clearContent();
		});
	}

	/** Laid in a chest that has already ticked, the items start to work; taken out, they stop. */
	@GameTest(maxTicks = 100)
	public void effectsFollowTheItemsPutInAndTakenOut(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
		pickaxe.setDamageValue(10);
		chest.setItem(LAST, pickaxe);
		ItemEntity item = drop(helper, new ItemStack(Items.EMERALD), new Vec3(3.5, 7.5, 3.5));
		item.setNoGravity(true);
		helper.runAfterDelay(5, () -> {
			check(helper, item.getDeltaMovement().equals(Vec3.ZERO), "an empty chest pulls");
			chest.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
			chest.setItem(1, new ItemStack(Ee2Passive.TALISMAN_OF_REPAIR));
		});
		helper.runAfterDelay(7, () -> {
			check(helper, item.getDeltaMovement().y < 0, "the band does not pull");
			chest.removeItem(0, 1);
			item.setDeltaMovement(Vec3.ZERO);
		});
		helper.runAfterDelay(9, () -> check(helper, item.getDeltaMovement().equals(Vec3.ZERO), "the band pulls after it was taken out"));
		// The two ways of the game to take content out without telling the chest.
		helper.runAfterDelay(10, () -> chest.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND)));
		helper.runAfterDelay(12, () -> {
			check(helper, item.getDeltaMovement().y < 0, "the band does not pull again");
			chest.removeItemNoUpdate(0);
			item.setDeltaMovement(Vec3.ZERO);
		});
		helper.runAfterDelay(14, () -> check(helper, item.getDeltaMovement().equals(Vec3.ZERO), "the band pulls after removeItemNoUpdate"));
		helper.runAfterDelay(30, () -> {
			check(helper, chest.getItem(LAST).getDamageValue() == 9, "damage with the talisman: " + chest.getItem(LAST).getDamageValue());
			chest.removeItem(1, 1);
		});
		helper.runAfterDelay(75, () -> {
			check(helper, chest.getItem(LAST).getDamageValue() == 9, "damage without the talisman: " + chest.getItem(LAST).getDamageValue());
			chest.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		});
		helper.runAfterDelay(77, () -> {
			check(helper, item.getDeltaMovement().y < 0, "the band does not pull a third time");
			chest.clearContent();
			item.setDeltaMovement(Vec3.ZERO);
		});
		helper.runAfterDelay(79, () -> {
			check(helper, item.getDeltaMovement().equals(Vec3.ZERO), "a cleared chest pulls");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void anItemSevenBlocksAwayIsNotMoved(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		chest.setItem(0, new ItemStack(Ee2Passive.VOID_RING));
		ItemEntity far = drop(helper, new ItemStack(Items.EMERALD), new Vec3(3.5, 9.5, 3.5));
		ItemEntity near = drop(helper, new ItemStack(Items.EMERALD), new Vec3(3.5, 7.5, 3.5));
		far.setNoGravity(true);
		near.setNoGravity(true);
		Vec3 start = far.position();
		double nearStart = near.getY();
		helper.runAfterDelay(20, () -> {
			check(helper, far.position().equals(start), "the item 7 blocks away moved to " + far.position());
			check(helper, near.getY() < nearStart, "the item 5 blocks away did not move");
			chest.clearContent();
			helper.succeed();
		});
	}

	/** The original deleted the dropped stack here. */
	@GameTest(maxTicks = 40)
	public void whatDoesNotFitWholeStaysInTheWorld(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		fill(chest);
		chest.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		chest.setItem(1, new ItemStack(Items.EMERALD, 60));
		ItemEntity entity = drop(helper, new ItemStack(Items.EMERALD, 10), new Vec3(3.5, 3.0, 3.5));
		helper.runAfterDelay(20, () -> {
			check(helper, entity.isAlive() && entity.getItem().getCount() == 10, "in the world: " + entity.getItem() + ", alive " + entity.isAlive());
			check(helper, chest.getItem(1).getCount() == 60, "slot 1 holds " + chest.getItem(1));
			chest.removeItem(1, 6);
		});
		helper.runAfterDelay(30, () -> {
			check(helper, !entity.isAlive() && chest.getItem(1).getCount() == 64, "slot 1 holds " + chest.getItem(1));
			chest.clearContent();
			helper.succeed();
		});
	}

	@GameTest
	public void twoChestsShareNoItemTwice(GameTestHelper helper) {
		AlchemicalChestBlockEntity first = chest(helper, CHEST);
		AlchemicalChestBlockEntity second = chest(helper, CHEST.east());
		first.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		second.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		ItemEntity entity = drop(helper, new ItemStack(Items.EMERALD, 40), new Vec3(4.0, 3.0, 3.5));
		helper.runAfterDelay(10, () -> {
			int held = first.countItem(Items.EMERALD) + second.countItem(Items.EMERALD);
			check(helper, held == 40 && !entity.isAlive(), "the chests hold " + held + ", entity alive " + entity.isAlive());
			first.clearContent();
			second.clearContent();
			helper.succeed();
		});
	}

	@GameTest
	public void aNamedIngotTakesItsOwnSlot(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		ItemStack named = new ItemStack(Items.IRON_INGOT, 3);
		named.set(DataComponents.CUSTOM_NAME, Component.literal("Lucky"));
		chest.setItem(0, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		chest.setItem(1, new ItemStack(Items.IRON_INGOT, 3));
		drop(helper, named.copy(), new Vec3(3.5, 3.0, 3.5));
		helper.runAfterDelay(5, () -> {
			check(helper, ItemStack.matches(chest.getItem(1), new ItemStack(Items.IRON_INGOT, 3)), "slot 1 holds " + chest.getItem(1));
			check(helper, ItemStack.matches(chest.getItem(2), named), "slot 2 holds " + chest.getItem(2));
			drop(helper, named.copy(), new Vec3(3.5, 3.0, 3.5));
		});
		helper.runAfterDelay(10, () -> {
			check(helper, ItemStack.matches(chest.getItem(2), named.copyWithCount(6)), "the equal named stack was not joined: " + chest.getItem(2));
			chest.clearContent();
			helper.succeed();
		});
	}

	/** A stack over the size a slot holds: the original cut it down and lost the rest. */
	@GameTest
	public void anOversizedStackLosesNothing(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		fill(chest);
		chest.setItem(3, ItemStack.EMPTY);
		ItemStack pearls = new ItemStack(Items.ENDER_PEARL, 40);
		check(helper, !StorageAdapter.absorb(chest, pearls), "40 pearls went in one slot");
		check(helper, chest.getItem(3).getCount() == 16 && pearls.getCount() == 24, chest.getItem(3) + " in, " + pearls + " left");
		helper.succeed();
	}

	@GameTest
	public void pipesReachEverySlotFromEverySide(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		for (Direction side : Direction.values()) {
			Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(CHEST), side);
			check(helper, storage != null, "no storage on " + side);
			try (Transaction transaction = Transaction.openOuter()) {
				long capacity = 64L * AlchemicalStorageGeometry.SLOTS;
				long in = storage.insert(ItemVariant.of(Items.APPLE), capacity + 1, transaction);
				long out = storage.extract(ItemVariant.of(Items.APPLE), capacity + 1, transaction);
				check(helper, in == capacity && out == capacity, side + " takes " + in + " and gives " + out);
			}
		}
		Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(CHEST), Direction.NORTH);
		try (Transaction transaction = Transaction.openOuter()) {
			storage.insert(ItemVariant.of(gem(250)), 1, transaction);
			storage.insert(ItemVariant.of(Items.COBBLESTONE), 10, transaction);
			transaction.commit();
		}
		helper.runAfterDelay(3, () -> {
			check(helper, chest.countItem(Items.IRON_INGOT) == 1, "a gem that came by pipe does not work");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void aHopperAboveFillsItAndOneBelowEmptiesIt(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		helper.setBlock(CHEST.above(), Blocks.HOPPER);
		helper.getBlockEntity(CHEST.above(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.EMERALD, 2));
		helper.runAfterDelay(25, () -> {
			check(helper, chest.countItem(Items.EMERALD) == 2, "the chest holds " + chest.countItem(Items.EMERALD));
			helper.setBlock(CHEST.below(), Blocks.HOPPER);
		});
		helper.runAfterDelay(50, () -> {
			HopperBlockEntity below = helper.getBlockEntity(CHEST.below(), HopperBlockEntity.class);
			check(helper, chest.isEmpty() && below.countItem(Items.EMERALD) == 2, "the hopper below holds " + below.countItem(Items.EMERALD));
			helper.succeed();
		});
	}

	/** TileAlchChest.java:249-251, 273-276 and 822. */
	@GameTest(maxTicks = 40)
	public void itShinesWhileItHoldsAnInterdictionTorch(GameTestHelper helper) {
		AlchemicalChestBlockEntity chest = chest(helper, CHEST);
		check(helper, light(helper) == 0, "an empty chest shines");
		chest.setItem(0, new ItemStack(Items.TORCH));
		check(helper, light(helper) == 0, "it shines with a torch of the game");
		chest.setItem(LAST, new ItemStack(Ee2Torch.INTERDICTION_TORCH_ITEM));
		check(helper, light(helper) == 15, "light " + light(helper));
		helper.assertBlockProperty(CHEST, AlchemicalChestBlock.FACING, Direction.EAST);
		check(helper, helper.getBlockEntity(CHEST, AlchemicalChestBlockEntity.class) == chest, "the light changed the chest for another");
		check(helper, light(helper) == 15 && reload(helper, chest).getBlockState().getValue(AlchemicalChestBlock.LIT), "dark after loading");
		AlchemicalChestBlockEntity again = helper.getBlockEntity(CHEST, AlchemicalChestBlockEntity.class);
		again.setItem(3, new ItemStack(Ee2Torch.INTERDICTION_TORCH_ITEM));
		again.removeItem(LAST, 1);
		check(helper, light(helper) == 15, "dark with one of two torches left");
		// The game takes this way without telling the chest, which sees it at its next tick.
		again.removeItemNoUpdate(3);
		helper.runAfterDelay(3, () -> {
			check(helper, light(helper) == 0, "it shines without the torch");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void aShiningChestBreaksForGood(GameTestHelper helper) {
		chest(helper, CHEST).setItem(5, new ItemStack(Ee2Torch.INTERDICTION_TORCH_ITEM, 2));
		check(helper, light(helper) == 15, "light " + light(helper));
		helper.destroyBlock(CHEST);
		helper.runAfterDelay(3, () -> {
			helper.assertBlockPresent(Blocks.AIR, CHEST);
			int count = 0;
			for (ItemEntity entity : helper.getEntities(EntityTypes.ITEM, CHEST, 3.0)) {
				count += entity.getItem().is(Ee2Torch.INTERDICTION_TORCH_ITEM) ? entity.getItem().getCount() : 0;
				entity.discard();
			}
			check(helper, count == 2, "dropped " + count);
			helper.succeed();
		});
	}

	private static int light(GameTestHelper helper) {
		return helper.getBlockState(CHEST).getLightEmission();
	}

	private static ItemStack gem(long stored) {
		ItemStack gem = new ItemStack(Ee2Passive.GEM_OF_ETERNAL_DENSITY);
		if (stored > 0) {
			gem.set(Ee2Components.STORED_EMC, stored);
		}
		return gem;
	}

	private static void checkGem(GameTestHelper helper, ItemStack gem, long stored) {
		check(helper, gem.is(Ee2Passive.GEM_OF_ETERNAL_DENSITY) && gem.getOrDefault(Ee2Components.STORED_EMC, 0L) == stored,
				gem + " with " + gem.get(Ee2Components.STORED_EMC) + " EMC, expected " + stored);
	}

	/** Full stacks of bedrock, which has no EMC, in every slot. */
	private static void fill(AlchemicalChestBlockEntity chest) {
		for (int slot = 0; slot <= LAST; slot++) {
			chest.setItem(slot, new ItemStack(Items.BEDROCK, 64));
		}
	}

	/** A dropped stack without speed at a position of the structure. */
	private static ItemEntity drop(GameTestHelper helper, ItemStack stack, Vec3 at) {
		Vec3 pos = helper.absoluteVec(at);
		ItemEntity entity = new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, stack, 0, 0, 0);
		helper.getLevel().addFreshEntity(entity);
		return entity;
	}

	/** Puts in the chest's place what its saved data gives. */
	private static AlchemicalChestBlockEntity reload(GameTestHelper helper, AlchemicalChestBlockEntity chest) {
		CompoundTag saved = chest.saveWithFullMetadata(helper.getLevel().registryAccess());
		AlchemicalChestBlockEntity loaded = new AlchemicalChestBlockEntity(chest.getBlockPos(), chest.getBlockState());
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		helper.getLevel().setBlockEntity(loaded);
		return loaded;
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
