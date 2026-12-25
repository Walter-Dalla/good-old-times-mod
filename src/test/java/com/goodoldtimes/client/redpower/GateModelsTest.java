package com.goodoldtimes.client.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.goodoldtimes.client.redpower.GateGeometry.Held;
import com.goodoldtimes.client.redpower.GateGeometry.Look;
import com.goodoldtimes.client.redpower.GateGeometry.Models;
import com.goodoldtimes.client.redpower.GateGeometry.Picture;
import com.goodoldtimes.client.redpower.GateGeometry.Point;
import com.goodoldtimes.client.redpower.GateGeometry.Quad;
import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.redpower.logic.GateParts;
import com.goodoldtimes.redpower.logic.GateState;
import com.google.gson.JsonParseException;

import org.joml.Matrix3d;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** The models, the pointers, the items and the red dust of the gates. The whole drawing is compared by {@code tools/oracle}. */
class GateModelsTest {
	private static final double NEAR = 1.0E-9;
	private static final String CORNER = "[0, 0.5, 1, 0.25, 0.75, 0, 0, 1]";
	private static final String FACE = "[" + CORNER + ", " + CORNER + ", " + CORNER + ", " + CORNER + "]";

	private static Models committed() throws IOException {
		try (Reader file = new InputStreamReader(
				GateModelsTest.class.getResourceAsStream("/assets/good-old-times/" + GateModels.FILE), StandardCharsets.UTF_8)) {
			return GateModels.parse(file);
		}
	}

	@Test
	void theFileIsReadByModelAndGroup() {
		Models models = GateModels.parse(new StringReader("{\"cells\": {\"0\": [" + FACE + "], \"1_1\": []}, \"items\": {\"null_cell\": [\"0\", \"1_1\"]}}"));
		assertEquals(Set.of("cells"), models.groups().keySet());
		// A face that looks along z has eight tenths of the light.
		Point corner = new Point(0, 0.5, 1, 0.25, 0.75);
		assertEquals(Map.of("0", List.of(new Quad(Picture.ARRAY, List.of(corner, corner, corner, corner), 0.8, false)), "1_1", List.of()),
				models.groups().get("cells"));
		assertEquals(Map.of("null_cell", List.of("0", "1_1")), models.items());
	}

	@Test
	void aFileOfAnotherShapeIsRefused() {
		for (String wrong : List.of("[]", "{\"cells\": 1}", "{\"cells\": {\"0\": [[" + CORNER + "]]}}", "{\"cells\": {\"0\": [[[1], [1], [1], [1]]]}}",
				"{\"cells\": {\"0\": [" + FACE.replace("0.5", "\"x\"") + "]}}")) {
			assertThrows(JsonParseException.class, () -> GateModels.parse(new StringReader(wrong)), wrong);
		}
	}

	/** Every group that a cell or the transceiver may ask for, but the one with no end to draw, which the file has empty or not at all. */
	@Test
	void theCommittedFileHasEveryGroupTheGatesName() throws IOException {
		Models models = committed();
		Set<String> cells = new TreeSet<>(Set.of("0", "5", "2_1", "2_2", "3_1", "3_2", "4_1", "4_2", "4_3"));
		for (int body = 1; body <= 7; body++) {
			cells.add("1_" + body);
		}
		Set<String> transceiver = new TreeSet<>();
		for (int state = 1; state <= 4; state++) {
			transceiver.add("1_" + state);
			transceiver.add("2_" + state);
		}
		for (int group = 3; group <= 10; group++) {
			for (int four = 1; four <= 16; four++) {
				transceiver.add(group + "_" + four);
			}
		}
		assertHas(models, "arraycells", cells);
		assertHas(models, "busxcvr", transceiver);
		for (GateKind kind : List.of(GateKind.NULL_CELL, GateKind.INVERT_CELL, GateKind.NON_INVERT_CELL, GateKind.BUS_TRANSCEIVER)) {
			assertHas(models, kind == GateKind.BUS_TRANSCEIVER ? "busxcvr" : "arraycells", Set.copyOf(models.items().get(kind.id())));
		}
	}

	private static void assertHas(Models models, String model, Set<String> groups) {
		for (String group : groups) {
			assertFalse(models.groups().get(model).getOrDefault(group, List.of()).isEmpty(), model + " " + group);
		}
	}

