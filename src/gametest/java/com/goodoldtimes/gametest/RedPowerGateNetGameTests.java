package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerGateGameTests.litIs;
import static com.goodoldtimes.gametest.RedPowerGateGameTests.place;
import static com.goodoldtimes.gametest.RedPowerGateGameTests.redAlloy;
import static com.goodoldtimes.gametest.RedPowerGateGameTests.source;
import static com.goodoldtimes.gametest.RedPowerWireKit.onStone;
import static com.goodoldtimes.gametest.RedPowerWireKit.strengthIs;
import static com.goodoldtimes.gametest.RedPowerWireKit.wireAt;

import java.util.List;
import java.util.stream.IntStream;

import com.goodoldtimes.redpower.RedPowerGates;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.wiring.WireKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/**
 * The logic gates of RedPower that are part of a network of wires, the array cells and the bus transceiver, and the
 * light sensor.
 */
public class RedPowerGateNetGameTests {
	private static final int RIGHT = FaceFrame.RIGHT;
	private static final int BACK = FaceFrame.BACK;
	private static final int LEFT = FaceFrame.LEFT;
	private static final int FRONT = FaceFrame.FRONT;

	/** Every gate here looks east: FRONT is east, RIGHT south, BACK west and LEFT north. */
	private static final BlockPos POS = new BlockPos(3, 3, 3);
	private static final int CHANNELS = 16;
	/** Ticks from a change to the answer of a cell or of the transceiver. */
	private static final int DELAY = 2;
	/** Ticks for whatever a gate still has pending to run. */
	private static final int SETTLE = 6;

	static {
		RedPowerMicroKit.register();
		RedPowerWireKit.register();
	}

	// ---- the array cells ----

	@GameTest
	public void twoLinesCrossInANullCellWithoutMixing(GameTestHelper helper) {
		place(helper, POS, RedPowerGates.NULL_CELL);
		for (BlockPos wire : List.of(POS.west(), POS.east(), POS.north(), POS.south())) {
			redAlloy(helper, wire);
		}
		source(helper, POS.west(2), true);
		linesAre(helper, 255, 0);
		source(helper, POS.south(2), true);
		linesAre(helper, 255, 255);
		source(helper, POS.west(2), false);
		linesAre(helper, 0, 255);
		source(helper, POS.south(2), false);
		linesAre(helper, 0, 0);
		helper.succeed();
	}

	/** The strength of the first wire of the line from west to east and of the one from south to north: it falls by one in each block. */
	private static void linesAre(GameTestHelper helper, int fromTheWest, int fromTheSouth) {
		strengthIs(helper, POS.west(), 0, fromTheWest);
		strengthIs(helper, POS.east(), 0, Math.max(0, fromTheWest - 2));
		strengthIs(helper, POS.south(), 0, fromTheSouth);
		strengthIs(helper, POS.north(), 0, Math.max(0, fromTheSouth - 2));
		litIs(helper, POS, (fromTheWest > 0 ? FRONT | BACK : 0) | (fromTheSouth > 0 ? RIGHT | LEFT : 0), "of the cell");
	}

	@GameTest(maxTicks = 60)
	public void anInvertCellFeedsTheCrossingLineWhenItsOwnIsDark(GameTestHelper helper) {
		cellAnswers(helper, RedPowerGates.INVERT_CELL, true);
	}

	@GameTest(maxTicks = 60)
	public void aNonInvertCellFeedsTheCrossingLineWhenItsOwnIsLit(GameTestHelper helper) {
		cellAnswers(helper, RedPowerGates.NON_INVERT_CELL, false);
	}

