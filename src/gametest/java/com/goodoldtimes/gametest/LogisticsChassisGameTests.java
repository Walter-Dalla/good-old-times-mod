package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.chest;
import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.groundCount;
import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.LogisticsNetworkGameTests.pipe;

import java.util.List;

import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.gate.Statements;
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
import com.goodoldtimes.logisticspipes.logic.GhostSlots;
import com.goodoldtimes.logisticspipes.logic.ModuleKind;
import com.goodoldtimes.logisticspipes.routing.RoutedTag;
import com.goodoldtimes.logisticspipes.routing.SinkPriority;
import com.goodoldtimes.logisticspipes.routing.SinkReply;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of Logistics Pipes: the chassis pipes. */
public class LogisticsChassisGameTests {
	/** Where the chassis of most tests stands. */
	private static final BlockPos CHASSIS = new BlockPos(3, 3, 3);
	/** The gate action that switches a logistics pipe off. */
	private static final Statements.Action DISABLE = new Statements.Action(LogisticsPipeBlockEntity.DISABLE_ACTION_ID);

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

	/** Between a plain pipe and a chest, each sneaking click with the wrench turns the chassis to the other one, and opens nothing. */
	@GameTest
	public void sneakWrenchTurnsToTheNextConnectedFace(GameTestHelper helper) {
		plainPipe(helper, CHASSIS.west());
		helper.setBlock(CHASSIS.east(), Blocks.CHEST);
		chassis(helper, LogisticsPipeKind.CHASSIS_MK1);
		pipe(helper, CHASSIS).serverTick();
		pointsAt(helper, Direction.WEST);
		ServerPlayer player = wrenchHolder(helper);
		player.setShiftKeyDown(true);
		for (Direction face : new Direction[] {Direction.EAST, Direction.WEST, Direction.EAST}) {
			check(helper, gameClick(helper, player) == InteractionResult.SUCCESS, "the click was not used");
			pointsAt(helper, face);
			pipe(helper, CHASSIS).serverTick();
			pointsAt(helper, face);
		}
		check(helper, player.containerMenu == player.inventoryMenu, "the click opened " + player.containerMenu);
		helper.succeed();
	}

	@GameTest
	public void wrenchWithoutSneakingOpensTheMenuAndDoesNotTurn(GameTestHelper helper) {
		helper.setBlock(CHASSIS.west(), Blocks.CHEST);
		helper.setBlock(CHASSIS.east(), Blocks.CHEST);
		chassis(helper, LogisticsPipeKind.CHASSIS_MK4);
		ServerPlayer player = wrenchHolder(helper);
		ChassisMenu menu = openChassis(helper, player);
		check(helper, menu.moduleSlots() == 4, "the menu of a Mk4 has " + menu.moduleSlots() + " slots");
		pointsAt(helper, Direction.WEST);
		player.closeContainer();
		helper.succeed();
	}

	/** A plain pipe is a face like any other, but there is no inventory there: even a default route takes nothing. */
	@GameTest
	public void chassisMayPointAtAPlainPipeAndThenSinksNothing(GameTestHelper helper) {
		plainPipe(helper, CHASSIS.west());
		ChassisLogic logic = chassis(helper, LogisticsPipeKind.CHASSIS_MK1);
		put(logic, 0, ModuleKind.ITEM_SINK);
		holder(logic, 0).setDefaultRoute(true);
		pipe(helper, CHASSIS).serverTick();
		pointsAt(helper, Direction.WEST);
		check(helper, logic.sinks(key(Items.DIAMOND), 1) == null && !logic.stillWants(new ItemStack(Items.DIAMOND)), "it takes items with no inventory");
		helper.succeed();
	}

	/** The face in use is still good: the chest gets it only by the wrench. */
	@GameTest
	public void chestPlacedLaterDoesNotTurnTheChassis(GameTestHelper helper) {
		plainPipe(helper, CHASSIS.west());
		chassis(helper, LogisticsPipeKind.CHASSIS_MK1);
		pipe(helper, CHASSIS).serverTick();
		helper.setBlock(CHASSIS.east(), Blocks.CHEST);
		pipe(helper, CHASSIS).serverTick();
		pointsAt(helper, Direction.WEST);
		helper.succeed();
	}

