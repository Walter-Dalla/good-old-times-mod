package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.chest;
import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.groundCount;
import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.LogisticsNetworkGameTests.pipe;

import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.logisticspipes.BasicLogic;
import com.goodoldtimes.logisticspipes.ChassisLogic;
import com.goodoldtimes.logisticspipes.ChassisMenu;
import com.goodoldtimes.logisticspipes.ItemKey;
import com.goodoldtimes.logisticspipes.ItemSinkMenu;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsItems;
import com.goodoldtimes.logisticspipes.LogisticsPipeBlockEntity;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.goodoldtimes.logisticspipes.logic.ModuleKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** In-world checks of Logistics Pipes: the chassis pipes. */
public class LogisticsChassisGameTests {
	/** Where the chassis of most tests stands. */
	private static final BlockPos CHASSIS = new BlockPos(3, 3, 3);

	/** A chassis with one chest beside it points at it from its first tick, whichever its face. */
	@GameTest
	public void chassisPointsAtTheOnlyInventory(GameTestHelper helper) {
		for (Direction face : Direction.values()) {
			helper.setBlock(CHASSIS, Blocks.AIR);
			helper.setBlock(CHASSIS.relative(face), Blocks.CHEST);
			chassis(helper, LogisticsPipeKind.CHASSIS_MK1);
			check(helper, pipe(helper, CHASSIS).host().target() == null, "it points somewhere before its first tick");
			pipe(helper, CHASSIS).serverTick();
			pointsAt(helper, face);
			helper.setBlock(CHASSIS.relative(face), Blocks.AIR);
		}
		helper.succeed();
	}

	/** Broken, a chassis drops each module once, and itself not through them. */
	@GameTest
	public void brokenChassisDropsItsModules(GameTestHelper helper) {
		ChassisLogic logic = chassis(helper, LogisticsPipeKind.CHASSIS_MK3);
		put(logic, 0, ModuleKind.ITEM_SINK);
		put(logic, 2, ModuleKind.BLANK);
		pipe(helper, CHASSIS).serverTick();
		helper.destroyBlock(CHASSIS);
		check(helper, groundCount(helper, LogisticsItems.module(ModuleKind.ITEM_SINK)) == 1
				&& groundCount(helper, LogisticsItems.module(ModuleKind.BLANK)) == 1, "the modules did not drop once each");
		check(helper, logic.moduleItems().isEmpty() && logic.module(0) == null, "the broken chassis still holds modules");
		helper.succeed();
	}

	/** A stone stays in the hand, a module goes in; shift moves one module to the first free slot and back, and no stone. */
	@GameTest
	public void chassisSlotTakesOnlyModules(GameTestHelper helper) {
		ChassisLogic logic = chassis(helper, LogisticsPipeKind.CHASSIS_MK2);
		ServerPlayer player = wrenchHolder(helper);
		ChassisMenu menu = openChassis(helper, player);
		check(helper, menu.moduleSlots() == 2 && menu.slots.size() == 2 + 36, menu.slots.size() + " slots");
		menu.setCarried(new ItemStack(Items.STONE, 3));
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		check(helper, logic.moduleItems().isEmpty() && menu.getCarried().getCount() == 3, "a stone went in");
		menu.setCarried(new ItemStack(LogisticsItems.module(ModuleKind.BLANK)));
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		check(helper, logic.module(0) != null && menu.getCarried().isEmpty(), "the module did not go in");

		int hand = menu.slots.size() - 9 + 1;
		menu.slots.get(hand).set(new ItemStack(Items.STONE, 3));
		menu.clicked(hand, 0, ContainerInput.QUICK_MOVE, player);
		check(helper, logic.module(1) == null && menu.slots.get(hand).getItem().getCount() == 3, "shift moved the stone");
		menu.slots.get(hand).set(new ItemStack(LogisticsItems.module(ModuleKind.ITEM_SINK), 3));
		menu.clicked(hand, 0, ContainerInput.QUICK_MOVE, player);
		check(helper, logic.module(1) != null && logic.moduleItems().getItem(1).getCount() == 1 && menu.slots.get(hand).getItem().getCount() == 2,
				"shift left " + menu.slots.get(hand).getItem() + " and put " + logic.moduleItems().getItem(1));
		menu.clicked(1, 0, ContainerInput.QUICK_MOVE, player);
		check(helper, logic.module(1) == null && player.getInventory().countItem(LogisticsItems.module(ModuleKind.ITEM_SINK)) == 3,
				"shift brought back " + player.getInventory().countItem(LogisticsItems.module(ModuleKind.ITEM_SINK)));
		player.closeContainer();
		helper.succeed();
	}

