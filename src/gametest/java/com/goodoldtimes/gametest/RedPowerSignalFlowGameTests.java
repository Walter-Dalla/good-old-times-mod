package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerGateGameTests.configure;
import static com.goodoldtimes.gametest.RedPowerGateGameTests.gate;
import static com.goodoldtimes.gametest.RedPowerGateGameTests.lit;
import static com.goodoldtimes.gametest.RedPowerGateGameTests.litIs;
import static com.goodoldtimes.gametest.RedPowerGateGameTests.source;
import static com.goodoldtimes.gametest.RedPowerMicroKit.host;
import static com.goodoldtimes.gametest.RedPowerMicroKit.player;
import static com.goodoldtimes.gametest.RedPowerWireKit.strengthIs;
import static com.goodoldtimes.gametest.RedPowerWireKit.wireAt;

import java.util.List;

import com.goodoldtimes.redpower.GateBlockEntity;
import com.goodoldtimes.redpower.RedPowerGates;
import com.goodoldtimes.redpower.RedPowerWires;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.wirelessredstone.FrequencyPayloads;
import com.goodoldtimes.wirelessredstone.WirelessPartItems;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;

/**
 * The wires, the logic gates and the wireless parts of RedPower played together, as a player builds them. Frequencies
 * 3900 to 3999.
 */
public class RedPowerSignalFlowGameTests {
	private static final int EAST = -90;
	private static final int WEST = 90;
	private static final int WHITE = 0;
	private static final int RED = 14;
	private static final int FULL = 255;
	private static final int DOWN = Direction.DOWN.get3DDataValue();
	/** The AND gate that reads RIGHT and LEFT alone. */
	private static final int WITHOUT_BACK = 2;
	/** Ticks from a change to the answer of a gate that has no delay to choose. */
	private static final int GATE_DELAY = 2;
	/** The delays of the repeater, in the order in which a click chooses them. */
	private static final int[] REPEATER_DELAYS = {2, 4, 6, 8, 16, 32, 64};
	/** The game's lamp goes on at once and waits this long to go dark. */
	private static final int LAMP_DELAY = 4;
	/** Ticks for whatever a gate still has pending to run. */
	private static final int SETTLE = 10;

	static {
		RedPowerMicroKit.register();
		RedPowerWireKit.register();
		RedPowerHostKit.register();
		WirelessTestKit.register();
	}

	// ---- the line ----

	/** The lever, on the floor below that of the gates. */
	private static final BlockPos LEVER = new BlockPos(2, 2, 1);
	/** On the west side of the block of {@link #OVER_THE_EDGE}, which lies on its top. */
	private static final BlockPos UP_THE_SIDE = new BlockPos(2, 2, 2);
	private static final BlockPos OVER_THE_EDGE = new BlockPos(3, 3, 2);
	private static final BlockPos AND = new BlockPos(3, 3, 3);
	private static final BlockPos NOT = new BlockPos(2, 3, 4);
	private static final BlockPos AFTER_NOT = new BlockPos(3, 3, 4);
	private static final BlockPos WHITE_IN = new BlockPos(4, 3, 3);
	private static final BlockPos CABLE = new BlockPos(5, 3, 3);
	private static final BlockPos RED_ASIDE = new BlockPos(5, 3, 4);
	private static final BlockPos WHITE_OUT = new BlockPos(6, 3, 3);
	private static final BlockPos TRANSMITTER = new BlockPos(7, 3, 3);
	/** 40 blocks above the rest. */
	private static final BlockPos RECEIVER = new BlockPos(2, 43, 3);
	private static final BlockPos REPEATER = RECEIVER.east();
	private static final BlockPos LAMP = REPEATER.east();

