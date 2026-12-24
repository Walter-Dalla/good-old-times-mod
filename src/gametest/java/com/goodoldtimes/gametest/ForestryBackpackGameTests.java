package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import com.goodoldtimes.forestry.BackpackItem;
import com.goodoldtimes.forestry.BackpackMenu;
import com.goodoldtimes.forestry.BeePages;
import com.goodoldtimes.forestry.ForestryBackpacks;
import com.goodoldtimes.forestry.ForestryBees;
import com.goodoldtimes.forestry.ForestryBrewing;
import com.goodoldtimes.forestry.storage.BackpackRule.Mode;
import com.goodoldtimes.forestry.storage.ResupplyRule;
import com.goodoldtimes.ic2.Ic2Personal;
import com.goodoldtimes.ic2.PersonalSafeBlockEntity;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.LockCode;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the backpacks; each one counts the items before and after, so none is made or lost. */
public class ForestryBackpackGameTests {
	private static final BlockPos CHEST = new BlockPos(2, 1, 2);
	private static final BlockPos RIGHT_OF_CHEST = CHEST.east();
	private static final int CHEST_OPEN_TICKS = 45;
	/** The first slot of the player in the menu of a backpack of the first tier. */
	private static final int TIER_1 = BackpackItem.TIER_1_SLOTS;

	@GameTest
	public void sneakUseEmptiesIntoAChest(GameTestHelper helper) {
		ServerPlayer player = sneaking(helper);
		Container chest = chest(helper);
		chest.setItem(1, new ItemStack(Items.COAL, 60));
		ItemStack backpack = hold(player, backpack(Mode.NORMAL, new ItemStack(Items.COAL, 10), new ItemStack(Items.IRON_INGOT, 5)));
		equal(helper, true, rightClick(helper, player, CHEST).consumesAction(), "click on the chest");
		equal(helper, 0, used(backpack), "slots in use");
		check(helper, !backpack.has(DataComponents.CONTAINER), "an emptied backpack is not like a new one");
		// the first empty slot comes before the equal stack further on
		equal(helper, 10, chest.getItem(0).getCount(), "coal in the first slot");
		equal(helper, 70, chest.countItem(Items.COAL), "coal in the chest");
		equal(helper, 5, chest.countItem(Items.IRON_INGOT), "iron in the chest");
		equal(helper, Mode.NORMAL, BackpackItem.mode(backpack), "mode after the trade");
		finish(helper, player);
	}

	@GameTest
	public void lockedBackpackStillEmptiesIntoAChest(GameTestHelper helper) {
		ServerPlayer player = sneaking(helper);
		Container chest = chest(helper);
		ItemStack backpack = hold(player, backpack(Mode.LOCKED, new ItemStack(Items.COAL, 10)));
		rightClick(helper, player, CHEST);
		equal(helper, 0, count(backpack, Items.COAL), "coal in the backpack");
		equal(helper, 10, chest.countItem(Items.COAL), "coal in the chest");
		finish(helper, player);
	}

	@GameTest
	public void receiveModePullsFromAChest(GameTestHelper helper) {
		ServerPlayer player = sneaking(helper);
		Container chest = chest(helper);
		chest.setItem(3, new ItemStack(Items.COAL, 40));
		chest.setItem(4, new ItemStack(Items.DIRT, 7));
		chest.setItem(26, new ItemStack(Items.RAW_IRON, 3));
		ItemStack backpack = hold(player, backpack(Mode.RECEIVE, new ItemStack(Items.COAL, 50)));
		rightClick(helper, player, CHEST);
		equal(helper, 90, count(backpack, Items.COAL), "coal in the backpack");
		equal(helper, 3, count(backpack, Items.RAW_IRON), "raw iron in the backpack");
		equal(helper, 0, count(backpack, Items.DIRT), "dirt in the miner's backpack");
		equal(helper, 0, chest.countItem(Items.COAL) + chest.countItem(Items.RAW_IRON), "ores left in the chest");
		equal(helper, 7, chest.countItem(Items.DIRT), "dirt in the chest");
		finish(helper, player);
	}

	/** What does not fit stays in the backpack. */
	@GameTest
	public void fullChestLeavesTheRestInTheBackpack(GameTestHelper helper) {
		ServerPlayer player = sneaking(helper);
		Container chest = chest(helper);
		for (int slot = 0; slot < chest.getContainerSize(); slot++) {
			chest.setItem(slot, new ItemStack(Items.DIRT, 64));
		}
		chest.setItem(5, new ItemStack(Items.COAL, 60));
		ItemStack backpack = hold(player, backpack(Mode.NORMAL, new ItemStack(Items.COAL, 10), new ItemStack(Items.DIAMOND, 1)));
		rightClick(helper, player, CHEST);
		equal(helper, 64, chest.countItem(Items.COAL), "coal in the chest");
		equal(helper, 6, count(backpack, Items.COAL), "coal in the backpack");
		equal(helper, 1, count(backpack, Items.DIAMOND), "diamonds in the backpack");
		finish(helper, player);
	}