	/** Of a stack of modules a slot takes one. */
	@GameTest
	public void chassisSlotHoldsOneModule(GameTestHelper helper) {
		ChassisLogic logic = chassis(helper, LogisticsPipeKind.CHASSIS_MK1);
		ServerPlayer player = wrenchHolder(helper);
		ChassisMenu menu = openChassis(helper, player);
		menu.setCarried(new ItemStack(LogisticsItems.module(ModuleKind.BLANK), 5));
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		check(helper, logic.moduleItems().getItem(0).getCount() == 1 && menu.getCarried().getCount() == 4,
				logic.moduleItems().getItem(0) + " in the slot, " + menu.getCarried() + " left");
		menu.setCarried(ItemStack.EMPTY);
		player.closeContainer();
		helper.succeed();
	}

	/** Each button opens the list of its module, as its kind shows it; an empty slot, a module without a menu and an unknown slot open nothing. */
	@GameTest
	public void menuButtonOpensTheModuleMenu(GameTestHelper helper) {
		ChassisLogic logic = chassis(helper, LogisticsPipeKind.CHASSIS_MK5);
		put(logic, 1, ModuleKind.ITEM_SINK);
		put(logic, 2, ModuleKind.TERMINUS);
		put(logic, 3, ModuleKind.PASSIVE_SUPPLIER);
		put(logic, 4, ModuleKind.POLYMORPHIC_ITEM_SINK);
		ServerPlayer player = wrenchHolder(helper);
		ChassisMenu menu = openChassis(helper, player);
		for (int button : new int[] {-1, 0, 4, 8, 1000}) {
			check(helper, !menu.clickMenuButton(player, button) && player.containerMenu == menu, "the button " + button + " opened " + player.containerMenu);
		}
		ItemSinkMenu.Variant[] variants = {ItemSinkMenu.Variant.WANTED, ItemSinkMenu.Variant.TERMINATED, ItemSinkMenu.Variant.KEPT};
		for (int slot = 1; slot <= 3; slot++) {
			check(helper, menu.clickMenuButton(player, slot) && player.containerMenu instanceof ItemSinkMenu, "the button " + slot + " opened " + player.containerMenu);
			ItemSinkMenu list = (ItemSinkMenu) player.containerMenu;
			check(helper, list.variant() == variants[slot - 1] && list.module() == slot, "opened as " + list.variant() + " of the slot " + list.module());
			list.setCarried(new ItemStack(Items.DIAMOND, 5));
			list.clicked(0, 0, ContainerInput.PICKUP, player);
			list.setCarried(ItemStack.EMPTY);
			int marked = holder(logic, slot).items().count(key(Items.DIAMOND));
			check(helper, marked == (slot == 3 ? 5 : 1), "the click marked " + marked + " in the module " + slot);
			menu = openChassis(helper, player);
		}
		check(helper, menu.clickMenuButton(player, 1) && player.containerMenu.clickMenuButton(player, 0) && holder(logic, 1).defaultRoute(),
				"the default route did not turn on");
		player.closeContainer();
		helper.succeed();
	}