	/** The wire that is raised comes down at an end with nothing beside it; on the ceiling the two ends trade, as in the original. */
	@Test
	void theEndsOfTheRaisedWireTradeOnTheCeiling() throws IOException {
		Models models = committed();
		Look cell = new Look(GateKind.NULL_CELL, 0, 0, 0, 0, 0, 0, List.of(0, 0), List.of());
		int both = GateGeometry.placed(cell, 0, 0, false, false, models).size();
		int none = GateGeometry.placed(cell, 0, 0, true, true, models).size();
		assertEquals(6, both - none);
		// LEFT is north on the floor for a cell that looks east, and south on the ceiling.
		List<Quad> plain = GateGeometry.placed(cell, 0, 0, true, true, models);
		assertEquals(List.of(0.0, 0.125), endsAcrossZ(GateGeometry.placed(cell, 0, 0, false, true, models), plain));
		assertEquals(endsAcrossZ(GateGeometry.placed(cell, 1, 0, false, true, models), GateGeometry.placed(cell, 1, 0, true, true, models)), List.of(0.0, 0.125));
	}

	/** Where the faces that only the first drawing has stand along z, of those that lie across it. */
	private static List<Double> endsAcrossZ(List<Quad> quads, List<Quad> without) {
		return quads.stream().filter(quad -> !without.contains(quad)).filter(quad -> quad.points().stream().mapToDouble(Point::z).distinct().count() == 1)
				.map(quad -> quad.points().get(0).z()).sorted().toList();
	}

	@Test
	void pointerOfATimerGoesOnceAroundInItsInterval() {
		assertEquals(0.5, GatePointer.timer(20, 40, true), NEAR);
		assertEquals(0.5, GatePointer.turns(GateKind.TIMER, 0, 0, 1000, 40, true, 1019, 0, 1), NEAR);
		assertEquals(1, GatePointer.timer(41, 40, true), NEAR);
		assertEquals(0, GatePointer.timer(20, 40, false), NEAR);
	}

	@Test
	void pointerOfASequencerFollowsTheDay() {
		double[] turns = {0.25, 0.5, 0.75, 0};
		for (int quarter = 0; quarter < turns.length; quarter++) {
			assertEquals(turns[quarter], GatePointer.sequencer(6000L * quarter, 0, 6000, 0), NEAR);
			assertEquals(-turns[quarter], GatePointer.sequencer(6000L * quarter, 0, 6000, 1), NEAR);
		}
	}

	@Test
	void pointerOfAStateCellGoesAFifthOfATurn() {
		assertEquals(0.75, GatePointer.stateCell(20, 40, 0, false, false, false), NEAR);
		assertEquals(0.85, GatePointer.stateCell(20, 40, 0, true, false, false), NEAR);
		assertEquals(0.15, GatePointer.stateCell(20, 40, 1, true, false, false), NEAR);
		assertEquals(0.95, GatePointer.stateCell(20, 40, 0, true, true, false), NEAR);
	}

	@Test
	void pointerOfACounterGoesBetweenItsStops() {
		assertEquals(0.58, GatePointer.counter(0, 10), NEAR);
		assertEquals(0.75, GatePointer.counter(5, 10), NEAR);
		assertEquals(0.92, GatePointer.counter(10, 10), NEAR);
		assertEquals(0.58, GatePointer.counter(0, 0), NEAR);
	}

	/** What the game draws in each frame, one shape and a matrix, against the pointer that the oracle compares with the original's. */
	@Test
	void pointerIsPutWhereItsGeometrySays() {
		Matrix4f place = new Matrix4f();
		for (GateKind kind : List.of(GateKind.TIMER, GateKind.SEQUENCER, GateKind.STATE_CELL)) {
			for (int i = 0; i < 24 * 2 * 7; i++) {
				int turn = i % 24;
				int config = kind == GateKind.TIMER ? 0 : i / 24 % 2;
				double turns = i / 48 / 7.0 - 0.3;
				GatePointerPlace.put(place, kind, config, turns, turn / 4, turn % 4);
				List<Quad> expected = GateGeometry.pointer(kind, config, turns, turn / 4, turn % 4);
				for (int quad = 0; quad < expected.size(); quad++) {
					for (int corner = 0; corner < 4; corner++) {
						Point to = expected.get(quad).points().get(corner);
						Point from = GatePointerPlace.SHAPE.get(quad).points().get(corner);
						Vector3f at = place.transformPosition(new Vector3f((float) from.x(), (float) from.y(), (float) from.z()));
						assertEquals(0, at.distance((float) to.x(), (float) to.y(), (float) to.z()), 1.0E-5, kind + " " + i);
						assertEquals(List.of(to.u(), to.v()), List.of(from.u(), from.v()));
					}
				}
			}
		}
	}

	@Test
	void pointerIsOfThreeKindsOnly() {
		for (GateKind kind : GateKind.values()) {
			boolean moves = kind == GateKind.TIMER || kind == GateKind.SEQUENCER || kind == GateKind.STATE_CELL;
			assertEquals(moves ? 6 : 0, GateGeometry.pointer(kind, 0, 0.5, 0, 0).size(), kind.id());
		}
	}

