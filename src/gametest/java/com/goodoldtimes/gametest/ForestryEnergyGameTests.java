package com.goodoldtimes.gametest;

import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.forestry.ForestryEnergy;
import com.goodoldtimes.forestry.ForestryEngineBlock;
import com.goodoldtimes.forestry.ForestryEngineBlockEntity;
import com.goodoldtimes.forestry.ForestryEngineKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** In-world checks of Forestry's engines: facing, wrenches, delivery. */
public class ForestryEnergyGameTests {
	/** The engine under test. */
	private static final BlockPos ENGINE = new BlockPos(3, 2, 3);
	/** Ticks a cool engine needs to start a stroke and pass its middle (0.03 a tick), with room to spare. */
	private static final int DELIVERY_TICKS = 40;

	/** An engine placed with no receiver around points west, and so does its rule. */
	@GameTest
	public void newEngineFacesWest(GameTestHelper helper) {
		helper.setBlock(ENGINE, ForestryEnergy.block(ForestryEngineKind.PEAT_FIRED));
		checkFacing(helper, ENGINE, Direction.WEST);
		check(helper, engineAt(helper, ENGINE).rule().facing().name().equals(Direction.WEST.name()),
				"the rule faces " + engineAt(helper, ENGINE).rule().facing());
		helper.succeed();
	}

	/** With a receiver (another engine) above, a placed engine turns up: east and down come before it. */
	@GameTest
	public void engineTurnsUpToAReceiverAbove(GameTestHelper helper) {
		helper.setBlock(ENGINE.above(), ForestryEnergy.block(ForestryEngineKind.BIOGAS));
		helper.setBlock(ENGINE, ForestryEnergy.block(ForestryEngineKind.PEAT_FIRED));
		checkFacing(helper, ENGINE, Direction.UP);
		helper.succeed();
	}

	/**
	 * Receivers above and north: the placed engine faces up. A sneaking click with BuildCraft's
	 * wrench does nothing; a plain click turns it to the next receiver, north.
	 */
	@GameTest
	public void wrenchTurnsToNextReceiver(GameTestHelper helper) {
		helper.setBlock(ENGINE.above(), ForestryEnergy.block(ForestryEngineKind.BIOGAS));
		helper.setBlock(ENGINE.north(), ForestryEnergy.block(ForestryEngineKind.BIOGAS));
		helper.setBlock(ENGINE, ForestryEnergy.block(ForestryEngineKind.ELECTRICAL));
		checkFacing(helper, ENGINE, Direction.UP);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftItems.WRENCH));
		player.setShiftKeyDown(true);
		helper.useBlock(ENGINE, player);
		checkFacing(helper, ENGINE, Direction.UP);
		player.setShiftKeyDown(false);
		helper.useBlock(ENGINE, player);
		checkFacing(helper, ENGINE, Direction.NORTH);
		ForestryEngineBlockEntity engine = engineAt(helper, ENGINE);
		helper.runAfterDelay(1, () -> {
			check(helper, engine.rule().facing().name().equals(Direction.NORTH.name()), "the rule faces " + engine.rule().facing());
			helper.succeed();
		});
	}

	/**
	 * A powered engine holding energy, with another engine to its west (where it points), delivers
	 * a stroke: the receiver's store fills and turns into its energy.
	 */
	@GameTest(maxTicks = DELIVERY_TICKS)
	public void poweredEngineDeliversToTheReceiverInFront(GameTestHelper helper) {
		BlockPos receiverPos = ENGINE.west();
		helper.setBlock(receiverPos, ForestryEnergy.block(ForestryEngineKind.BIOGAS));
		helper.setBlock(ENGINE, ForestryEnergy.block(ForestryEngineKind.PEAT_FIRED));
		checkFacing(helper, ENGINE, Direction.WEST);
		ForestryEngineBlockEntity engine = engineAt(helper, ENGINE);
		engine.rule().setEnergy(1000);
		helper.setBlock(ENGINE.east(), Blocks.REDSTONE_BLOCK);
		ForestryEngineBlockEntity receiver = engineAt(helper, receiverPos);
		helper.succeedWhen(() -> {
			check(helper, receiver.rule().energy() > 0, "the receiver holds no energy");
			check(helper, engine.rule().energy() < 1000, "the engine still holds " + engine.rule().energy());
		});
	}

	private static ForestryEngineBlockEntity engineAt(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, ForestryEngineBlockEntity.class);
	}

	private static void checkFacing(GameTestHelper helper, BlockPos pos, Direction expected) {
		Direction facing = helper.getBlockState(pos).getValue(ForestryEngineBlock.FACING);
		check(helper, facing == expected, "the engine at " + pos + " faces " + facing + ", not " + expected);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