	/** The half that is clicked fills first, whichever it is. */
	@GameTest
	public void doubleChestStartsAtTheClickedHalf(GameTestHelper helper) {
		ServerPlayer player = sneaking(helper);
		for (BlockPos clicked : List.of(CHEST, RIGHT_OF_CHEST)) {
			BlockPos other = clicked.equals(CHEST) ? RIGHT_OF_CHEST : CHEST;
			doubleChest(helper);
			ChestBlockEntity near = helper.getBlockEntity(clicked, ChestBlockEntity.class);
			ChestBlockEntity far = helper.getBlockEntity(other, ChestBlockEntity.class);
			for (int slot = 1; slot < near.getContainerSize(); slot++) {
				near.setItem(slot, new ItemStack(Items.DIRT, 64));
			}
			ItemStack backpack = hold(player, backpack(Mode.NORMAL, new ItemStack(Items.COAL, 10), new ItemStack(Items.IRON_INGOT, 5)));
			rightClick(helper, player, clicked);
			equal(helper, 0, used(backpack), "slots in use after a click on " + clicked);
			equal(helper, 10, near.getItem(0).getCount(), "coal in the clicked half " + clicked);
			equal(helper, 5, far.getItem(0).getCount(), "iron in the other half " + other);
			near.clearContent();
			far.clearContent();
		}
		finish(helper, player);
	}

	/** The click trades nothing and, as on any other block, goes to the next mode. */
	@GameTest
	public void forestryMachineIsNotAChest(GameTestHelper helper) {
		ServerPlayer player = sneaking(helper);
		helper.setBlock(CHEST, ForestryBrewing.FERMENTER);
		ItemStack backpack = hold(player, backpack(Mode.NORMAL, new ItemStack(Items.COAL, 10)));
		equal(helper, false, rightClick(helper, player, CHEST).consumesAction(), "click on the fermenter");
		equal(helper, 10, count(backpack, Items.COAL), "coal in the backpack");
		finish(helper, player);
	}

	/** A barrel has 27 slots and serves; a dispenser has 9 and does not. */
	@GameTest
	public void anotherInventoryServesFromTwentySevenSlots(GameTestHelper helper) {
		ServerPlayer player = sneaking(helper);
		ItemStack backpack = hold(player, backpack(Mode.NORMAL, new ItemStack(Items.COAL, 10)));
		helper.setBlock(CHEST, Blocks.DISPENSER);
		equal(helper, false, rightClick(helper, player, CHEST).consumesAction(), "click on the dispenser");
		equal(helper, 10, count(backpack, Items.COAL), "coal in the backpack");
		helper.setBlock(CHEST, Blocks.BARREL);
		equal(helper, true, rightClick(helper, player, CHEST).consumesAction(), "click on the barrel");
		equal(helper, 0, count(backpack, Items.COAL), "coal in the backpack");
		equal(helper, 10, ((Container) helper.getLevel().getBlockEntity(helper.absolutePos(CHEST))).countItem(Items.COAL), "coal in the barrel");
		finish(helper, player);
	}

	@GameTest
	public void modeCyclesInOrder(GameTestHelper helper) {
		ServerPlayer player = sneaking(helper);
		ItemStack backpack = hold(player, backpack(Mode.NORMAL, new ItemStack(Items.COAL, 10)));
		for (Mode mode : List.of(Mode.LOCKED, Mode.RECEIVE, Mode.RESUPPLY, Mode.NORMAL, Mode.LOCKED)) {
			use(helper, player);
			equal(helper, mode, BackpackItem.mode(backpack), "mode");
		}
		equal(helper, 10, count(backpack, Items.COAL), "coal in the backpack");
		finish(helper, player);
	}

	@GameTest
	public void menuRefusesForeignItems(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ItemStack backpack = hold(player, backpack(Mode.NORMAL));
		player.getInventory().setItem(9, new ItemStack(Items.DIRT, 5));
		player.getInventory().setItem(10, new ItemStack(ForestryBackpacks.DIGGER_BACKPACK));
		player.getInventory().setItem(11, new ItemStack(Items.COAL, 5));
		BackpackMenu menu = open(helper, player);
		for (int slot = TIER_1; slot < TIER_1 + 2; slot++) {
			menu.clicked(slot, 0, ContainerInput.QUICK_MOVE, player);
			menu.clicked(slot, 0, ContainerInput.PICKUP, player);
			menu.clicked(0, 0, ContainerInput.PICKUP, player);
			menu.clicked(slot, 0, ContainerInput.PICKUP, player);
		}
		equal(helper, 0, used(backpack), "slots in use after foreign items");
		equal(helper, 5, player.getInventory().getItem(9).getCount(), "dirt of the player");
		check(helper, player.getInventory().getItem(10).is(ForestryBackpacks.DIGGER_BACKPACK), "a backpack went into a backpack");
		menu.clicked(TIER_1 + 2, 0, ContainerInput.QUICK_MOVE, player);
		equal(helper, 5, count(backpack, Items.COAL), "coal in the backpack");
		finish(helper, player);
	}