	private static void cellAnswers(GameTestHelper helper, Item cell, boolean fedWhenDark) {
		place(helper, POS, cell);
		for (BlockPos wire : List.of(POS.west(), POS.north(), POS.south())) {
			redAlloy(helper, wire);
		}
		GameTestSequence sequence = helper.startSequence()
				.thenExecuteAfter(DELAY - 1, () -> crossingIs(helper, false, "one tick after it was placed"))
				.thenExecuteAfter(1, () -> crossingIs(helper, fedWhenDark, "two ticks after it was placed"));
		for (boolean on : new boolean[] {true, false, true}) {
			boolean before = on == fedWhenDark;
			sequence.thenExecuteAfter(SETTLE, () -> {
						source(helper, POS.west(2), on);
						strengthIs(helper, POS.west(), 0, on ? 255 : 0);
					})
					.thenExecuteAfter(DELAY - 1, () -> crossingIs(helper, before, "one tick after its own line turned " + (on ? "on" : "off")))
					.thenExecuteAfter(1, () -> crossingIs(helper, !before, "two ticks after its own line turned " + (on ? "on" : "off")));
		}
		sequence.thenSucceed();
	}

	private static void crossingIs(GameTestHelper helper, boolean lit, String when) {
		for (BlockPos wire : List.of(POS.north(), POS.south())) {
			helper.assertValueEqual(wireAt(helper, wire).strength(0, 0) > 0, lit, "the crossing line at " + wire + ", " + when);
		}
	}

	/** One line through eight cells, and a wire of its own colour on each of the eight lines that cross it. */
	@GameTest(maxTicks = 60)
	public void aRowOfInvertCellsIsARowOfNotGates(GameTestHelper helper) {
		List<BlockPos> cells = IntStream.range(0, 8).mapToObj(x -> new BlockPos(x, 3, 3)).toList();
		BlockPos source = cells.getFirst().west();
		helper.runBeforeTestEnd(() -> source(helper, source, false));
		for (int cell = 0; cell < cells.size(); cell++) {
			place(helper, cells.get(cell), RedPowerGates.INVERT_CELL);
			onStone(helper, cells.get(cell).south(), WireKind.INSULATED, cell);
		}
		GameTestSequence sequence = helper.startSequence();
		for (boolean on : new boolean[] {false, true, false}) {
			sequence.thenExecute(() -> source(helper, source, on)).thenExecuteAfter(DELAY, () -> {
				for (BlockPos cell : cells) {
					litIs(helper, cell, on ? FRONT | BACK : RIGHT | LEFT, "of the cell " + cell + " with the row " + (on ? "lit" : "dark"));
					helper.assertValueEqual(wireAt(helper, cell.south()).strength(0, 0) > 0, !on, "the line across " + cell + " with the row " + (on ? "lit" : "dark"));
				}
			}).thenIdle(SETTLE);
		}
		sequence.thenSucceed();
	}

	/** What stands on a cell stands at three quarters of the block. */
	@GameTest
	public void anArrayCellCollidesUpToTwelveSixteenths(GameTestHelper helper) {
		double top = 12 / 16.0;
		double hair = 0.01;
		for (Item cell : List.of(RedPowerGates.NULL_CELL, RedPowerGates.INVERT_CELL, RedPowerGates.NON_INVERT_CELL)) {
			place(helper, POS, cell);
			AABB block = new AABB(helper.absolutePos(POS)).deflate(hair);
			AABB above = block.setMinY(helper.absolutePos(POS).getY() + top + hair);
			helper.assertTrue(helper.getLevel().noCollision(above), cell + " stops what is above 12 sixteenths");
			helper.assertFalse(helper.getLevel().noCollision(above.move(0, -2 * hair, 0)), cell + " lets through what is under 12 sixteenths");
			helper.setBlock(POS, Blocks.AIR);
		}
		helper.succeed();
	}

	// ---- the bus transceiver ----

	/** The transceiver with a cable at BACK and another at FRONT; what is lit beside it opens the ways. */
	private static void placeTransceiver(GameTestHelper helper, boolean right, boolean left) {
		place(helper, POS, RedPowerGates.BUS_TRANSCEIVER);
		onStone(helper, POS.west(), WireKind.CABLE, RedPowerWireKit.NO_COLOUR);
		onStone(helper, POS.east(), WireKind.CABLE, RedPowerWireKit.NO_COLOUR);
		source(helper, POS.south(), right);
		source(helper, POS.north(), left);
	}