	/**
	 * With a logistics pipe behind a plain one, and another right beside it, the chassis has no face,
	 * neither by itself nor by the wrench, and none either when a third one is placed beside it. A
	 * chest is the only face.
	 */
	@GameTest
	public void chassisNeverPointsAtARoutedArm(GameTestHelper helper) {
		plainPipe(helper, CHASSIS.west());
		helper.setBlock(CHASSIS.west(2), LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		helper.setBlock(CHASSIS.east(), LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		chassis(helper, LogisticsPipeKind.CHASSIS_MK1);
		pipe(helper, CHASSIS).serverTick();
		pointsAt(helper, null);
		ServerPlayer player = wrenchHolder(helper);
		player.setShiftKeyDown(true);
		gameClick(helper, player);
		pointsAt(helper, null);
		// Not searched yet: only the block tells what it is.
		helper.setBlock(CHASSIS.south(), LogisticsBlocks.block(LogisticsPipeKind.BASIC));
		pipe(helper, CHASSIS).serverTick();
		pointsAt(helper, null);
		helper.setBlock(CHASSIS.below(), Blocks.CHEST);
		pipe(helper, CHASSIS).serverTick();
		pointsAt(helper, Direction.DOWN);
		gameClick(helper, player);
		pointsAt(helper, Direction.DOWN);
		helper.succeed();
	}

	/** Without its chest the chassis turns to the other one, also while a gate has it off; without any it stays as it is. */
	@GameTest
	public void removedInventoryMakesTheChassisTurn(GameTestHelper helper) {
		helper.setBlock(CHASSIS.above(), Blocks.CHEST);
		helper.setBlock(CHASSIS.east(), Blocks.CHEST);
		ChassisLogic logic = chassis(helper, LogisticsPipeKind.CHASSIS_MK1);
		pipe(helper, CHASSIS).serverTick();
		pointsAt(helper, Direction.UP);
		helper.setBlock(CHASSIS.above(), Blocks.AIR);
		pipe(helper, CHASSIS).gateActions(List.of(DISABLE));
		logic.tick();
		pointsAt(helper, Direction.EAST);
		helper.setBlock(CHASSIS.east(), Blocks.AIR);
		logic.tick();
		pointsAt(helper, Direction.EAST);
		helper.succeed();
	}

	/** In the lowest and in the highest block of the world, where one neighbour is outside it, the chassis still takes its face and changes it. */
	@GameTest
	public void chassisAtTheEdgeOfTheWorldTakesItsFace(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int origin = helper.absolutePos(BlockPos.ZERO).getY();
		for (int y : new int[] {level.getMinY(), level.getMaxY()}) {
			BlockPos pos = new BlockPos(CHASSIS.getX(), y - origin, CHASSIS.getZ());
			List<BlockPos> places = List.of(pos, pos.west(), pos.east());
			List<BlockState> before = places.stream().map(helper::getBlockState).toList();
			try {
				helper.setBlock(pos.west(), Blocks.CHEST);
				helper.setBlock(pos.east(), Blocks.CHEST);
				chassis(helper, pos, LogisticsPipeKind.CHASSIS_MK1);
				pipe(helper, pos).serverTick();
				check(helper, pipe(helper, pos).host().target() == Direction.WEST, "at y " + y + " it points at " + pipe(helper, pos).host().target());
				helper.setBlock(pos.west(), Blocks.AIR);
				pipe(helper, pos).serverTick();
				check(helper, pipe(helper, pos).host().target() == Direction.EAST, "at y " + y + " it then points at " + pipe(helper, pos).host().target());
			} finally {
				for (int i = 0; i < places.size(); i++) {
					helper.setBlock(places.get(i), before.get(i));
				}
			}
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
	 * The number key puts the module of the hotbar in place of the one in the slot: one of the same
	 * kind goes on with the settings of the slot, one of another kind starts with none, and so does
	 * the first kind when it comes back.
	 */
	@GameTest
	public void swappedModuleOfTheSameKindKeepsTheSettings(GameTestHelper helper) {
		ChassisLogic logic = chassis(helper, LogisticsPipeKind.CHASSIS_MK1);
		put(logic, 0, ModuleKind.ITEM_SINK);
		mark(logic, 0, 4, Items.DIAMOND, 1);
		holder(logic, 0).setDefaultRoute(true);
		ServerPlayer player = wrenchHolder(helper);
		ChassisMenu menu = openChassis(helper, player);
		ItemStack named = new ItemStack(LogisticsItems.module(ModuleKind.ITEM_SINK));
		named.set(DataComponents.CUSTOM_NAME, Component.literal("gems"));
		player.getInventory().setItem(2, named.copy());
		menu.clicked(0, 2, ContainerInput.SWAP, player);
		check(helper, ItemStack.matches(logic.moduleItems().getItem(0), named) && player.getInventory().getItem(2).is(LogisticsItems.module(ModuleKind.ITEM_SINK)),
				"the key left " + logic.moduleItems().getItem(0) + " in the slot and " + player.getInventory().getItem(2) + " in the hotbar");
		check(helper, holder(logic, 0).items().count(key(Items.DIAMOND)) == 1 && holder(logic, 0).defaultRoute(), "the same kind lost the settings");

		for (ModuleKind kind : new ModuleKind[] {ModuleKind.TERMINUS, ModuleKind.ITEM_SINK}) {
			player.getInventory().setItem(2, new ItemStack(LogisticsItems.module(kind)));
			menu.clicked(0, 2, ContainerInput.SWAP, player);
			check(helper, logic.moduleItems().getItem(0).is(LogisticsItems.module(kind)), "the key left " + logic.moduleItems().getItem(0));
			check(helper, holder(logic, 0).items().keys().isEmpty() && !holder(logic, 0).defaultRoute(), kind + " started with the settings of another kind");
			mark(logic, 0, 0, Items.EMERALD, 1);
		}
		player.closeContainer();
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

	/** With a chest on two faces the items go into the pointed one only. */
	@GameTest(maxTicks = 300)
	public void itemSinkModuleDeliversToThePointedChestOnly(GameTestHelper helper) {
		Row row = new Row(helper, LogisticsPipeKind.CHASSIS_MK2);
		helper.setBlock(row.at(1).east(), Blocks.CHEST);
		put(logic(helper, row.at(1)), 1, ModuleKind.ITEM_SINK);
		mark(logic(helper, row.at(1)), 1, 8, Items.DIAMOND, 1);
		helper.startSequence().thenWaitUntil(row::routed).thenExecute(() -> {
			for (int i = 0; i < 8; i++) {
				row.insert(new ItemStack(Items.DIAMOND));
			}
		}).thenWaitUntil(() -> inChest(helper, row.at(1).above(), Items.DIAMOND, 8))
				.thenExecute(() -> inChest(helper, row.at(1).east(), Items.DIAMOND, 0)).thenSucceed();
	}

	/** With every slot taken nothing is accepted, whatever the module; a pile with room for 4 takes that item, up to 4. */
	@GameTest
	public void fullChestSinksNothing(GameTestHelper helper) {
		helper.setBlock(CHASSIS.above(), Blocks.CHEST);
		ChassisLogic logic = chassis(helper, LogisticsPipeKind.CHASSIS_MK1);
		put(logic, 0, ModuleKind.ITEM_SINK);
		holder(logic, 0).setDefaultRoute(true);
		pipe(helper, CHASSIS).serverTick();
		fill(helper, CHASSIS.above(), new ItemStack(Items.DIAMOND, 64));
		check(helper, logic.sinks(key(Items.DIAMOND), 1) == null && !logic.stillWants(new ItemStack(Items.DIAMOND)), "a full chest takes diamonds");
		chest(helper, CHASSIS.above()).setItem(0, new ItemStack(Items.DIAMOND, 60));
		check(helper, logic.sinks(key(Items.EMERALD), 1) == null, "a chest without a free slot takes emeralds");
		SinkReply reply = logic.sinks(key(Items.DIAMOND), 1);
		check(helper, reply != null && reply.maxItems() == 4, "with room for 4 it answers " + reply);
		helper.succeed();
	}

	/**
	 * Sixteen diamonds for a chest with room for 10: ten enter the chassis again by its pointed face
	 * and end in the chest, six go to the next pipe that takes them.
	 */
	@GameTest(maxTicks = 500)
	public void stackLargerThanTheRoomIsSplit(GameTestHelper helper) {
		Row row = new Row(helper, LogisticsPipeKind.CHASSIS_MK1, LogisticsPipeKind.BASIC);
		put(logic(helper, row.at(1)), 0, ModuleKind.ITEM_SINK);
		mark(logic(helper, row.at(1)), 0, 0, Items.DIAMOND, 1);
		basic(helper, row.at(2)).setDefaultRoute(true);
		fill(helper, row.at(1).above(), new ItemStack(Items.DIAMOND, 54));
		helper.startSequence().thenWaitUntil(row::routed)
				.thenExecute(() -> row.insert(new ItemStack(Items.DIAMOND, 16)))
				.thenWaitUntil(() -> check(helper, pipe(helper, row.at(1)).items().stream()
						.anyMatch(item -> item.stack().getCount() == 10 && item.entry() == MjSide.UP), "the part that fits did not enter again"))
				.thenWaitUntil(() -> {
					inChest(helper, row.at(1).above(), Items.DIAMOND, 64);
					inChest(helper, row.at(2).above(), Items.DIAMOND, 6);
				})
				.thenExecuteAfter(20, () -> {
					inChest(helper, row.at(1).above(), Items.DIAMOND, 64);
					inChest(helper, row.at(2).above(), Items.DIAMOND, 6);
					check(helper, groundCount(helper, Items.DIAMOND) == 0, "diamonds dropped");
				}).thenSucceed();
	}

	/**
	 * Four diamonds put in the chest while the part of 10 enters again leave room for 6: the part is
	 * split once more, and 6 and 4 go on to the next pipe.
	 */
	@GameTest(maxTicks = 700)
	public void roomThatShrinksAfterTheSplitSplitsAgain(GameTestHelper helper) {
		Row row = new Row(helper, LogisticsPipeKind.CHASSIS_MK1, LogisticsPipeKind.BASIC);
		put(logic(helper, row.at(1)), 0, ModuleKind.ITEM_SINK);
		mark(logic(helper, row.at(1)), 0, 0, Items.DIAMOND, 1);
		basic(helper, row.at(2)).setDefaultRoute(true);
		fill(helper, row.at(1).above(), new ItemStack(Items.DIAMOND, 54));
		helper.startSequence().thenWaitUntil(row::routed)
				.thenExecute(() -> row.insert(new ItemStack(Items.DIAMOND, 16)))
				.thenWaitUntil(() -> check(helper, pipe(helper, row.at(1)).items().stream()
						.anyMatch(item -> item.stack().getCount() == 10 && item.entry() == MjSide.UP && item.toCentre()), "the part that fits did not enter again"))
				.thenExecute(() -> chest(helper, row.at(1).above()).setItem(0, new ItemStack(Items.DIAMOND, 58)))
				.thenWaitUntil(() -> {
					inChest(helper, row.at(1).above(), Items.DIAMOND, 64);
					inChest(helper, row.at(2).above(), Items.DIAMOND, 10);
				})
				.thenExecuteAfter(60, () -> {
					inChest(helper, row.at(1).above(), Items.DIAMOND, 64);
					inChest(helper, row.at(2).above(), Items.DIAMOND, 10);
					check(helper, row.empty() && groundCount(helper, Items.DIAMOND) == 0, "diamonds are left in the pipes or dropped");
				}).thenSucceed();
	}

	/**
	 * Thirty-two diamonds for two chassis with room for 10 and for 5: both chests fill up, and the
	 * 17 that fit nowhere drop, instead of going from one to the other for ever.
	 */
	@GameTest(maxTicks = 1500)
	public void twoChassisShortOfRoomEndTheSplits(GameTestHelper helper) {
		Row row = new Row(helper, LogisticsPipeKind.CHASSIS_MK1, LogisticsPipeKind.CHASSIS_MK1);
		for (int i = 1; i <= 2; i++) {
			put(logic(helper, row.at(i)), 0, ModuleKind.ITEM_SINK);
			mark(logic(helper, row.at(i)), 0, 0, Items.DIAMOND, 1);
		}
		fill(helper, row.at(1).above(), new ItemStack(Items.DIAMOND, 54));
		fill(helper, row.at(2).above(), new ItemStack(Items.DIAMOND, 59));
		Runnable ended = () -> {
			inChest(helper, row.at(1).above(), Items.DIAMOND, 64);
			inChest(helper, row.at(2).above(), Items.DIAMOND, 64);
			check(helper, groundCount(helper, Items.DIAMOND) == 17, groundCount(helper, Items.DIAMOND) + " diamonds dropped");
			check(helper, row.empty(), "diamonds are left in the pipes");
		};
		helper.startSequence().thenWaitUntil(row::routed)
				.thenExecute(() -> row.insert(new ItemStack(Items.DIAMOND, 32)))
				.thenWaitUntil(ended)
				.thenExecuteAfter(60, ended).thenSucceed();
	}

	/** A stack on its way to a chassis that a gate switched off goes to the next pipe that takes it; its chest stays empty. */
	@GameTest(maxTicks = 400)
	public void disabledChassisRefusesAnArrivingItem(GameTestHelper helper) {
		Row row = new Row(helper, LogisticsPipeKind.CHASSIS_MK1, LogisticsPipeKind.BASIC);
		put(logic(helper, row.at(1)), 0, ModuleKind.ITEM_SINK);
		mark(logic(helper, row.at(1)), 0, 0, Items.DIAMOND, 1);
		basic(helper, row.at(2)).setDefaultRoute(true);
		helper.startSequence().thenWaitUntil(row::routed).thenExecute(() -> {
			row.insert(new ItemStack(Items.DIAMOND, 5));
		}).thenWaitUntil(() -> {
			LogisticsPipeBlockEntity chassis = pipe(helper, row.at(1));
			check(helper, chassis.items().size() == 1 && chassis.items().getFirst().tag() instanceof RoutedTag tag
					&& chassis.routerId().equals(tag.destination()), "the stack is not in the chassis yet");
			chassis.gateActions(List.of(DISABLE));
		}).thenWaitUntil(() -> inChest(helper, row.at(2).above(), Items.DIAMOND, 5)).thenExecute(() -> {
			check(helper, !pipe(helper, row.at(1)).host().enabled(), "the chassis is on again");
			inChest(helper, row.at(1).above(), Items.DIAMOND, 0);
		}).thenSucceed();
	}

	/** The answer is that of the first slot, though the second module would answer more strongly. */
	@GameTest
	public void firstModuleThatAnswersWins(GameTestHelper helper) {
		helper.setBlock(CHASSIS.above(), Blocks.CHEST);
		ChassisLogic logic = chassis(helper, LogisticsPipeKind.CHASSIS_MK3);
		pipe(helper, CHASSIS).serverTick();
		put(logic, 0, ModuleKind.BLANK);
		put(logic, 1, ModuleKind.ITEM_SINK);
		put(logic, 2, ModuleKind.PASSIVE_SUPPLIER);
		mark(logic, 2, 0, Items.DIAMOND, 5);
		check(helper, sinks(logic, Items.DIAMOND) == SinkPriority.PASSIVE_SUPPLIER, "with one that refuses before it: " + sinks(logic, Items.DIAMOND));
		holder(logic, 1).setDefaultRoute(true);
		check(helper, sinks(logic, Items.DIAMOND) == SinkPriority.DEFAULT_ROUTE, "with a default route before it: " + sinks(logic, Items.DIAMOND));
		mark(logic, 1, 0, Items.DIAMOND, 1);
		check(helper, sinks(logic, Items.DIAMOND) == SinkPriority.ITEM_SINK, "with an item sink before it: " + sinks(logic, Items.DIAMOND));
		helper.succeed();
	}

	/** Each chassis holds the modules of its mark; the Mk5 eight of them, all at work. */
	@GameTest
	public void mkFiveHoldsEightModules(GameTestHelper helper) {
		int[] sizes = {1, 2, 3, 4, 8};
		for (int mark = 1; mark <= 5; mark++) {
			helper.setBlock(CHASSIS, Blocks.AIR);
			ChassisLogic logic = chassis(helper, LogisticsPipeKind.valueOf("CHASSIS_MK" + mark));
			check(helper, logic.moduleItems().getContainerSize() == sizes[mark - 1], "a Mk" + mark + " has " + logic.moduleItems().getContainerSize() + " slots");
		}
		helper.setBlock(CHASSIS.above(), Blocks.CHEST);
		ChassisLogic logic = logic(helper, CHASSIS);
		Item[] items = {Items.DIAMOND, Items.EMERALD, Items.STONE, Items.DIRT, Items.STICK, Items.COAL, Items.APPLE, Items.BOOK};
		for (int slot = 0; slot < 8; slot++) {
			put(logic, slot, ModuleKind.TERMINUS);
			mark(logic, slot, slot, items[slot], 1);
		}
		ServerPlayer player = wrenchHolder(helper);
		ChassisMenu menu = openChassis(helper, player);
		check(helper, menu.tall() && menu.moduleSlots() == 8, "the menu has " + menu.moduleSlots() + " slots");
		player.closeContainer();
		for (Item item : items) {
			check(helper, sinks(logic, item) == SinkPriority.TERMINUS, "no module took " + item);
		}
		check(helper, sinks(logic, Items.GOLD_INGOT) == null, "a module took gold");
		helper.succeed();
	}

	@GameTest
	public void blankModuleDoesNothing(GameTestHelper helper) {
		helper.setBlock(CHASSIS.above(), Blocks.CHEST);
		ChassisLogic logic = chassis(helper, LogisticsPipeKind.CHASSIS_MK1);
		put(logic, 0, ModuleKind.BLANK);
		chest(helper, CHASSIS.above()).setItem(0, new ItemStack(Items.DIAMOND));
		ServerPlayer player = wrenchHolder(helper);
		check(helper, !openChassis(helper, player).clickMenuButton(player, 0), "it opened a menu");
		player.closeContainer();
		check(helper, logic.module(0) != null && sinks(logic, Items.DIAMOND) == null && logic.available().isEmpty(), "it takes or offers diamonds");
		helper.succeed();
	}

	/**
	 * A saved Mk5 comes back with each module in its slot, the item of one with its name, and with
	 * the settings of each; then it takes the items of its lists as before.
	 */
	@GameTest(maxTicks = 400)
	public void modulesAndTheirDataSurviveSaveAndLoad(GameTestHelper helper) {
		Row row = new Row(helper, LogisticsPipeKind.CHASSIS_MK5);
		ChassisLogic placed = logic(helper, row.at(1));
		ItemStack named = new ItemStack(LogisticsItems.module(ModuleKind.ITEM_SINK));
		named.set(DataComponents.CUSTOM_NAME, Component.literal("gems"));
		placed.moduleItems().setItem(1, named);
		put(placed, 3, ModuleKind.PASSIVE_SUPPLIER);
		put(placed, 6, ModuleKind.TERMINUS);
		put(placed, 7, ModuleKind.BLANK);
		mark(placed, 1, 4, Items.DIAMOND, 1);
		holder(placed, 1).setDefaultRoute(true);
		mark(placed, 3, 8, Items.EMERALD, 40);
		mark(placed, 6, 0, Items.STICK, 1);
		helper.startSequence().thenWaitUntil(row::routed).thenExecute(() -> {
			ChassisLogic loaded = reloaded(helper, row.at(1));
			check(helper, loaded != placed, "the loaded pipe has no logic of its own");
			for (int slot = 0; slot < 8; slot++) {
				check(helper, ItemStack.matches(loaded.moduleItems().getItem(slot), placed.moduleItems().getItem(slot)),
						"slot " + slot + " loaded as " + loaded.moduleItems().getItem(slot));
				check(helper, (loaded.module(slot) == null) == (placed.module(slot) == null), "the module " + slot + " loaded as " + loaded.module(slot));
			}
			check(helper, holder(loaded, 1).items().get(4).equals(placed(1, 4, placed)) && holder(loaded, 1).defaultRoute(), "the item sink lost its settings");
			check(helper, holder(loaded, 3).items().get(8).equals(placed(3, 8, placed)), "the passive supplier lost its list");
			check(helper, holder(loaded, 6).items().get(0).equals(placed(6, 0, placed)), "the terminus lost its list");
			check(helper, pipe(helper, row.at(1)).host().target() == Direction.UP, "the face was lost");
		}).thenExecuteAfter(25, () -> row.insert(new ItemStack(Items.DIAMOND, 5)))
				.thenWaitUntil(() -> inChest(helper, row.at(1).above(), Items.DIAMOND, 5)).thenSucceed();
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

		/** Whether nothing moves nor waits in any pipe, the plain ones included. */
		boolean empty() {
			for (int i = 0; i < pipes; i++) {
				if (!pipe(helper, at(i)).items().isEmpty() || !pipe(helper, at(i)).waiting().isEmpty()
						|| i > 0 && !BuildCraftItemPipeGameTests.pipe(helper, at(i).west()).items().isEmpty()) {
					return false;
				}
			}
			return true;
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

	private static void plainPipe(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
	}

	/** Puts stone in every slot of a chest but the first, which gets the stack. */
	private static void fill(GameTestHelper helper, BlockPos pos, ItemStack first) {
		ChestBlockEntity chest = chest(helper, pos);
		chest.setItem(0, first);
		for (int slot = 1; slot < chest.getContainerSize(); slot++) {
			chest.setItem(slot, new ItemStack(Items.STONE, 64));
		}
	}

	/** How strongly the chassis wants an item; null when it does not. */
	private static SinkPriority sinks(ChassisLogic logic, Item item) {
		SinkReply reply = logic.sinks(key(item), 1);
		return reply == null ? null : reply.priority();
	}

	private static GhostSlots.Ghost<ItemKey> placed(int slot, int mark, ChassisLogic logic) {
		return holder(logic, slot).items().get(mark);
	}

	/** Saves the chassis and puts a loaded copy in its place, as when its chunk goes and comes back. */
	private static ChassisLogic reloaded(GameTestHelper helper, BlockPos pos) {
		LogisticsPipeBlockEntity pipe = pipe(helper, pos);
		CompoundTag saved = pipe.saveWithFullMetadata(helper.getLevel().registryAccess());
		LogisticsPipeBlockEntity loaded = LogisticsBlocks.PIPE.create(pipe.getBlockPos(), pipe.getBlockState());
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		helper.getLevel().removeBlockEntity(pipe.getBlockPos());
		helper.getLevel().setBlockEntity(loaded);
		return logic(helper, pos);
	}

	/** A right click on the chassis as the game starts it, which is all of it for a player who sneaks with an item. */
	private static InteractionResult gameClick(GameTestHelper helper, ServerPlayer player) {
		BlockPos at = helper.absolutePos(CHASSIS);
		return UseBlockCallback.EVENT.invoker().interact(player, helper.getLevel(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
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
