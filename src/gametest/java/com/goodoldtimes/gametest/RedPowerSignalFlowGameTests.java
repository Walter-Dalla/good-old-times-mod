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

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.goodoldtimes.redpower.GateBlockEntity;
import com.goodoldtimes.redpower.GateCore;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.RedPowerClock;
import com.goodoldtimes.redpower.RedPowerGates;
import com.goodoldtimes.redpower.RedPowerLogic;
import com.goodoldtimes.redpower.RedPowerWires;
import com.goodoldtimes.redpower.WireCore;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.redpower.logic.GateState;
import com.goodoldtimes.redpower.wiring.SignalEngine;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.goodoldtimes.wirelessredstone.FrequencyPayloads;
import com.goodoldtimes.wirelessredstone.JamServer;
import com.goodoldtimes.wirelessredstone.WirelessPartCore;
import com.goodoldtimes.wirelessredstone.WirelessPartItems;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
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

	// ---- a crowd ----

	private static final int LINES = 32;
	private static final int WIRES = 30;
	private static final int LINE_STEP = 3;
	/** Over the roof that the game puts on a structure. */
	private static final int LOWEST_LINE = 10;
	private static final int BEAT = 4;
	private static final int CROWD_TICKS = 200;
	/** The beats whose work is counted. */
	private static final int COUNTED_BEATS = 10;

	/** From the timer of a line, which looks east, to its lamp: four rows with one free between them. */
	private static List<BlockPos> winding(int line) {
		int y = LOWEST_LINE + LINE_STEP * line;
		List<BlockPos> path = new ArrayList<>();
		for (int row = 0; row < 4; row++) {
			for (int step = 0; step < 8; step++) {
				path.add(new BlockPos(row % 2 == 0 ? step : 7 - step, y, 1 + 2 * row));
			}
			path.add(new BlockPos(row % 2 == 0 ? 7 : 0, y, 2 + 2 * row));
		}
		return path.subList(0, 1 + WIRES + 1);
	}

	/** What holds the timer of a line, beside it and beside nothing else. */
	private static BlockPos holder(int line) {
		return winding(line).getFirst().north();
	}

	/**
	 * Each timer drives a line of its own, that ends in a lamp. The beats are counted on the last wire: the game's lamp waits
	 * 4 ticks before it goes dark, and by then a timer of 4 has lit it again, so it stays lit. A beat works out the network of
	 * its line twice, when it goes on and when it goes off.
	 */
	@GameTest(maxTicks = 500)
	public void aCrowdOfGatesAndWiresSettles(GameTestHelper helper) {
		for (int line = 0; line < LINES; line++) {
			List<BlockPos> path = winding(line);
			source(helper, holder(line), true);
			helper.setBlock(path.getFirst().below(), Blocks.STONE);
			helper.assertTrue(MicroHostSwap.place(helper.getLevel(), helper.absolutePos(path.getFirst()), RedPowerLogic.GATE_BLOCK,
					GateCore.of(GateKind.TIMER, DOWN, 0)), "the timer was refused");
			((GateBlockEntity) host(helper, path.getFirst())).settings(new int[] {BEAT});
			path.subList(1, 1 + WIRES).forEach(pos -> RedPowerGateGameTests.redAlloy(helper, pos));
			helper.setBlock(path.getLast(), Blocks.REDSTONE_LAMP);
		}
		WirelessTestKit.afterTest(helper, () -> {
			for (int line = 0; line < LINES; line++) {
				helper.setBlock(winding(line).getFirst(), Blocks.AIR);
			}
		});
		List<List<Integer>> rises = new ArrayList<>();
		boolean[] wasLit = new boolean[LINES];
		GameTestSequence sequence = helper.startSequence().thenIdle(SETTLE).thenExecute(() -> {
			for (int line = 0; line < LINES; line++) {
				strengthIs(helper, winding(line).get(WIRES), 0, 0);
				rises.add(new ArrayList<>());
				source(helper, holder(line), false);
			}
		});
		for (int tick = 1; tick <= CROWD_TICKS; tick++) {
			int now = tick;
			sequence.thenExecuteAfter(1, () -> {
				for (int line = 0; line < LINES; line++) {
					boolean isLit = wireAt(helper, winding(line).get(WIRES)).strength(0, 0) > 0;
					if (isLit && !wasLit[line]) {
						rises.get(line).add(now);
					}
					wasLit[line] = isLit;
					helper.assertBlockProperty(winding(line).getLast(), RedstoneLampBlock.LIT, now >= GATE_DELAY);
				}
			});
		}
		sequence.thenExecute(() -> {
			List<Integer> expected = IntStream.rangeClosed(1, CROWD_TICKS).filter(tick -> tick % BEAT == GATE_DELAY).boxed().toList();
			for (int line = 0; line < LINES; line++) {
				helper.assertValueEqual(rises.get(line), expected, "the ticks at which line " + line + " rose");
			}
			helper.assertValueEqual(networksOfBeats(helper), 2L * LINES * COUNTED_BEATS, "the networks worked out in " + COUNTED_BEATS + " beats of the lines");
		}).thenSucceed();
	}

	/**
	 * The networks the engine works out while the lines beat, all in this tick of the server: the clock of the gates is moved
	 * by hand, a tick at a time, and only these timers tick, so nothing of the tests beside is counted.
	 */
	private static long networksOfBeats(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		long before = SignalEngine.floods();
		RedPowerGateClockGameTests.withClock(level, clock -> {
			for (int tick = 0; tick < COUNTED_BEATS * BEAT; tick++) {
				level.clockManager().addTicks(clock, 1);
				RedPowerClock.observe(level.getServer());
				for (int line = 0; line < LINES; line++) {
					gate(helper, winding(line).getFirst()).tick();
				}
			}
		});
		return SignalEngine.floods() - before;
	}

	private static final int FLOOR = 24;
	/** Where the floor stands, far from every structure. */
	private static final int FAR_FLOOR = 78_000;
	/** The first lever and the way to the next, on both sides: 4 x 4 of them. */
	private static final int FIRST_LEVER = 2;
	private static final int LEVER_STEP = 6;

	/** Each lever hangs under a stone of the floor and lights the wire that lies on it. */
	@GameTest
	public void aFloorOfWiresWithSixteenSourcesToggling(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos corner = helper.absolutePos(BlockPos.ZERO).offset(0, 3, FAR_FLOOR);
		WireCore[][] floor = new WireCore[FLOOR][FLOOR];
		for (int x = 0; x < FLOOR; x++) {
			for (int z = 0; z < FLOOR; z++) {
				floor[x][z] = RedPowerWireKit.onStone(level, corner.offset(x, 0, z), WireKind.RED_ALLOY, RedPowerWireKit.NO_COLOUR);
			}
		}
		List<BlockPos> levers = new ArrayList<>();
		for (int x = FIRST_LEVER; x < FLOOR; x += LEVER_STEP) {
			for (int z = FIRST_LEVER; z < FLOOR; z += LEVER_STEP) {
				levers.add(new BlockPos(x, -2, z));
				level.setBlockAndUpdate(corner.offset(x, -2, z), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.CEILING));
			}
		}
		helper.assertValueEqual(levers.size(), 16, "levers");
		List<BlockPos> lit = new ArrayList<>();
		for (boolean on : new boolean[] {true, false}) {
			for (BlockPos lever : levers) {
				BlockPos at = corner.offset(lever);
				long floods = SignalEngine.floods();
				((LeverBlock) Blocks.LEVER).pull(level.getBlockState(at), level, at, null);
				helper.assertValueEqual(SignalEngine.floods() - floods, 1L, "the networks worked out for one lever");
				if (on) {
					lit.add(lever);
				} else {
					lit.remove(lever);
				}
				for (int x = 0; x < FLOOR; x++) {
					for (int z = 0; z < FLOOR; z++) {
						int here = x;
						int there = z;
						int expected = lit.stream().mapToInt(source -> FULL - Math.abs(source.getX() - here) - Math.abs(source.getZ() - there)).max().orElse(0);
						helper.assertValueEqual(floor[x][z].strength(0, 0), expected, "the wire at " + x + ", " + z + " with the levers " + lit);
					}
				}
			}
		}
		helper.succeed();
	}

	// ---- save and load in the middle ----

	private static final List<BlockPos> LINE_WIRES = List.of(UP_THE_SIDE, OVER_THE_EDGE, AFTER_NOT, WHITE_IN, CABLE, RED_ASIDE, WHITE_OUT);
	private static final List<BlockPos> LINE_PARTS = List.of(NOT, AND, TRANSMITTER, RECEIVER, REPEATER);
	private static final int RELOAD_AT = 30;
	private static final int LONG_JAM = 1000;

	/** The strength of every wire of the line, on every channel it may have. */
	private static List<Integer> strengths(GameTestHelper helper) {
		return LINE_WIRES.stream().flatMap(pos -> IntStream.rangeClosed(0, 16).mapToObj(channel -> wireAt(helper, pos).strength(0, channel))).toList();
	}

	/** Pulls the lever twice: the second time all is saved and loaded while the repeater waits. */
	@GameTest(maxTicks = 400)
	public void theWholeLineSurvivesSaveAndLoadInTheMiddle(GameTestHelper helper) {
		int frequency = 3901;
		int choice = 6;
		int delay = line(helper, frequency, choice);
		helper.assertValueEqual(delay, 66, "the ticks of the AND gate and of the repeater");
		BlockPos receiver = helper.absolutePos(RECEIVER);
		int[] rose = {-1, -1};
		GameTestSequence sequence = helper.startSequence().thenIdle(SETTLE);
		for (int run = 0; run < rose.length; run++) {
			int now = run;
			sequence.thenExecute(() -> {
				lampIs(helper, false, "before the lever went on, run " + now);
				helper.pullLever(LEVER);
			});
			for (int tick = 1; tick <= delay + SETTLE; tick++) {
				int passed = tick;
				sequence.thenExecuteAfter(1, () -> {
					if (rose[now] < 0 && helper.getBlockState(LAMP).getValue(RedstoneLampBlock.LIT)) {
						rose[now] = passed;
					}
					if (now == 1 && passed == RELOAD_AT) {
						JamServer.jamNode(helper.getLevel(), receiver, LONG_JAM);
						litIs(helper, REPEATER, 0, "while it waits");
						helper.assertValueEqual(receiverView(helper).jammed(), true, "the receiver is jammed");
						List<Integer> before = strengths(helper);
						Stream.concat(LINE_WIRES.stream(), LINE_PARTS.stream()).forEach(pos -> RedPowerHostKit.unloadAndLoad(helper, pos));
						helper.assertValueEqual(strengths(helper), before, "the strengths right after the load");
						WirelessTestKit.frequencyIs(helper, frequency, true);
					}
					if (now == 1 && passed == RELOAD_AT + 2) {
						wiresAre(helper, true, true, "after the load");
						strengthIs(helper, AFTER_NOT, 0, FULL);
						WirelessTestKit.frequencyIs(helper, frequency, true);
						helper.assertFalse(JamServer.isJammed(helper.getLevel(), receiver), "the jam outlived the load");
						helper.assertFalse(receiverView(helper).jammed(), "the receiver is jammed after the load");
						helper.assertTrue(receiverView(helper).on(), "the receiver is dark after the load");
					}
				});
			}
			sequence.thenExecute(() -> helper.pullLever(LEVER)).thenIdle(delay + LAMP_DELAY + SETTLE);
		}
		sequence.thenExecute(() -> {
			helper.assertValueEqual(rose[0], delay, "the tick at which the lamp rose with no load");
			helper.assertValueEqual(rose[1], rose[0], "the tick at which the lamp rose with a load in the middle");
			wiresAre(helper, false, false, "after the lever went off");
			lampIs(helper, false, "after the lever went off");
		}).thenSucceed();
	}

	private static WirelessPartCore.View receiverView(GameTestHelper helper) {
		return (WirelessPartCore.View) host(helper, RECEIVER).core().renderData();
	}

	/** It lights LEFT for its interval and then FRONT for two ticks, each with a wire; loaded once in each step. */
	@GameTest(maxTicks = 100)
	public void aStateCellMidRunSurvivesSaveAndLoad(GameTestHelper helper) {
		BlockPos cell = new BlockPos(3, 3, 3);
		int interval = 40;
		int pulse = 2;
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		onFloor(helper, player, RedPowerGates.STATE_CELL, cell, EAST);
		onFloor(helper, player, RedPowerWires.RED_ALLOY_WIRE, cell.north(), EAST);
		onFloor(helper, player, RedPowerWires.RED_ALLOY_WIRE, cell.east(), EAST);
		((GateBlockEntity) host(helper, cell)).settings(new int[] {interval});
		GameTestSequence sequence = helper.startSequence().thenIdle(SETTLE).thenExecute(() -> source(helper, cell.west(), true));
		for (int tick = 1; tick <= pulse + interval + pulse + SETTLE; tick++) {
			int now = tick;
			sequence.thenExecuteAfter(1, () -> {
				if (now == 1) {
					source(helper, cell.west(), false);
				}
				int side = now < pulse || now >= pulse + interval + pulse ? 0 : now < pulse + interval ? FaceFrame.LEFT : FaceFrame.FRONT;
				if (now == 1 || now == RELOAD_AT || now == pulse + interval) {
					GateState before = gate(helper, cell).state();
					List.of(cell, cell.north(), cell.east()).forEach(pos -> RedPowerHostKit.unloadAndLoad(helper, pos));
					helper.assertValueEqual(gate(helper, cell).state(), before, "the state after the load");
				}
				litIs(helper, cell, side, now + " ticks after the start");
				strengthIs(helper, cell.north(), 0, side == FaceFrame.LEFT ? FULL : 0);
				strengthIs(helper, cell.east(), 0, side == FaceFrame.FRONT ? FULL : 0);
			});
		}
		sequence.thenSucceed();
	}

	// ---- loops ----

	/** A ring on the floor: dust, a place, two of dust, a place, and a wire of ours. */
	private static final BlockPos NEAR_DUST = new BlockPos(2, 3, 3);
	private static final BlockPos THERE = NEAR_DUST.east();
	private static final BlockPos FAR_DUST = THERE.east();
	private static final BlockPos TURN_DUST = FAR_DUST.south();
	private static final BlockPos BACK = TURN_DUST.west();
	private static final BlockPos RING_WIRE = BACK.west();

	private static void ring(GameTestHelper helper, BlockState there, BlockState back) {
		List<BlockPos> all = List.of(NEAR_DUST, THERE, FAR_DUST, TURN_DUST, BACK, RING_WIRE);
		all.forEach(pos -> helper.setBlock(pos, Blocks.AIR));
		all.forEach(pos -> helper.setBlock(pos.below(), Blocks.STONE));
		RedPowerGateGameTests.redAlloy(helper, RING_WIRE);
		for (BlockPos pos : List.of(THERE, BACK)) {
			BlockState state = pos.equals(THERE) ? there : back;
			if (state.isAir()) {
				RedPowerGateGameTests.redAlloy(helper, pos);
			} else {
				helper.setBlock(pos, state);
			}
		}
		for (BlockPos pos : List.of(NEAR_DUST, FAR_DUST, TURN_DUST)) {
			helper.setBlock(pos, Blocks.REDSTONE_WIRE);
			// Dust turns to what is beside it when a block above it changes, not when it is set.
			helper.setBlock(pos.above(), Blocks.GLASS);
			helper.setBlock(pos.above(), Blocks.AIR);
		}
	}

	private static void ringIs(GameTestHelper helper, boolean lit, String when) {
		for (BlockPos pos : List.of(NEAR_DUST, FAR_DUST, TURN_DUST)) {
			helper.assertValueEqual(helper.getBlockState(pos).getValue(RedstoneWireBlock.POWER) > 0, lit, "the dust at " + pos + " is lit " + when);
		}
		helper.assertValueEqual(wireAt(helper, RING_WIRE).strength(0, 0), lit ? FULL : 0, "the wire " + when);
	}

	/** Two repeaters of the game that feed each other, one of the ways through our wire: the pulse stays, as with dust alone. */
	@GameTest(maxTicks = 100)
	public void aLatchOfRepeatersWithAWireStaysLit(GameTestHelper helper) {
		BlockState repeater = Blocks.REPEATER.defaultBlockState();
		// It faces what it reads.
		ring(helper, repeater.setValue(DiodeBlock.FACING, Direction.WEST), repeater.setValue(DiodeBlock.FACING, Direction.EAST));
		helper.startSequence()
				.thenExecuteAfter(SETTLE, () -> {
					ringIs(helper, false, "before the pulse");
					source(helper, FAR_DUST.east(), true);
				})
				.thenExecuteAfter(SETTLE, () -> source(helper, FAR_DUST.east(), false))
				.thenExecuteFor(50, () -> ringIs(helper, true, "after the pulse"))
				.thenExecute(() -> helper.setBlock(BACK, Blocks.AIR))
				.thenExecuteAfter(SETTLE, () -> ringIs(helper, false, "once a repeater is gone"))
				.thenSucceed();
	}

	/** The same ring with wires for repeaters, lit through its dust and then through a wire. */
	@GameTest(maxTicks = 60)
	public void aLoopOfWiresAndDustGoesDark(GameTestHelper helper) {
		BlockState wire = Blocks.AIR.defaultBlockState();
		GameTestSequence sequence = helper.startSequence();
		for (BlockPos source : List.of(FAR_DUST.east(), THERE.north())) {
			sequence.thenExecute(() -> {
				ring(helper, wire, wire);
				source(helper, source, true);
			}).thenExecuteAfter(SETTLE, () -> {
				helper.assertTrue(wireAt(helper, THERE).strength(0, 0) > 0, "the wire beside the source is dark, " + source);
				source(helper, source, false);
			}).thenExecuteAfter(SETTLE, () -> {
				ringIs(helper, false, "once the source at " + source + " is gone");
				strengthIs(helper, THERE, 0, 0);
				strengthIs(helper, BACK, 0, 0);
			});
		}
		sequence.thenSucceed();
	}
}