	/** Not with a click, nor with its number key over another slot, nor with the one of the slot under the mouse. */
	@GameTest
	public void openBackpackDoesNotMove(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ItemStack backpack = hold(player, backpack(Mode.NORMAL, new ItemStack(Items.COAL, 5)));
		int hotbar = player.getInventory().getSelectedSlot();
		int own = TIER_1 + 27 + hotbar;
		BackpackMenu menu = open(helper, player);
		menu.clicked(own, 0, ContainerInput.PICKUP, player);
		menu.clicked(own, 0, ContainerInput.QUICK_MOVE, player);
		menu.clicked(own, 0, ContainerInput.THROW, player);
		menu.clicked(own, (hotbar + 1) % 9, ContainerInput.SWAP, player);
		menu.clicked(TIER_1, hotbar, ContainerInput.SWAP, player);
		menu.clicked(0, hotbar, ContainerInput.SWAP, player);
		check(helper, player.getInventory().getItem(hotbar) == backpack, "the open backpack moved");
		check(helper, menu.getCarried().isEmpty(), "something is on the cursor");
		equal(helper, 5, count(backpack, Items.COAL), "coal in the backpack");
		finish(helper, player);
	}

	@GameTest
	public void menuClosesWhenTheBackpackIsDropped(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ItemStack backpack = hold(player, backpack(Mode.NORMAL, new ItemStack(Items.COAL, 10)));
		BackpackMenu menu = open(helper, player);
		check(helper, menu.stillValid(player), "the menu closes with the backpack in hand");
		// half of the coal is on the cursor when the backpack leaves
		menu.clicked(0, 1, ContainerInput.PICKUP, player);
		player.drop(true);
		check(helper, !menu.stillValid(player), "the menu stays without the backpack");
		player.closeContainer();
		equal(helper, 5, player.getInventory().countItem(Items.COAL), "coal of the player");
		List<ItemEntity> dropped = helper.getEntities(EntityTypes.ITEM);
		equal(helper, 1, dropped.size(), "items on the ground");
		equal(helper, 5, count(dropped.getFirst().getItem(), Items.COAL), "coal in the dropped backpack");
		finish(helper, player);
	}

