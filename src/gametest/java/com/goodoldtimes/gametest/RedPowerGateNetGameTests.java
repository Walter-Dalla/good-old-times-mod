package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerGateGameTests.configure;
import static com.goodoldtimes.gametest.RedPowerGateGameTests.litIs;
import static com.goodoldtimes.gametest.RedPowerGateGameTests.place;
import static com.goodoldtimes.gametest.RedPowerGateGameTests.redAlloy;
import static com.goodoldtimes.gametest.RedPowerGateGameTests.source;
import static com.goodoldtimes.gametest.RedPowerMicroKit.host;
import static com.goodoldtimes.gametest.RedPowerMicroKit.part;
import static com.goodoldtimes.gametest.RedPowerWireKit.onStone;
import static com.goodoldtimes.gametest.RedPowerWireKit.strengthIs;
import static com.goodoldtimes.gametest.RedPowerWireKit.wireAt;

import java.util.List;
import java.util.stream.IntStream;

import com.goodoldtimes.redpower.GateCore;
import com.goodoldtimes.redpower.RedPowerClock;
import com.goodoldtimes.redpower.RedPowerGates;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.redpower.wiring.WireKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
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

	// ---- the light sensor ----

	/** Ticks for the sensor to look at the light again, however long ago it last did. */
	private static final int LOOK = 10;
	/** A corridor of one block closed on all sides, with the sensor at its west end. */
	private static final BlockPos SENSOR = new BlockPos(1, 3, 3);
	private static final int CORRIDOR_END = 6;

	private static void placeSensor(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(SENSOR.offset(-1, -1, -1), new BlockPos(CORRIDOR_END + 1, 4, 4))) {
			boolean inside = pos.getY() == SENSOR.getY() && pos.getZ() == SENSOR.getZ() && pos.getX() >= SENSOR.getX() && pos.getX() <= CORRIDOR_END;
			helper.setBlock(pos, inside ? Blocks.AIR : Blocks.STONE);
		}
		place(helper, SENSOR, RedPowerGates.LIGHT_SENSOR);
	}

	/** Waits for the light in the block of the sensor to be this, and for the sensor to look at it. */
	private static GameTestSequence lightSettles(GameTestHelper helper, GameTestSequence sequence, int light) {
		return sequence.thenWaitUntil(() -> helper.assertValueEqual(helper.getLevel().getRawBrightness(helper.absolutePos(SENSOR), 0), light, "the light at the sensor"))
				.thenIdle(LOOK);
	}

	/** One light, so many blocks from the sensor, which gives it this much. */
	private record Lamp(Block block, int distance, int light) {
	}

	/** It takes more than 0, 4, 8 and 12, by its configuration, and lights FRONT. */
	@GameTest(maxTicks = 600)
	public void theSensorLightsAboveItsThreshold(GameTestHelper helper) {
		placeSensor(helper);
		List<Lamp> lamps = List.of(new Lamp(Blocks.TORCH, 1, 13), new Lamp(Blocks.TORCH, 2, 12), new Lamp(Blocks.TORCH, 5, 9),
				new Lamp(Blocks.SOUL_TORCH, 2, 8), new Lamp(Blocks.REDSTONE_TORCH, 2, 5), new Lamp(Blocks.REDSTONE_TORCH, 3, 4),
				new Lamp(Blocks.REDSTONE_TORCH, 5, 2), new Lamp(Blocks.AIR, 1, 0));
		GameTestSequence sequence = helper.startSequence();
		for (Lamp lamp : lamps) {
			BlockPos at = SENSOR.east(lamp.distance());
			sequence.thenExecute(() -> helper.setBlock(at, lamp.block()));
			for (int config = 0; config < GateKind.LIGHT_SENSOR.configs(); config++) {
				int chosen = config;
				sequence.thenExecute(() -> configure(helper, SENSOR, chosen));
				lightSettles(helper, sequence, lamp.light()).thenExecute(() -> litIs(helper, SENSOR, lamp.light() > 4 * chosen ? FRONT : 0,
						"of the sensor in a light of " + lamp.light() + ", configuration " + chosen));
			}
			sequence.thenExecute(() -> helper.setBlock(at, Blocks.AIR));
		}
		sequence.thenSucceed();
	}

	@GameTest(maxTicks = 100)
	public void aStoneCoverBlindsTheSensor(GameTestHelper helper) {
		coverSensor(helper, "stone", 0);
	}

	@GameTest(maxTicks = 100)
	public void aGlassCoverDoesNot(GameTestHelper helper) {
		coverSensor(helper, "glass", FRONT);
	}

	private static void coverSensor(GameTestHelper helper, String material, int after) {
		placeSensor(helper);
		helper.setBlock(SENSOR.east(), Blocks.TORCH);
		lightSettles(helper, helper.startSequence(), 13)
				.thenExecute(() -> {
					litIs(helper, SENSOR, FRONT, "of the sensor beside a torch");
					helper.assertTrue(host(helper, SENSOR).add(1, part("cover_1", material)), "the cover was refused");
				})
				.thenExecuteAfter(LOOK, () -> litIs(helper, SENSOR, after, "of the sensor under a cover of " + material))
				.thenSucceed();
	}

	/** The sky counts with the night taken off: at noon it is above every threshold, at midnight only above the first. */
	@GameTest(maxTicks = 60)
	public void theSensorTellsTheNightFromTheDay(GameTestHelper helper) {
		GateCore sensor = place(helper, POS, RedPowerGates.LIGHT_SENSOR);
		ServerLevel level = helper.getLevel();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertValueEqual(level.getRawBrightness(helper.absolutePos(POS), 0), 15, "the light of the sky at the sensor"))
				.thenExecuteAfter(LOOK, () -> {
					float rain = level.getRainLevel(1);
					level.setRainLevel(0);
					try {
						RedPowerGateClockGameTests.withClock(level, clock -> {
							for (int config = 0; config < GateKind.LIGHT_SENSOR.configs(); config++) {
								configure(helper, POS, config);
								looksAt(sensor, level, clock, 6_000);
								litIs(helper, POS, FRONT, "at noon, configuration " + config);
								looksAt(sensor, level, clock, 18_000);
								litIs(helper, POS, config == 0 ? FRONT : 0, "at midnight, configuration " + config);
							}
						});
					} finally {
						level.setRainLevel(rain);
						refreshSky(level);
					}
				})
				.thenSucceed();
	}

	/** Moves the day on to a time, a jump that makes the next look of the sensor due, and lets it look. */
	private static void looksAt(GateCore sensor, ServerLevel level, Holder<WorldClock> clock, int time) {
		int day = 24_000;
		long now = RedPowerClock.dayTime(level);
		level.clockManager().addTicks(clock, day + (int) Math.floorMod(time - now, (long) day));
		RedPowerClock.observe(level.getServer());
		refreshSky(level);
		sensor.tick();
	}

	/** The level would work out the darkness of the sky only in its next tick. */
	private static void refreshSky(ServerLevel level) {
		level.environmentAttributes().invalidateTickCache();
		level.updateSkyBrightness();
	}
}
