package com.goodoldtimes.client.wirelessredstone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.client.wirelessredstone.BoltGeometry.Layer;
import com.goodoldtimes.client.wirelessredstone.BoltGeometry.Shown;
import com.goodoldtimes.client.wirelessredstone.BoltGeometry.Vertex;
import com.goodoldtimes.wirelessredstone.ether.BoltRule;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Bolt;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Point;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Segment;

/** Expected numbers worked out by hand from the statements of {@code RenderWirelessBolt.renderBolt}. */
class BoltGeometryTest {
	private static final double EXACT = 1.0E-6;
	private static final Point EAST = new Point(1.0, 0.0, 0.0);
	private static final Point CAMERA = new Point(100.0, 60.0, 5.0);

	/** Ten blocks long, thirty ticks of travel, 20 ticks of life. */
	private static final Bolt BOLT = bolt(10.0, 20);

	private static Bolt bolt(double length, int life) {
		return new Bolt(new Point(0.0, 0.0, 0.0), new Point(length, 0.0, 0.0), 1L, length, List.of(), true, new Point(length, 0.0, 0.0), life);
	}

	/** One block to the east, five blocks in front of a camera that looks to -z. */
	private static Segment segment(float light, boolean isFirst, boolean isLast) {
		return new Segment(new Point(100.0, 60.0, 0.0), new Point(101.0, 60.0, 0.0), light, 0, 0, EAST, EAST, 1.0F, 1.0F, isFirst, isLast);
	}

	private static void assertVertex(double x, double y, double z, double u, double v, Vertex vertex) {
		assertEquals(x, vertex.x(), EXACT);
		assertEquals(y, vertex.y(), EXACT);
		assertEquals(z, vertex.z(), EXACT);
		assertEquals(u, vertex.u(), EXACT);
		assertEquals(v, vertex.v(), EXACT);
	}

	@Test
	void bothLayersAreWholeWhileTheBoltTravels() {
		for (int tick : new int[] {0, 1, 29, 30}) {
			assertEquals(0.4F, BoltGeometry.alpha(Layer.GLOWSTONE, BOLT, tick), EXACT);
			assertEquals(1.0F, BoltGeometry.alpha(Layer.REDSTONE, BOLT, tick), EXACT);
		}
	}

	@Test
	void theHaloGoesOutAndTheBoltEndsAtHalf() {
		assertEquals(0.2F, BoltGeometry.alpha(Layer.GLOWSTONE, BOLT, 40), EXACT);
		assertEquals(0.75F, BoltGeometry.alpha(Layer.REDSTONE, BOLT, 40), EXACT);
		assertEquals(0.0F, BoltGeometry.alpha(Layer.GLOWSTONE, BOLT, 50), EXACT);
		assertEquals(0.5F, BoltGeometry.alpha(Layer.REDSTONE, BOLT, 50), EXACT);
	}

	@Test
	void theBoltGrowsToTheTarget() {
		// 15 of 30 ticks: 64 of 128 pieces.
		assertEquals(64, BoltGeometry.shown(BOLT, 15).last());
		assertTrue(BoltGeometry.shown(BOLT, 15).first() < 0);
		assertTrue(BoltGeometry.shown(BOLT, 30).last() >= BoltRule.TRUNK_SEGMENTS);
	}

	@Test
	void theBoltGoesOutFromItsStart() {
		// (15 - 20 + age) / 15 * 128, cut to a whole number: age 5 gives 0, age 11 gives 51, age 19 gives 119.
		assertEquals(0, BoltGeometry.shown(BOLT, 35).first());
		assertEquals(51, BoltGeometry.shown(BOLT, 41).first());
		assertEquals(119, BoltGeometry.shown(BOLT, 49).first());
	}

	@Test
	void aBoltWithNoTravelStillShows() {
		Shown shown = BoltGeometry.shown(bolt(0.1, 20), 1);
		assertTrue(shown.first() <= 0 && shown.last() >= BoltRule.TRUNK_SEGMENTS);
	}

	@Test
	void aPieceShowsBetweenTheTwoEnds() {
		Segment first = segment(1.0F, false, false);
		assertTrue(new Shown(0, 0).has(first));
		assertFalse(new Shown(1, 9).has(first));
		assertFalse(new Shown(-9, -1).has(first));
	}

	/** 0.025 × (5 / 5 + 1) × (1 + 1) × 0.5 = 0.05 to each side, counter-clockwise from the camera. */
	@Test
	void aPieceInTheMiddleIsOneFace() {
		List<Vertex> face = BoltGeometry.ribbon(segment(1.0F, false, false), CAMERA);
		assertEquals(4, face.size());
		assertVertex(1.0, 0.05, -5.0, 0.5, 0.0, face.get(0));
		assertVertex(0.0, 0.05, -5.0, 0.5, 0.0, face.get(1));
		assertVertex(0.0, -0.05, -5.0, 0.5, 1.0, face.get(2));
		assertVertex(1.0, -0.05, -5.0, 0.5, 1.0, face.get(3));
	}

	@Test
	void aBranchIsThinner() {
		// 0.025 × 2 × 1.5 × 0.5
		assertEquals(0.0375, BoltGeometry.ribbon(segment(0.5F, false, false), CAMERA).get(0).y(), EXACT);
	}

	@Test
	void theRibbonIsWiderFarther() {
		// Ten blocks away: 0.025 × 3 × 2 × 0.5
		assertEquals(0.075, BoltGeometry.ribbon(segment(1.0F, false, false), new Point(100.0, 60.0, 10.0)).get(1).y(), EXACT);
	}

	@Test
	void aSharpJointIsWidened() {
		Segment sharp = new Segment(new Point(100.0, 60.0, 0.0), new Point(101.0, 60.0, 0.0), 1.0F, 0, 0, EAST, EAST, 0.5F, 0.25F, false, false);
		List<Vertex> face = BoltGeometry.ribbon(sharp, CAMERA);
		assertEquals(0.2, face.get(0).y(), EXACT);
		assertEquals(0.1, face.get(1).y(), EXACT);
	}

	@Test
	void bothTipsAreRounded() {
		List<Vertex> faces = BoltGeometry.ribbon(segment(1.0F, true, true), CAMERA);
		assertEquals(12, faces.size());
		// The tip after the end: from the middle of the texture to its edge.
		assertVertex(1.05, 0.05, -5.0, 0.0, 0.0, faces.get(4));
		assertVertex(1.0, 0.05, -5.0, 0.5, 0.0, faces.get(5));
		assertVertex(1.0, -0.05, -5.0, 0.5, 1.0, faces.get(6));
		assertVertex(1.05, -0.05, -5.0, 0.0, 1.0, faces.get(7));
		// And the one before the start.
		assertVertex(0.0, 0.05, -5.0, 0.5, 0.0, faces.get(8));
		assertVertex(-0.05, 0.05, -5.0, 0.0, 0.0, faces.get(9));
		assertVertex(-0.05, -0.05, -5.0, 0.0, 1.0, faces.get(10));
		assertVertex(0.0, -0.05, -5.0, 0.5, 1.0, faces.get(11));
	}

	/** Seen end on, a piece has no side to turn to the camera: it is a line, never an invalid number. */
	@Test
	void aPieceSeenEndOnHasNoWidth() {
		for (Vertex vertex : BoltGeometry.ribbon(segment(1.0F, true, true), new Point(90.0, 60.0, 0.0))) {
			assertEquals(0.0, vertex.y(), EXACT);
			assertEquals(0.0, vertex.z(), EXACT);
			assertTrue(Double.isFinite(vertex.x()));
		}
	}
}