	/** Someone else's write to the contents closes the screen, and the screen does not undo it. */
	@GameTest
	public void menuClosesWhenTheContentsChangeOutside(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ItemStack backpack = hold(player, backpack(Mode.NORMAL, new ItemStack(Items.COAL, 10)));
		BackpackMenu menu = open(helper, player);
		backpack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 2))));
		check(helper, !menu.stillValid(player), "the menu stays over contents it did not write");
		player.closeContainer();
		equal(helper, 2, count(backpack, Items.DIAMOND), "diamonds in the backpack");
		equal(helper, 0, count(backpack, Items.COAL), "coal in the backpack");
		finish(helper, player);
	}

	@GameTest
	public void backpackMenuKeepsItsItems(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ItemStack backpack = hold(player, backpack(ForestryBackpacks.WOVEN_MINER_BACKPACK, Mode.LOCKED));
		player.getInventory().setItem(9, new ItemStack(Items.COAL, 40));
		player.getInventory().setItem(10, new ItemStack(Items.IRON_INGOT, 7));
		BackpackMenu menu = open(helper, player);
		int first = BackpackItem.TIER_2_SLOTS;
		menu.clicked(first, 0, ContainerInput.QUICK_MOVE, player);
		menu.clicked(first + 1, 0, ContainerInput.PICKUP, player);
		menu.clicked(first - 1, 0, ContainerInput.PICKUP, player);
		player.closeContainer();
		equal(helper, 40, count(backpack, Items.COAL), "coal in the closed backpack");
		equal(helper, 7, count(backpack, Items.IRON_INGOT), "iron in the closed backpack");
		equal(helper, 0, player.getInventory().countItem(Items.COAL) + player.getInventory().countItem(Items.IRON_INGOT), "left with the player");
		equal(helper, Mode.LOCKED, BackpackItem.mode(backpack), "mode");
		menu = open(helper, player);
		equal(helper, 40, menu.getSlot(0).getItem().getCount(), "coal in the first slot");
		equal(helper, 7, menu.getSlot(first - 1).getItem().getCount(), "iron in the last slot");
		menu.clicked(0, 0, ContainerInput.QUICK_MOVE, player);
		player.closeContainer();
		equal(helper, 40, player.getInventory().countItem(Items.COAL), "coal back with the player");
		equal(helper, 0, count(backpack, Items.COAL), "coal in the backpack");
		finish(helper, player);
	}

	/** What an older version or a command left in the backpack and it does not store. */
	@GameTest
	public void closingDropsWhatIsNotAccepted(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ItemStack backpack = hold(player, backpack(Mode.NORMAL, new ItemStack(Items.DIRT, 9), new ItemStack(Items.COAL, 4)));
		open(helper, player);
		player.closeContainer();
		equal(helper, 1, used(backpack), "slots in use");
		equal(helper, 4, count(backpack, Items.COAL), "coal in the backpack");
		List<ItemEntity> dropped = helper.getEntities(EntityTypes.ITEM);
		equal(helper, 1, dropped.size(), "items on the ground");
		equal(helper, 9, dropped.getFirst().getItem().getCount(), "dirt on the ground");
		finish(helper, player);
	}

	/** Five pages of 25; a page keeps its bees while another is open, and the ends do not wrap. */
	@GameTest
	public void apiaristBagTurnsItsPages(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ItemStack bag = hold(player, backpack(ForestryBackpacks.APIARIST_BAG, Mode.NORMAL));
		for (int slot = 9; slot < 12; slot++) {
			player.getInventory().setItem(slot, new ItemStack(ForestryBees.DRONE));
		}
		BackpackMenu menu = open(helper, player);
		equal(helper, BeePages.PAGE_SLOTS + 36, menu.slots.size(), "slots of the menu");
		menu.clickMenuButton(player, BeePages.BUTTON_PREVIOUS);
		equal(helper, 0, menu.pages().page(), "page before the first");
		menu.clicked(BeePages.PAGE_SLOTS, 0, ContainerInput.QUICK_MOVE, player);
		check(helper, menu.getSlot(0).hasItem(), "no bee on the first page");
		menu.clickMenuButton(player, BeePages.BUTTON_NEXT);
		check(helper, !menu.getSlot(0).hasItem(), "the second page shows the first");
		for (int click = 0; click < BeePages.PAGES; click++) {
			menu.clickMenuButton(player, BeePages.BUTTON_NEXT);
		}
		equal(helper, BeePages.PAGES - 1, menu.pages().page(), "last page");
		menu.clicked(BeePages.PAGE_SLOTS + 1, 0, ContainerInput.PICKUP, player);
		menu.clicked(BeePages.PAGE_SLOTS - 1, 0, ContainerInput.PICKUP, player);
		player.closeContainer();
		equal(helper, 2, count(bag, ForestryBees.DRONE), "bees in the bag");
		equal(helper, 1, player.getInventory().countItem(ForestryBees.DRONE), "bees with the player");
		NonNullList<ItemStack> slots = slots(bag);
		check(helper, !slots.getFirst().isEmpty() && !slots.getLast().isEmpty(), "the bees are not in the first and the last slot");
		finish(helper, player);
	}

	@GameTest
	public void pickupTopsOffTheInventoryFirst(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ItemStack backpack = hold(player, backpack(Mode.NORMAL));
		player.getInventory().setItem(20, new ItemStack(Items.COAL, 60));
		check(helper, pickUp(helper, player, new ItemStack(Items.COAL, 10)).isRemoved(), "the item is still on the ground");
		equal(helper, 64, player.getInventory().getItem(20).getCount(), "coal in the player's stack");
		equal(helper, 6, count(backpack, Items.COAL), "coal in the backpack");
		equal(helper, 64, player.getInventory().countItem(Items.COAL), "coal of the player");
		// what no backpack takes goes the game's way
		pickUp(helper, player, new ItemStack(Items.DIRT, 3));
		equal(helper, 3, player.getInventory().countItem(Items.DIRT), "dirt of the player");
		finish(helper, player);
	}

	/** The backpack takes what fits, the player the rest that fits, and the ground keeps the rest of that. */
	@GameTest
	public void pickupLeavesWhatDoesNotFit(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ItemStack[] full = new ItemStack[TIER_1];
		Arrays.setAll(full, slot -> new ItemStack(Items.DIAMOND, 64));
		full[3] = new ItemStack(Items.COAL, 62);
		for (int slot = 0; slot < 36; slot++) {
			player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
		}
		ItemStack backpack = hold(player, backpack(Mode.NORMAL, full));
		ItemEntity item = pickUp(helper, player, new ItemStack(Items.COAL, 10));
		equal(helper, 64, count(backpack, Items.COAL), "coal in the full backpack");
		equal(helper, 8, item.getItem().getCount(), "coal on the ground");
		check(helper, !item.isRemoved(), "the rest is gone");
		finish(helper, player);
	}

	/** The game's checks come first: an item just dropped, or another player's, is not for the backpack. */
	@GameTest
	public void pickupRespectsTheDelayAndTheOwner(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ItemStack backpack = hold(player, backpack(Mode.NORMAL));
		ItemEntity item = itemOnTheGround(helper, new ItemStack(Items.COAL, 10));
		item.setPickUpDelay(10);
		item.playerTouch(player);
		item.setNoPickUpDelay();
		item.setTarget(UUID.randomUUID());
		item.playerTouch(player);
		equal(helper, 0, count(backpack, Items.COAL), "coal in the backpack");
		equal(helper, 10, item.getItem().getCount(), "coal on the ground");
		item.discard();
		finish(helper, player);
	}

	@GameTest
	public void lockedBackpackDoesNotCollect(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ItemStack backpack = hold(player, backpack(Mode.LOCKED));
		pickUp(helper, player, new ItemStack(Items.COAL, 10));
		equal(helper, 0, count(backpack, Items.COAL), "coal in the locked backpack");
		equal(helper, 10, player.getInventory().countItem(Items.COAL), "coal of the player");
		finish(helper, player);
	}

	/** By slot, both tiers together; the second gets what the first has no room for. */
	@GameTest
	public void twoBackpacksOfAKindFillInOrder(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ItemStack[] almostFull = new ItemStack[BackpackItem.TIER_2_SLOTS];
		Arrays.setAll(almostFull, slot -> new ItemStack(Items.DIAMOND, 64));
		almostFull[44] = new ItemStack(Items.COAL, 60);
		ItemStack first = backpack(ForestryBackpacks.WOVEN_MINER_BACKPACK, Mode.RECEIVE, almostFull);
		ItemStack second = backpack(Mode.NORMAL, new ItemStack(Items.COAL, 1));
		player.getInventory().setItem(12, first);
		player.getInventory().setItem(30, second);
		pickUp(helper, player, new ItemStack(Items.COAL, 10));
		equal(helper, 64, count(first, Items.COAL), "coal in the first backpack");
		equal(helper, 7, count(second, Items.COAL), "coal in the second backpack");
		equal(helper, 0, player.getInventory().countItem(Items.COAL), "coal of the player");
		finish(helper, player);
	}

	/** Each screen stops its own group: that of a backpack the six kinds, that of the bag the bag. */
	@GameTest
	public void noCollectionWhileABackpackScreenIsOpen(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ItemStack miner = hold(player, backpack(Mode.NORMAL));
		ItemStack digger = backpack(ForestryBackpacks.DIGGER_BACKPACK, Mode.NORMAL);
		ItemStack bag = backpack(ForestryBackpacks.APIARIST_BAG, Mode.NORMAL);
		player.getInventory().setItem(9, digger);
		player.getInventory().setItem(10, bag);
		open(helper, player);
		pickUp(helper, player, new ItemStack(Items.COAL, 10));
		pickUp(helper, player, new ItemStack(Items.DIRT, 10));
		pickUp(helper, player, new ItemStack(ForestryBees.DRONE));
		equal(helper, 0, used(miner) + used(digger), "slots in use with a backpack open");
		equal(helper, 1, used(bag), "bees in the bag with a backpack open");
		player.closeContainer();
		player.getInventory().setItem(10, miner);
		hold(player, bag);
		open(helper, player);
		pickUp(helper, player, new ItemStack(Items.DIAMOND, 5));
		pickUp(helper, player, new ItemStack(ForestryBees.DRONE));
		equal(helper, 5, count(miner, Items.DIAMOND), "diamonds in the backpack with the bag open");
		equal(helper, 1, used(bag), "bees in the open bag");
		equal(helper, 10, player.getInventory().countItem(Items.COAL), "coal of the player");
		equal(helper, 10, player.getInventory().countItem(Items.DIRT), "dirt of the player");
		equal(helper, 1, player.getInventory().countItem(ForestryBees.DRONE), "bees of the player");
		finish(helper, player);
	}

	@GameTest
	public void resupplyRefillsOneUnitPerStack(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ItemStack backpack = hold(player, ready(new ItemStack(Items.COAL, 10), new ItemStack(Items.DIAMOND, 1), new ItemStack(Items.COAL, 4),
				new ItemStack(Items.REDSTONE, 9)));
		player.getInventory().setItem(9, new ItemStack(Items.COAL, 61));
		player.getInventory().setItem(10, new ItemStack(Items.DIAMOND, 3));
		player.getInventory().setItem(Inventory.SLOT_OFFHAND, new ItemStack(Items.REDSTONE, 1));
		player.getInventory().setChanged();
		ForestryBackpacks.tickResupply(player);
		equal(helper, 63, player.getInventory().getItem(9).getCount(), "coal of the player after a tick");
		equal(helper, 4, player.getInventory().getItem(10).getCount(), "diamonds of the player after a tick");
		equal(helper, 12, count(backpack, Items.COAL), "coal in the backpack after a tick");
		equal(helper, 0, count(backpack, Items.DIAMOND), "diamonds in the backpack after a tick");
		ForestryBackpacks.tickResupply(player);
		ForestryBackpacks.tickResupply(player);
		equal(helper, 64, player.getInventory().countItem(Items.COAL), "coal of the player");
		equal(helper, 11, count(backpack, Items.COAL), "coal in the backpack");
		// neither a stack the player does not have, nor the one in the off hand
		equal(helper, 9, count(backpack, Items.REDSTONE), "redstone in the backpack");
		equal(helper, 1, player.getOffhandItem().getCount(), "redstone in the off hand");
		finish(helper, player);
	}

	/** Each counts by itself, the count is saved with the stack, and leaving the mode forgets it. */
	@GameTest
	public void resupplyWaitsInEachBackpackAndSurvivesSaveAndLoad(GameTestHelper helper) {
		ServerPlayer player = sneaking(helper);
		player.getInventory().setItem(9, new ItemStack(Items.COAL, 1));
		player.getInventory().setChanged();
		ItemStack first = hold(player, backpack(Mode.RECEIVE, new ItemStack(Items.COAL, 10)));
		use(helper, player);
		equal(helper, ResupplyRule.START, first.get(ForestryBackpacks.RESUPPLY), "counter on entering the mode");
		tickResupply(player, 10);
		equal(helper, 13, first.get(ForestryBackpacks.RESUPPLY), "counter after 10 ticks");
		ItemStack second = backpack(Mode.RESUPPLY, new ItemStack(Items.COAL, 10));
		player.getInventory().setItem(20, second);
		var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		ItemStack loaded = hold(player, ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, first).getOrThrow()).getOrThrow());
		tickResupply(player, ResupplyRule.READY - 13);
		equal(helper, ResupplyRule.READY, loaded.get(ForestryBackpacks.RESUPPLY), "counter of the loaded backpack");
		equal(helper, 30, second.get(ForestryBackpacks.RESUPPLY), "counter of the second backpack");
		equal(helper, 1, player.getInventory().countItem(Items.COAL), "coal of the player before the first refill");
		tickResupply(player, 1);
		equal(helper, 2, player.getInventory().countItem(Items.COAL), "coal of the player after the first refill");
		equal(helper, 9, count(loaded, Items.COAL), "coal in the loaded backpack");
		equal(helper, 10, count(second, Items.COAL), "coal in the second backpack");
		use(helper, player);
		equal(helper, Mode.NORMAL, BackpackItem.mode(loaded), "mode");
		check(helper, !loaded.has(ForestryBackpacks.RESUPPLY), "the counter stays out of the mode");
		finish(helper, player);
	}

	@GameTest
	public void resupplyStartsOnlyAfterTheInventoryChanged(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ItemStack backpack = hold(player, ready(new ItemStack(Items.COAL, 10)));
		player.getInventory().setItem(9, new ItemStack(Items.COAL, 1));
		pickUp(helper, player, new ItemStack(Items.DIRT, 1));
		tickResupply(player, 3);
		equal(helper, 10, count(backpack, Items.COAL), "coal in the backpack before the player moves an item");
		player.containerMenu.clicked(10, 0, ContainerInput.PICKUP, player);
		player.containerMenu.clicked(9, 0, ContainerInput.PICKUP, player);
		player.containerMenu.clicked(9, 0, ContainerInput.PICKUP, player);
		tickResupply(player, 3);
		equal(helper, 7, count(backpack, Items.COAL), "coal in the backpack after the player moved an item");
		equal(helper, 4, player.getInventory().countItem(Items.COAL), "coal of the player");
		finish(helper, player);
	}

	/** The screen of one of the six kinds stops the refill and the count; the bag's does not. */
	@GameTest
	public void resupplyStopsWhileABackpackIsOpen(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		hold(player, backpack(Mode.NORMAL));
		ItemStack refilling = ready(new ItemStack(Items.COAL, 10));
		player.getInventory().setItem(9, refilling);
		player.getInventory().setItem(10, new ItemStack(Items.COAL, 1));
		player.getInventory().setChanged();
		open(helper, player);
		tickResupply(player, 3);
		equal(helper, 10, count(refilling, Items.COAL), "coal in the backpack with another open");
		player.closeContainer();
		hold(player, backpack(ForestryBackpacks.APIARIST_BAG, Mode.NORMAL));
		open(helper, player);
		tickResupply(player, 3);
		equal(helper, 7, count(refilling, Items.COAL), "coal in the backpack with the bag open");
		finish(helper, player);
	}

	/** The count, by the server's own ticks, disturbs nothing in an open chest. */
	@GameTest(maxTicks = CHEST_OPEN_TICKS + 20)
	public void countingLeavesAnOpenChestAlone(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		Container chest = chest(helper);
		chest.setItem(0, new ItemStack(Items.DIRT, 5));
		chest.setItem(1, new ItemStack(Items.STICK, 6));
		ItemStack backpack = hold(player, backpack(Mode.RESUPPLY, new ItemStack(Items.COAL, 10)));
		player.openMenu((ChestBlockEntity) chest);
		AbstractContainerMenu menu = player.containerMenu;
		check(helper, menu != player.inventoryMenu, "the chest did not open");
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		player.getInventory().setChanged();
		helper.runAfterDelay(CHEST_OPEN_TICKS, () -> {
			equal(helper, ResupplyRule.READY, backpack.get(ForestryBackpacks.RESUPPLY), "counter");
			check(helper, player.containerMenu == menu, "the chest closed");
			equal(helper, 5, menu.getCarried().getCount(), "dirt on the cursor");
			equal(helper, 6, chest.getItem(1).getCount(), "sticks in the chest");
			check(helper, chest.getItem(0).isEmpty(), "the dirt is back in the chest");
			equal(helper, 10, count(backpack, Items.COAL), "coal in the backpack");
			finish(helper, player);
		});
	}

	/** A personal safe trades only with whom it opens for; like opening it, a trade with a new one makes its owner. */
	@GameTest
	public void personalSafeTradesOnlyWithItsOwner(GameTestHelper helper) {
		ServerPlayer owner = sneaking(helper);
		ServerPlayer other = sneaking(helper);
		helper.setBlock(CHEST, Ic2Personal.PERSONAL_SAFE);
		PersonalSafeBlockEntity safe = helper.getBlockEntity(CHEST, PersonalSafeBlockEntity.class);
		ItemStack full = hold(owner, backpack(Mode.NORMAL, new ItemStack(Items.COAL, 10)));
		rightClick(helper, owner, CHEST);
		equal(helper, owner.getUUID(), safe.owner(), "owner of the safe");
		equal(helper, 0, used(full), "slots in use in the owner's backpack");
		equal(helper, 10, safe.countItem(Items.COAL), "coal in the safe");

		ItemStack receiving = hold(other, backpack(Mode.RECEIVE));
		rightClick(helper, other, CHEST);
		equal(helper, 0, used(receiving), "slots in use in the other player's receiving backpack");
		equal(helper, Mode.RECEIVE, BackpackItem.mode(receiving), "mode of the refused backpack");
		ItemStack giving = hold(other, backpack(Mode.NORMAL, new ItemStack(Items.DIAMOND, 3)));
		rightClick(helper, other, CHEST);
		equal(helper, 3, count(giving, Items.DIAMOND), "diamonds in the other player's backpack");
		equal(helper, 0, safe.countItem(Items.DIAMOND), "diamonds in the safe");
		equal(helper, 10, safe.countItem(Items.COAL), "coal in the safe after the other player");
		equal(helper, owner.getUUID(), safe.owner(), "owner of the safe after the other player");

		ItemStack own = hold(owner, backpack(Mode.RECEIVE));
		rightClick(helper, owner, CHEST);
		equal(helper, 10, count(own, Items.COAL), "coal back in the owner's backpack");
		check(helper, safe.isEmpty(), "something stays in the safe");
		helper.getLevel().getServer().getPlayerList().remove(other);
		finish(helper, owner);
	}

	/** The bag collects a bee unless its own screen is open; the screen of another backpack does not stop it. */
	@GameTest
	public void apiaristBagCollectsBees(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ItemStack bag = hold(player, backpack(ForestryBackpacks.APIARIST_BAG, Mode.NORMAL));
		check(helper, pickUp(helper, player, new ItemStack(ForestryBees.DRONE)).isRemoved(), "the bee is still on the ground");
		equal(helper, 1, count(bag, ForestryBees.DRONE), "bees in the closed bag");
		equal(helper, 0, player.getInventory().countItem(ForestryBees.DRONE), "bees of the player with the bag closed");
		open(helper, player);
		pickUp(helper, player, new ItemStack(ForestryBees.DRONE));
		equal(helper, 1, count(bag, ForestryBees.DRONE), "bees in the open bag");
		equal(helper, 1, player.getInventory().countItem(ForestryBees.DRONE), "bees of the player with the bag open");
		player.closeContainer();
		player.getInventory().setItem(20, bag);
		hold(player, backpack(Mode.NORMAL));
		open(helper, player);
		pickUp(helper, player, new ItemStack(ForestryBees.DRONE));
		equal(helper, 2, count(bag, ForestryBees.DRONE), "bees in the bag with the miner's backpack open");
		equal(helper, 1, player.getInventory().countItem(ForestryBees.DRONE), "bees of the player at the end");
		finish(helper, player);
	}

	/** Locked by the game's lock, alone or in one half of a double chest, whichever half is clicked. */
	@GameTest
	public void lockedChestTradesNothing(GameTestHelper helper) {
		ServerPlayer player = sneaking(helper);
		lock(chest(helper));
		checkRefused(helper, player, CHEST);
		doubleChest(helper);
		lock(helper.getBlockEntity(RIGHT_OF_CHEST, ChestBlockEntity.class));
		checkRefused(helper, player, CHEST);
		checkRefused(helper, player, RIGHT_OF_CHEST);
		finish(helper, player);
	}

	/** A click on {@code pos} moves nothing in either direction, nor changes the mode. */
	private static void checkRefused(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		Container chest = helper.getBlockEntity(pos, ChestBlockEntity.class);
		chest.setItem(0, new ItemStack(Items.COAL, 10));
		for (Mode mode : List.of(Mode.NORMAL, Mode.RECEIVE)) {
			ItemStack backpack = hold(player, backpack(mode, new ItemStack(Items.DIAMOND, 3)));
			rightClick(helper, player, pos);
			equal(helper, 3, count(backpack, Items.DIAMOND), "diamonds in the backpack, mode " + mode);
			equal(helper, 1, used(backpack), "slots in use, mode " + mode);
			equal(helper, 10, chest.countItem(Items.COAL), "coal in the chest, mode " + mode);
			equal(helper, mode, BackpackItem.mode(backpack), "mode after the click");
		}
	}

	private static void lock(Container chest) {
		ItemStack locked = new ItemStack(Items.CHEST);
		locked.set(DataComponents.LOCK, new LockCode(ItemPredicate.Builder.item().of(BuiltInRegistries.ITEM, Items.TRIPWIRE_HOOK).build()));
		((ChestBlockEntity) chest).applyComponentsFromItemStack(locked);
	}

	/** The player was saved before the screen closes: a drop here would double what the save holds. */
	@GameTest
	public void leavingTheServerDropsNothing(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ItemStack backpack = hold(player, backpack(Mode.NORMAL, new ItemStack(Items.DIRT, 9), new ItemStack(Items.COAL, 4)));
		open(helper, player);
		// what the server does when a connection ends
		player.disconnect();
		helper.getLevel().getServer().getPlayerList().remove(player);
		check(helper, player.containerMenu == player.inventoryMenu, "the screen did not close");
		equal(helper, 9, count(backpack, Items.DIRT), "dirt in the backpack");
		equal(helper, 0, helper.getEntities(EntityTypes.ITEM).size(), "items on the ground");
		helper.succeed();
	}

	/** A miner's backpack that has already waited to refill. */
	private static ItemStack ready(ItemStack... contents) {
		ItemStack backpack = backpack(Mode.RESUPPLY, contents);
		backpack.set(ForestryBackpacks.RESUPPLY, ResupplyRule.READY);
		return backpack;
	}

	private static void tickResupply(ServerPlayer player, int ticks) {
		for (int tick = 0; tick < ticks; tick++) {
			ForestryBackpacks.tickResupply(player);
		}
	}

	/** The player touches this stack on the ground, with no delay. */
	private static ItemEntity pickUp(GameTestHelper helper, ServerPlayer player, ItemStack stack) {
		ItemEntity item = itemOnTheGround(helper, stack);
		item.playerTouch(player);
		return item;
	}

	private static ItemEntity itemOnTheGround(GameTestHelper helper, ItemStack stack) {
		Vec3 pos = helper.absoluteVec(new Vec3(5.5, 1, 5.5));
		ItemEntity item = new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, stack);
		helper.getLevel().addFreshEntity(item);
		return item;
	}

	private static BackpackMenu open(GameTestHelper helper, ServerPlayer player) {
		use(helper, player);
		check(helper, player.containerMenu instanceof BackpackMenu, "the backpack did not open");
		return (BackpackMenu) player.containerMenu;
	}

	/** A miner's backpack in {@code mode} with these stacks from its first slot on. */
	private static ItemStack backpack(Mode mode, ItemStack... contents) {
		return backpack(ForestryBackpacks.MINER_BACKPACK, mode, contents);
	}

	private static ItemStack backpack(BackpackItem type, Mode mode, ItemStack... contents) {
		ItemStack backpack = new ItemStack(type);
		if (mode != Mode.NORMAL) {
			backpack.set(ForestryBackpacks.MODE, mode);
		}
		if (contents.length > 0) {
			backpack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(contents)));
		}
		return backpack;
	}

	/** The stacks in a backpack that are not empty. */
	private static List<ItemStack> contents(ItemStack backpack) {
		List<ItemStack> stacks = new ArrayList<>(slots(backpack));
		stacks.removeIf(ItemStack::isEmpty);
		return stacks;
	}

	private static NonNullList<ItemStack> slots(ItemStack backpack) {
		NonNullList<ItemStack> items = NonNullList.withSize(((BackpackItem) backpack.getItem()).slots(), ItemStack.EMPTY);
		backpack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
		return items;
	}

	private static int used(ItemStack backpack) {
		return contents(backpack).size();
	}

	private static int count(ItemStack backpack, Item item) {
		return contents(backpack).stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	private static Container chest(GameTestHelper helper) {
		helper.setBlock(CHEST, Blocks.CHEST);
		return helper.getBlockEntity(CHEST, ChestBlockEntity.class);
	}

	/** A new double chest over {@link #CHEST} and {@link #RIGHT_OF_CHEST}. */
	private static void doubleChest(GameTestHelper helper) {
		helper.setBlock(CHEST, Blocks.AIR);
		helper.setBlock(RIGHT_OF_CHEST, Blocks.AIR);
		var chest = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH);
		helper.setBlock(CHEST, chest.setValue(ChestBlock.TYPE, ChestType.LEFT));
		helper.setBlock(RIGHT_OF_CHEST, chest.setValue(ChestBlock.TYPE, ChestType.RIGHT));
	}

	/** A survival player of the server's list, inside the structure. */
	private static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new Vec3(2.5, 1, 0.5)));
		player.getInventory().clearContent();
		return player;
	}

	private static ServerPlayer sneaking(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.setShiftKeyDown(true);
		return player;
	}

	/** Puts the stack in the selected slot; the very same object. */
	private static ItemStack hold(ServerPlayer player, ItemStack stack) {
		player.getInventory().setItem(player.getInventory().getSelectedSlot(), stack);
		return stack;
	}

	/** The server's handling of a right-click of the held item on the top of {@code pos}. */
	private static InteractionResult rightClick(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		BlockPos absolute = helper.absolutePos(pos);
		return player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(absolute).add(0, 0.5, 0), Direction.UP, absolute, false));
	}

	/** The server's handling of a right-click of the held item in the air. */
	private static void use(GameTestHelper helper, ServerPlayer player) {
		player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
	}

	private static void finish(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	private static void equal(GameTestHelper helper, Object expected, Object actual, String what) {
		check(helper, expected.equals(actual), what + ": expected " + expected + ", was " + actual);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
