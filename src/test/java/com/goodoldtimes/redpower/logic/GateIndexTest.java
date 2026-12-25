package com.goodoldtimes.redpower.logic;

import static com.goodoldtimes.redpower.logic.FaceFrame.ALL;
import static com.goodoldtimes.redpower.logic.FaceFrame.BACK;
import static com.goodoldtimes.redpower.logic.FaceFrame.FRONT;
import static com.goodoldtimes.redpower.logic.FaceFrame.LEFT;
import static com.goodoldtimes.redpower.logic.FaceFrame.RIGHT;
import static com.goodoldtimes.redpower.logic.GateState.ACTIVE;
import static com.goodoldtimes.redpower.logic.GateState.DISABLED;
import static com.goodoldtimes.redpower.logic.GateState.POWERED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GateIndexTest {
	/** Read by {@code tools/extract/redpower-gate-index.py --check}. */
	private static final Path STATES = Path.of("build/gate-index.tsv");
	private static final int REPEATER_DELAYS = 9;
	/** The counter's number and maximum. */
	private static final int[][] COUNTS = {{0, 10}, {1, 10}, {10, 10}, {0, 1}, {1, 1}, {0, 0}};
	private static final Map<GateKind, GateState.Rule> RULES = new EnumMap<>(Map.of(
			GateKind.TIMER, ClockRules.TIMER, GateKind.SEQUENCER, ClockRules.SEQUENCER,
			GateKind.STATE_CELL, ClockRules.STATE_CELL, GateKind.RS_LATCH, new LatchRule(),
			GateKind.PULSE_FORMER, EdgeRules.PULSE_FORMER, GateKind.TOGGLE_LATCH, EdgeRules.TOGGLE_LATCH,
			GateKind.REPEATER, EdgeRules.REPEATER, GateKind.SYNCHRONIZER, EdgeRules.SYNCHRONISER,
			GateKind.RANDOMIZER, EdgeRules.RANDOMISER, GateKind.COUNTER, new CounterRule()));

	@Test
	void everyStateIsWrittenForTheScriptThatComparesItWithTheOriginal() throws IOException {
		List<String> lines = new ArrayList<>();
		for (GateKind kind : GateKind.values()) {
			for (GateState state : states(kind)) {
				int sheet = GateIndex.sheet(kind);
				int tile = sheet == GateIndex.NO_PLATE ? 0 : tile(kind, state);
				assertTrue(tile >= 0 && tile < 256, () -> kind + " " + state + ": " + tile);
				lines.add(kind.id() + "\t" + state.config() + "\t" + state.inputs() + "\t" + state.outputs() + "\t"
						+ state.flags() + "\t" + state.count() + "\t" + state.max() + "\t" + sheet + "\t" + tile + "\t" + lit(kind, state));
			}
		}
		Files.createDirectories(STATES.getParent());
		Files.write(STATES, lines);
	}

	@Test
	void theGatesShow446TilesAndNoTwoShareOne() {
		Set<Integer> taken = new HashSet<>();
		for (GateKind kind : GateKind.values()) {
			if (GateIndex.sheet(kind) == GateIndex.NO_PLATE) {
				continue;
			}
			Set<Integer> own = new HashSet<>();
			states(kind).forEach(state -> own.add(GateIndex.sheet(kind) << 8 | tile(kind, state)));
			for (int tile : own) {
				assertTrue(taken.add(tile), () -> kind + " shows " + tile + ", which is another's");
			}
		}
		assertEquals(446, taken.size());
	}

	@Test
	void theArrayCellsAndTheTransceiverHaveNoPlate() {
		for (GateKind kind : List.of(GateKind.NULL_CELL, GateKind.INVERT_CELL, GateKind.NON_INVERT_CELL, GateKind.BUS_TRANSCEIVER)) {
			assertEquals(GateIndex.NO_PLATE, GateIndex.sheet(kind));
			assertThrows(IllegalArgumentException.class, () -> GateIndex.tile(kind, 0, 0, 0, 0, 0));
		}
	}

	@Test
	void theRandomizerDrawsFrontAndLeftTradedAsTheOriginal() {
		assertEquals(192 + RIGHT, GateIndex.tile(GateKind.RANDOMIZER, 0, RIGHT, ACTIVE, 0, 0));
		assertEquals(192 + LEFT, GateIndex.tile(GateKind.RANDOMIZER, 0, FRONT, POWERED, 0, 0));
		assertEquals(192 + FRONT, GateIndex.tile(GateKind.RANDOMIZER, 0, LEFT, DISABLED, 0, 0));
	}

	@Test
	void theBufferWithoutSidesBorrowsATileWhileItWaits() {
		int waiting = GateIndex.tile(GateKind.BUFFER, BACK, 0, 0, 3, 0);
		assertEquals(GateIndex.tile(GateKind.BUFFER, 0, LEFT | FRONT, 0, 1, 0), waiting);
	}

	@Test
	void onlyAPieceThatStandsIsLit() {
		for (GateKind kind : GateKind.values()) {
			for (GateState state : states(kind)) {
				int standing = GateParts.of(kind, state.config()).stream().filter(piece -> piece.bit() != GateParts.NEVER_LIT)
						.mapToInt(piece -> 1 << piece.bit()).reduce(0, (bits, bit) -> {
							assertEquals(0, bits & bit, () -> kind + ": two pieces with one bit");
							return bits | bit;
						});
				assertEquals(0, lit(kind, state) & ~standing, () -> kind + " " + state);
			}
		}
	}

	@Test
	void frontIsWhereXGrowsAndRightWhereZDoes() {
		// The sequencer has a torch at each side; the gate on the floor with no rotation has its FRONT to the east.
		assertEquals(5, FaceFrame.worldFace(0, 0, FRONT));
		assertEquals(3, FaceFrame.worldFace(0, 0, RIGHT));
		for (GateParts.Piece torch : GateParts.of(GateKind.SEQUENCER, 0)) {
			if (torch.shape() == GateParts.Shape.TORCH && torch.bit() > 0) {
				int side = 1 << torch.bit() - 1;
				assertEquals(side == FRONT ? 1 : side == BACK ? -1 : 0, (int) Math.signum(torch.x() - 8));
				assertEquals(side == RIGHT ? 1 : side == LEFT ? -1 : 0, (int) Math.signum(torch.z() - 8));
				assertEquals(1 | 1 << torch.bit(), GateParts.lit(GateKind.SEQUENCER, 0, side, 0, 0, 0, 0));
			}
		}
	}

	private static int tile(GateKind kind, GateState state) {
		return GateIndex.tile(kind, state.inputs(), state.outputs(), state.flags(), state.config(), state.count());
	}

	private static int lit(GateKind kind, GateState state) {
		return GateParts.lit(kind, state.inputs(), state.outputs(), state.flags(), state.config(), state.count(), state.max());
	}

	/** Every state the drawing can meet, and some it cannot: all flags with all inputs. */
	private static List<GateState> states(GateKind kind) {
		List<GateState> states = new ArrayList<>();
		int configs = kind == GateKind.REPEATER ? REPEATER_DELAYS : Math.max(1, kind.configs());
		for (int config = 0; config < configs; config++) {
			GateState state = GateState.EMPTY.withConfig(config);
			switch (kind.family()) {
				case TABLE -> {
					for (int inputs : subsets(GateTable.shown(kind, config))) {
						states.add(state.withInputs(inputs));
						states.add(state.withInputs(inputs).withOutputs(GateTable.outputSides(kind, config)));
					}
				}
				case ARRAY -> {
					states.add(state);
					states.add(state.withFlags(POWERED));
				}
				case EDGE, CLOCK, COUNTER -> {
					// The pulse former reads its back and does not keep it.
					for (int inputs : subsets(kind == GateKind.PULSE_FORMER ? 0 : RULES.get(kind).inputSides())) {
						for (int flags = 0; flags <= (POWERED | DISABLED | ACTIVE); flags++) {
							states.addAll(withLitSides(kind, state.withInputs(inputs).withFlags(flags)));
						}
					}
				}
				case BUS -> {
				}
			}
		}
		return states;
	}

	/** The state with the sides its rule lights, or, where they are a memory, with each it may hold. */
	private static List<GateState> withLitSides(GateKind kind, GateState state) {
		if (kind == GateKind.SEQUENCER) {
			return List.of(state.withOutputs(RIGHT), state.withOutputs(BACK), state.withOutputs(LEFT), state.withOutputs(FRONT));
		}
		if (kind == GateKind.RS_LATCH && state.config() > 1) {
			return subsets(BACK | FRONT).stream().map(state::withOutputs).toList();
		}
		List<GateState> states = new ArrayList<>();
		for (int[] count : kind == GateKind.COUNTER ? COUNTS : new int[][] {{0, 0}}) {
			GateState counted = new GateState(state.inputs(), 0, state.flags(), state.config(), GateState.NO_TICK, 0, 0,
					count[0], count[1], 0, 0, new int[0], new int[0]);
			states.add(counted.withOutputs(RULES.get(kind).lit(counted)));
		}
		return states;
	}

	private static List<Integer> subsets(int sides) {
		List<Integer> subsets = new ArrayList<>();
		for (int each = 0; each <= ALL; each++) {
			if ((each & ~sides) == 0) {
				subsets.add(each);
			}
		}
		return subsets;
	}
}