	@Test
	void aPuffComesOnlyFromALitTorchChosenAmongAll() {
		assertEquals(2, GateParts.torchCount(GateKind.OR, 0));
		assertNull(GateParts.puff(GateKind.OR, 0, 0b10, 0));
		GateParts.Spot puff = GateParts.puff(GateKind.OR, 0, 0b10, 1);
		assertNotNull(puff);
		// The original's torch at 0.28, -0.15, 0, from the middle of the block.
		assertSpot(0.28, -0.15, 0, puff);
		// On the east wall FRONT is up, and the plate looks west.
		assertSpot(0.15, 0.28, 0, puff.turned(5, 0));
		assertNull(GateParts.puff(GateKind.OR, 0, 0, 1));
		// The clocks and the counter too.
		assertNotNull(GateParts.puff(GateKind.TIMER, 0, GateParts.lit(GateKind.TIMER, 0, 0, 0, 0, 0, 0), 0));
		assertNull(GateParts.puff(GateKind.TIMER, 0, GateParts.lit(GateKind.TIMER, 0, 0, GateState.DISABLED, 0, 0, 0), 0));
		assertNotNull(GateParts.puff(GateKind.COUNTER, 0, GateParts.lit(GateKind.COUNTER, 0, 0, 0, 0, 0, 10), 2));
		assertEquals(0, GateParts.torchCount(GateKind.RANDOMIZER, 0));
	}

	private static void assertSpot(double x, double y, double z, GateParts.Spot spot) {
		assertEquals(x, spot.x(), 1.0E-3);
		assertEquals(y, spot.y(), 1.0E-3);
		assertEquals(z, spot.z(), 1.0E-3);
	}

	/** The angles of 1.2.5's renderers against those of the game's {@code block/block.json}: FRONT points where it did, to 5 degrees. */
	@Test
	void theFrontOfAnItemPointsWhereItDid() {
		// 1.2.5 drew a slot on a screen whose y goes down.
		assertFront(Held.SLOT, new Matrix3d().scale(1, -1, -1).rotateX(rad(210)).rotateY(rad(45)).rotateY(rad(-90)),
				new Matrix3d().rotateX(rad(30)).rotateY(rad(225)));
		// Both from the frame of the arm; the game now turns it before the angles of the model.
		assertFront(Held.THIRD_PERSON, new Matrix3d().rotateX(rad(20)).rotateY(rad(45)).scale(1, -1, 1),
				new Matrix3d().rotateX(rad(-90)).rotateY(rad(180)).rotateX(rad(75)).rotateY(rad(45)));
		assertFront(Held.ELSEWHERE, new Matrix3d().rotateY(rad(45)), new Matrix3d().rotateY(rad(45)));
	}

	private static double rad(double degrees) {
		return Math.toRadians(degrees);
	}

	private static void assertFront(Held held, Matrix3d then, Matrix3d now) {
		// Every item of the original is drawn along the same axis, in one way or the other; across it a mirror would need another turn.
		assertEquals(Set.of(1, 3), Stream.of(GateKind.values()).map(kind -> GateParts.item(kind).rotation()).collect(Collectors.toSet()));
		for (int rotation : new int[] {1, 3}) {
			assertTrue(then.transform(front(rotation)).angle(now.transform(front(held.rotation(rotation)))) < rad(5.1), held + " " + rotation);
		}
	}

	private static Vector3d front(int rotation) {
		GateParts.Spot at = new GateParts.Spot(1, 0, 0).turned(0, rotation);
		return new Vector3d(at.x(), at.y(), at.z());
	}

	/** The OR item shows no output, though a dark OR just placed has another tile. */
	@Test
	void theItemOfAGateShowsItsOwnTileAndTorches() throws IOException {
		Models models = committed();
		assertEquals(384, GateParts.item(GateKind.OR).tile());
		List<Quad> or = GateGeometry.item(GateKind.OR, models, Held.SLOT);
		Quad top = or.stream().filter(quad -> quad.points().stream().allMatch(point -> Math.abs(point.y() - 0.125) < NEAR)).findFirst().orElseThrow();
		assertEquals(Picture.LOGIC_2, top.picture());
		// Tile 384 is the first of row 8 of the second sheet.
		assertTrue(top.points().stream().allMatch(point -> point.u() < 1 / 16.0 && point.v() > 8 / 16.0 && point.v() < 9 / 16.0));
		assertEquals(5, or.stream().filter(quad -> quad.picture() == Picture.TORCH_LIT).count());
		assertEquals(5, or.stream().filter(quad -> quad.picture() == Picture.TORCH_DARK).count());
		for (GateKind kind : GateKind.values()) {
			assertFalse(GateGeometry.item(kind, models, Held.ELSEWHERE).isEmpty(), kind.id());
		}
	}
}