	/**
	 * A module's menu the player closes gives the chassis menu back; that one, closed, stays so. A
	 * player who opened another menu instead, or who is far away, gets nothing.
	 */
	@GameTest
	public void closingAModuleMenuBringsTheChassisMenuBack(GameTestHelper helper) {
		ChassisLogic logic = chassis(helper, LogisticsPipeKind.CHASSIS_MK1);
		put(logic, 0, ModuleKind.ITEM_SINK);
		LogisticsPipeBlockEntity pipe = pipe(helper, CHASSIS);
		ServerPlayer player = wrenchHolder(helper);
		check(helper, openChassis(helper, player).clickMenuButton(player, 0), "the button opened nothing");
		pipe.serverTick();
		check(helper, player.containerMenu instanceof ItemSinkMenu, "with the module's menu open the tick gave " + player.containerMenu);
		player.closeContainer();
		pipe.serverTick();
		check(helper, player.containerMenu instanceof ChassisMenu, "closing the module's menu gave " + player.containerMenu);
		player.closeContainer();
		pipe.serverTick();
		check(helper, player.containerMenu == player.inventoryMenu, "closing the chassis menu gave " + player.containerMenu);

		openChassis(helper, player).clickMenuButton(player, 0);
		player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> ChestMenu.threeRows(id, inventory), Component.empty()));
		pipe.serverTick();
		check(helper, player.containerMenu instanceof ChestMenu, "another menu was replaced by " + player.containerMenu);
		player.closeContainer();
		pipe.serverTick();
		check(helper, player.containerMenu == player.inventoryMenu, "closing another menu gave " + player.containerMenu);

		openChassis(helper, player).clickMenuButton(player, 0);
		player.closeContainer();
		player.snapTo(player.getX(), player.getY() + 100, player.getZ());
		pipe.serverTick();
		check(helper, player.containerMenu == player.inventoryMenu, "far away the player got " + player.containerMenu);
		helper.succeed();
	}

	/**
	 * Taking a module out closes its open menu at once, so nothing more is written to its settings;
	 * the menu of the module in another slot stays. A broken chassis closes it too.
	 */
	@GameTest
	public void takingAModuleOutClosesItsMenu(GameTestHelper helper) {
		ChassisLogic logic = chassis(helper, LogisticsPipeKind.CHASSIS_MK3);
		for (int slot = 0; slot < 3; slot++) {
			put(logic, slot, ModuleKind.ITEM_SINK);
			mark(logic, slot, 0, Items.DIAMOND, 1);
		}
		ServerPlayer player = wrenchHolder(helper);
		check(helper, openChassis(helper, player).clickMenuButton(player, 1), "the button opened nothing");
		logic.moduleItems().setItem(0, ItemStack.EMPTY);
		check(helper, player.containerMenu instanceof ItemSinkMenu, "another module's leaving closed the menu");
		ItemSinkMenu.Holder taken = holder(logic, 1);
		ItemStack item = logic.moduleItems().removeItem(1, 1);
		check(helper, player.containerMenu == player.inventoryMenu, "the menu of a module that left is open: " + player.containerMenu);
		check(helper, taken.items().count(key(Items.DIAMOND)) == 1 && !taken.defaultRoute(), "the module that left changed");
		pipe(helper, CHASSIS).serverTick();
		check(helper, player.containerMenu == player.inventoryMenu, "then the player got " + player.containerMenu);

		logic.moduleItems().setItem(1, item);
		check(helper, holder(logic, 1).items().keys().isEmpty(), "the item kept the settings");
		check(helper, openChassis(helper, player).clickMenuButton(player, 2), "the button opened nothing");
		helper.destroyBlock(CHASSIS);
		check(helper, player.containerMenu == player.inventoryMenu, "with the chassis broken the player has " + player.containerMenu);
		helper.succeed();
	}

	/**
	 * A terminus takes its item past a nearer default route, and loses it to an item sink farther
	 * still. What no list has goes to the default route.
	 */
	@GameTest(maxTicks = 400)
	public void terminusBeatsADefaultRouteAndLosesToAnItemSink(GameTestHelper helper) {
		Row row = new Row(helper, LogisticsPipeKind.BASIC, LogisticsPipeKind.CHASSIS_MK1, LogisticsPipeKind.CHASSIS_MK1);
		basic(helper, row.at(1)).setDefaultRoute(true);
		put(logic(helper, row.at(2)), 0, ModuleKind.TERMINUS);
		put(logic(helper, row.at(3)), 0, ModuleKind.ITEM_SINK);
		mark(logic(helper, row.at(2)), 0, 0, Items.DIAMOND, 1);
		helper.startSequence().thenWaitUntil(row::routed).thenExecute(() -> {
			row.insert(new ItemStack(Items.DIAMOND, 2));
			row.insert(new ItemStack(Items.EMERALD, 4));
		}).thenWaitUntil(() -> {
			inChest(helper, row.at(2).above(), Items.DIAMOND, 2);
			inChest(helper, row.at(1).above(), Items.EMERALD, 4);
		}).thenExecute(() -> {
			mark(logic(helper, row.at(3)), 0, 0, Items.DIAMOND, 1);
			row.insert(new ItemStack(Items.DIAMOND, 3));
		}).thenWaitUntil(() -> inChest(helper, row.at(3).above(), Items.DIAMOND, 3))
				.thenExecute(() -> inChest(helper, row.at(2).above(), Items.DIAMOND, 2)).thenSucceed();
	}

	/**
	 * With 8 diamonds of the 10 to keep, a stack of 5 goes in whole; with 13 no more are taken, until
	 * the chest has fewer than 10 again. Two marks of the same item add up.
	 */
	@GameTest(maxTicks = 300)
	public void passiveSupplierStopsAtItsCount(GameTestHelper helper) {
		Row row = new Row(helper, LogisticsPipeKind.CHASSIS_MK1);
		ChassisLogic logic = logic(helper, row.at(1));
		put(logic, 0, ModuleKind.PASSIVE_SUPPLIER);
		mark(logic, 0, 0, Items.DIAMOND, 6);
		mark(logic, 0, 5, Items.DIAMOND, 4);
		chest(helper, row.at(1).above()).setItem(3, new ItemStack(Items.DIAMOND, 8));
		helper.startSequence().thenWaitUntil(row::routed).thenExecute(() -> {
			check(helper, logic.sinks(key(Items.EMERALD), 1) == null, "it takes what it does not list");
			row.insert(new ItemStack(Items.DIAMOND, 5));
		}).thenWaitUntil(() -> inChest(helper, row.at(1).above(), Items.DIAMOND, 13)).thenExecute(() -> {
			check(helper, logic.sinks(key(Items.DIAMOND), 1) == null, "with 13 it takes more");
			chest(helper, row.at(1).above()).removeItem(3, 3);
			check(helper, logic.sinks(key(Items.DIAMOND), 1) == null, "with exactly 10 it takes more");
			chest(helper, row.at(1).above()).removeItem(3, 1);
			check(helper, logic.sinks(key(Items.DIAMOND), 1) != null, "with 9 it takes none");
		}).thenSucceed();
	}

	/** A chest with an emerald gets emeralds and no diamond. */
	@GameTest(maxTicks = 300)
	public void polymorphicSinkTakesWhatTheChestAlreadyHolds(GameTestHelper helper) {
		Row row = new Row(helper, LogisticsPipeKind.CHASSIS_MK1);
		put(logic(helper, row.at(1)), 0, ModuleKind.POLYMORPHIC_ITEM_SINK);
		chest(helper, row.at(1).above()).setItem(26, new ItemStack(Items.EMERALD));
		helper.startSequence().thenWaitUntil(row::routed).thenExecute(() -> {
			row.insert(new ItemStack(Items.DIAMOND, 2));
			row.insert(new ItemStack(Items.EMERALD, 3));
		}).thenWaitUntil(() -> inChest(helper, row.at(1).above(), Items.EMERALD, 4)).thenExecute(() -> {
			inChest(helper, row.at(1).above(), Items.DIAMOND, 0);
			check(helper, pipe(helper, row.at(0)).waiting().size() == 1, "waiting at the first pipe: " + pipe(helper, row.at(0)).waiting());
		}).thenSucceed();
	}

	/**
	 * A basic pipe with a chest to its west, where items enter, and to its east the pipes given, each
	 * with a plain pipe before it and a chest above.
	 */
	private static final class Row {
		private final GameTestHelper helper;
		private final int pipes;

		Row(GameTestHelper helper, LogisticsPipeKind... kinds) {
			this.helper = helper;
			pipes = kinds.length + 1;
			helper.setBlock(at(0).west(), Blocks.CHEST);
			helper.setBlock(at(0), LogisticsBlocks.block(LogisticsPipeKind.BASIC));
			for (int i = 1; i < pipes; i++) {
				helper.setBlock(at(i).west(), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
				helper.setBlock(at(i).above(), Blocks.CHEST);
				helper.setBlock(at(i), LogisticsBlocks.block(kinds[i - 1]));
			}
		}

		/** Where a pipe of the row stands; 0 is the first. */
		BlockPos at(int pipe) {
			return new BlockPos(1 + 2 * pipe, 2, 3);
		}

		void insert(ItemStack stack) {
			BuildCraftItemPipeGameTests.insert(helper, at(0), Direction.WEST, stack);
		}

		/** Every pipe reaches every other one, and each chassis points at its chest. */
		void routed() {
			for (int i = 0; i < pipes; i++) {
				LogisticsPipeBlockEntity from = pipe(helper, at(i));
				check(helper, from.host().joined(), "the pipe " + i + " is in no network");
				for (int j = 0; j < pipes; j++) {
					LogisticsPipeBlockEntity to = pipe(helper, at(j));
					check(helper, to.host().joined() && from.net().reachable(from.routerId(), to.routerId()), "no route from " + i + " to " + j);
				}
				check(helper, !from.logisticsKind().chassis() || from.host().target() == Direction.UP, "the chassis " + i + " points at " + from.host().target());
			}
		}
	}

	private static ChassisLogic chassis(GameTestHelper helper, LogisticsPipeKind kind) {
		return chassis(helper, CHASSIS, kind);
	}

	private static ChassisLogic chassis(GameTestHelper helper, BlockPos pos, LogisticsPipeKind kind) {
		helper.setBlock(pos, LogisticsBlocks.block(kind));
		return logic(helper, pos);
	}

	private static ChassisLogic logic(GameTestHelper helper, BlockPos pos) {
		ChassisLogic logic = pipe(helper, pos).logic(ChassisLogic.class);
		check(helper, logic != null, "the chassis has the logic " + pipe(helper, pos).logic());
		return logic;
	}

	private static void put(ChassisLogic logic, int slot, ModuleKind kind) {
		logic.moduleItems().setItem(slot, new ItemStack(LogisticsItems.module(kind)));
	}

	private static ItemKey key(Item item) {
		return ItemKey.of(new ItemStack(item));
	}

	private static ItemSinkMenu.Holder holder(ChassisLogic logic, int slot) {
		return (ItemSinkMenu.Holder) logic.module(slot);
	}

	/** Marks an item in the list of the module in a slot. */
	private static void mark(ChassisLogic logic, int slot, int mark, Item item, int count) {
		holder(logic, slot).items().set(mark, key(item), count);
	}

	private static BasicLogic basic(GameTestHelper helper, BlockPos pos) {
		return pipe(helper, pos).logic(BasicLogic.class);
	}

	private static void inChest(GameTestHelper helper, BlockPos pos, Item item, int count) {
		int there = chest(helper, pos).countItem(item);
		check(helper, there == count, there + " of " + item + " in the chest at " + pos + ", not " + count);
	}

	/** A player right above the chassis with the wrench in hand. */
	private static ServerPlayer wrenchHolder(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos above = helper.absolutePos(CHASSIS.above());
		player.snapTo(above.getX() + 0.5, above.getY(), above.getZ() + 0.5);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftItems.WRENCH));
		return player;
	}

	/** Ticks the chassis, for it to be in the network, and clicks it with the wrench. */
	private static ChassisMenu openChassis(GameTestHelper helper, ServerPlayer player) {
		pipe(helper, CHASSIS).serverTick();
		helper.useBlock(CHASSIS, player);
		check(helper, player.containerMenu instanceof ChassisMenu, "the wrench opened " + player.containerMenu);
		return (ChassisMenu) player.containerMenu;
	}

	private static void pointsAt(GameTestHelper helper, Direction face) {
		Direction target = pipe(helper, CHASSIS).host().target();
		check(helper, target == face, "the chassis points at " + target + ", not at " + face);
	}
}