	/**
	 * Builds the whole line with the items, by a player who looks east but for the receiver.
	 *
	 * @param choice of the delay of the repeater
	 * @return the ticks from the lever to the end of the line, by the gates placed
	 */
	private static int line(GameTestHelper helper, int frequency, int choice) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		helper.setBlock(LEVER.below(), Blocks.STONE);
		helper.setBlock(LEVER, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
		onFloor(helper, player, RedPowerWires.RED_ALLOY_WIRE, OVER_THE_EDGE, EAST);
		use(helper, player, RedPowerWires.RED_ALLOY_WIRE, UP_THE_SIDE.east(), Direction.WEST, EAST);
		onFloor(helper, player, RedPowerGates.NOT_GATE, NOT, EAST);
		onFloor(helper, player, RedPowerWires.RED_ALLOY_WIRE, AFTER_NOT, EAST);
		onFloor(helper, player, RedPowerGates.REDPOWER_AND_GATE, AND, EAST);
		configure(helper, AND, WITHOUT_BACK);
		onFloor(helper, player, RedPowerWires.DYE_INSULATED_WIRE.get(WHITE), WHITE_IN, EAST);
		onFloor(helper, player, RedPowerWires.BUNDLED_CABLE, CABLE, EAST);
		onFloor(helper, player, RedPowerWires.DYE_INSULATED_WIRE.get(RED), RED_ASIDE, EAST);
		onFloor(helper, player, RedPowerWires.DYE_INSULATED_WIRE.get(WHITE), WHITE_OUT, EAST);
		onFloor(helper, player, WirelessPartItems.WIRELESS_TRANSMITTER, TRANSMITTER, EAST);
		onFloor(helper, player, WirelessPartItems.WIRELESS_RECEIVER, RECEIVER, WEST);
		for (BlockPos part : List.of(TRANSMITTER, RECEIVER)) {
			((FrequencyPayloads.Tunable) host(helper, part)).tune(frequency);
		}
		onFloor(helper, player, RedPowerGates.REDPOWER_REPEATER, REPEATER, EAST);
		for (int click = 0; click < choice; click++) {
			RedPowerMicroKit.click(helper, player, REPEATER, Direction.UP, new Vec3(0.5, 2 / 16.0, 0.5));
		}
		helper.setBlock(LAMP, Blocks.REDSTONE_LAMP);
		return delay(helper, AND) + delay(helper, REPEATER);
	}

	/** The ticks a gate takes to answer. */
	private static int delay(GameTestHelper helper, BlockPos pos) {
		return gate(helper, pos).gateKind() == GateKind.REPEATER ? REPEATER_DELAYS[gate(helper, pos).state().config()] : GATE_DELAY;
	}

	/** Puts what an item places on a floor of stone. */
	private static void onFloor(GameTestHelper helper, ServerPlayer player, Item item, BlockPos pos, float yaw) {
		helper.setBlock(pos.below(), Blocks.STONE);
		use(helper, player, item, pos.below(), Direction.UP, yaw);
	}

	/** Uses an item on the middle of a side of a block. */
	private static void use(GameTestHelper helper, ServerPlayer player, Item item, BlockPos clicked, Direction side, float yaw) {
		player.setYRot(yaw);
		player.setXRot(0);
		Vec3 at = new Vec3(0.5, 0.5, 0.5).add(side.getUnitVec3().scale(0.5));
		helper.assertTrue(RedPowerMicroKit.click(helper, player, new ItemStack(item), clicked, side, at).isEmpty(), item + " was not used on " + clicked);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
	}

	/** Every wire of the line that follows the lever. */
	private static void wiresAre(GameTestHelper helper, boolean beforeTheGate, boolean afterTheGate, String when) {
		for (BlockPos pos : List.of(UP_THE_SIDE, OVER_THE_EDGE)) {
			helper.assertValueEqual(wireAt(helper, pos).strength(0, 0) > 0, beforeTheGate, "the wire at " + pos + " is lit " + when);
		}
		for (BlockPos pos : List.of(WHITE_IN, CABLE, WHITE_OUT)) {
			helper.assertValueEqual(wireAt(helper, pos).strength(0, 1 + WHITE) > 0, afterTheGate, "white at " + pos + " is lit " + when);
		}
		strengthIs(helper, RED_ASIDE, 0, 0);
		strengthIs(helper, CABLE, 1 + RED, 0);
	}

