package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.groundCount;
import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.LogisticsNetworkGameTests.pipe;

import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.logisticspipes.ChassisLogic;
import com.goodoldtimes.logisticspipes.ChassisMenu;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsItems;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.goodoldtimes.logisticspipes.logic.ModuleKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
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

	private static ServerPlayer wrenchHolder(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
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