	/** Puts a lit wire of a colour at the far end of one of the cables. */
	private static void feed(GameTestHelper helper, boolean fromTheBack, int colour) {
		source(helper, fromTheBack ? POS.west(3) : POS.east(3), true);
		onStone(helper, fromTheBack ? POS.west(2) : POS.east(2), WireKind.INSULATED, colour);
	}

	private static void stopFeeding(GameTestHelper helper) {
		helper.setBlock(POS.west(2), Blocks.AIR);
		helper.setBlock(POS.east(2), Blocks.AIR);
	}

	private static void cableIs(GameTestHelper helper, BlockPos cable, List<Integer> channels, String when) {
		helper.assertValueEqual(IntStream.rangeClosed(1, CHANNELS).filter(channel -> wireAt(helper, cable).strength(0, channel) > 0).boxed().toList(),
				channels, "the lit channels of the cable at " + cable + " " + when);
	}

	/** RIGHT lets through what is on BACK, and nothing the other way. */
	@GameTest(maxTicks = 500)
	public void theTransceiverPassesSixteenChannelsOneWay(GameTestHelper helper) {
		eachChannelAlone(helper, true, false);
	}

	@GameTest(maxTicks = 500)
	public void theTransceiverPassesNothingWithNoEnable(GameTestHelper helper) {
		eachChannelAlone(helper, false, false);
	}

	private static void eachChannelAlone(GameTestHelper helper, boolean right, boolean left) {
		placeTransceiver(helper, right, left);
		GameTestSequence sequence = helper.startSequence().thenIdle(SETTLE);
		for (int colour = 0; colour < CHANNELS; colour++) {
			int one = colour;
			List<Integer> channel = List.of(colour + 1);
			for (boolean fromTheBack : new boolean[] {true, false}) {
				BlockPos fed = fromTheBack ? POS.west() : POS.east();
				BlockPos other = fromTheBack ? POS.east() : POS.west();
				boolean passes = fromTheBack ? right : left;
				sequence.thenExecute(() -> feed(helper, fromTheBack, one)).thenExecuteAfter(SETTLE, () -> {
					cableIs(helper, fed, channel, "that is fed");
					cableIs(helper, other, passes ? channel : List.of(), "across the transceiver, fed on channel " + channel);
					stopFeeding(helper);
				}).thenExecuteAfter(SETTLE, () -> {
					cableIs(helper, fed, List.of(), "that was fed");
					cableIs(helper, other, List.of(), "across the transceiver, no longer fed");
				});
			}
		}
		sequence.thenSucceed();
	}

	/** Each cable feeds the other, so every channel that was once lit, on either side, stays until the ways close; as in the original. */
	@GameTest(maxTicks = 300)
	public void theTransceiverPassesSixteenChannelsBothWays(GameTestHelper helper) {
		placeTransceiver(helper, true, true);
		GameTestSequence sequence = helper.startSequence().thenIdle(SETTLE);
		for (int colour = 0; colour < CHANNELS; colour++) {
			int one = colour;
			List<Integer> channels = IntStream.rangeClosed(1, colour + 1).boxed().toList();
			sequence.thenExecute(() -> feed(helper, one % 2 == 0, one))
					.thenExecuteAfter(SETTLE, () -> stopFeeding(helper))
					.thenExecuteAfter(SETTLE, () -> {
						cableIs(helper, POS.west(), channels, "behind, with no source left");
						cableIs(helper, POS.east(), channels, "ahead, with no source left");
					});
		}
		sequence.thenExecute(() -> {
			source(helper, POS.south(), false);
			source(helper, POS.north(), false);
		}).thenExecuteAfter(SETTLE, () -> {
			cableIs(helper, POS.west(), List.of(), "behind, with both ways closed");
			cableIs(helper, POS.east(), List.of(), "ahead, with both ways closed");
		}).thenSucceed();
	}
}