	private static void lampIs(GameTestHelper helper, boolean on, String when) {
		helper.assertValueEqual(helper.getBlockState(LAMP).getValue(RedstoneLampBlock.LIT), on, "the lamp is lit " + when);
	}

	@GameTest(maxTicks = 100)
	public void aLeverReachesALampThroughEveryPiece(GameTestHelper helper) {
		int choice = 1;
		int delay = line(helper, 3900, choice);
		helper.assertValueEqual(delay, 6, "the ticks of the AND gate and of the repeater");
		GameTestSequence sequence = helper.startSequence().thenIdle(SETTLE);
		for (boolean on : new boolean[] {true, false}) {
			String lever = "after the lever went " + (on ? "on" : "off");
			sequence.thenExecute(() -> {
				wiresAre(helper, !on, !on, "before the lever moved");
				strengthIs(helper, AFTER_NOT, 0, FULL);
				lampIs(helper, !on, "before the lever moved");
				helper.pullLever(LEVER);
			});
			for (int tick = 0; tick <= delay + LAMP_DELAY; tick++) {
				int now = tick;
				String when = now + " ticks " + lever;
				sequence.thenExecuteAfter(tick == 0 ? 0 : 1, () -> {
					wiresAre(helper, on, now < GATE_DELAY ? !on : on, when);
					litIs(helper, REPEATER, now < delay == on ? 0 : FaceFrame.FRONT, when);
					lampIs(helper, on ? now >= delay : now < delay + LAMP_DELAY, when);
				});
			}
			sequence.thenIdle(SETTLE);
		}
		sequence.thenSucceed();
	}

	// ---- a clock and a number ----

	@GameTest(maxTicks = 100)
	public void aTimerDrivesACounterThroughAWire(GameTestHelper helper) {
		BlockPos timer = new BlockPos(1, 3, 6);
		BlockPos holds = timer.west();
		BlockPos counter = new BlockPos(7, 3, 5);
		BlockPos last = counter.south();
		int maximum = 5;
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		source(helper, holds, true);
		onFloor(helper, player, RedPowerGates.REDPOWER_TIMER, timer, EAST);
		for (int step = 1; step <= 6; step++) {
			onFloor(helper, player, RedPowerWires.RED_ALLOY_WIRE, timer.east(step), EAST);
		}
		onFloor(helper, player, RedPowerGates.REDPOWER_COUNTER, counter, EAST);
		((GateBlockEntity) host(helper, timer)).settings(new int[] {4});
		((GateBlockEntity) host(helper, counter)).settings(new int[] {maximum, 1, 1});
		int[] beats = {0};
		boolean[] wasLit = {false};
		int[] fifth = {-1};
		int[] full = {-1};
		GameTestSequence sequence = helper.startSequence().thenIdle(SETTLE).thenExecute(() -> {
			strengthIs(helper, last, 0, 0);
			litIs(helper, counter, FaceFrame.BACK, "of a counter at zero");
			source(helper, holds, false);
		});
		for (int tick = 1; tick <= 4 * (maximum + 2); tick++) {
			int now = tick;
			sequence.thenExecuteAfter(1, () -> {
				boolean isLit = wireAt(helper, last).strength(0, 0) > 0;
				if (isLit && !wasLit[0] && ++beats[0] == maximum) {
					fifth[0] = now;
				}
				wasLit[0] = isLit;
				if (full[0] < 0 && (lit(helper, counter) & FaceFrame.FRONT) != 0) {
					full[0] = now;
					helper.assertValueEqual(beats[0], maximum, "the beats when the counter lit its front");
				}
			});
		}
		sequence.thenExecute(() -> {
			helper.assertTrue(fifth[0] > 0, "the timer beat " + beats[0] + " times");
			helper.assertValueEqual(full[0], fifth[0] + GATE_DELAY, "the tick at which the counter lit its front");
			litIs(helper, counter, FaceFrame.FRONT, "of a counter that goes on being told to add");
		}).thenSucceed();
	}
}
