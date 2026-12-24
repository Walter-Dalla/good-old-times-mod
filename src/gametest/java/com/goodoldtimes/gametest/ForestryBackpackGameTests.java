package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.forestry.BackpackItem;
import com.goodoldtimes.forestry.BackpackMenu;
import com.goodoldtimes.forestry.BeePages;
import com.goodoldtimes.forestry.ForestryBackpacks;
import com.goodoldtimes.forestry.ForestryBees;
import com.goodoldtimes.forestry.ForestryBrewing;
import com.goodoldtimes.forestry.storage.BackpackRule.Mode;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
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
			helper.setBlock(CHEST, Blocks.AIR);
			helper.setBlock(RIGHT_OF_CHEST, Blocks.AIR);
			var chest = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH);
			helper.setBlock(CHEST, chest.setValue(ChestBlock.TYPE, ChestType.LEFT));
			helper.setBlock(RIGHT_OF_CHEST, chest.setValue(ChestBlock.TYPE, ChestType.RIGHT));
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
