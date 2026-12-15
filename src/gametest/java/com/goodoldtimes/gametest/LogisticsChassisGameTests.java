package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.groundCount;
import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;
import static com.goodoldtimes.gametest.LogisticsNetworkGameTests.pipe;

import com.goodoldtimes.logisticspipes.ChassisLogic;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsItems;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.goodoldtimes.logisticspipes.logic.ModuleKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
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

	private static void pointsAt(GameTestHelper helper, Direction face) {
		Direction target = pipe(helper, CHASSIS).host().target();
		check(helper, target == face, "the chassis points at " + target + ", not at " + face);
	}
}
