package com.goodoldtimes.client.wirelessredstone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.ToDoubleFunction;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.client.wirelessredstone.TrackerGeometry.Quad;
import com.goodoldtimes.client.wirelessredstone.TrackerGeometry.Vertex;

class TrackerGeometryTest {
	private static final double EXACT = 1.0e-6;

	@Test
	void thePearlHasTwentyFacesAndTwelveCornersOnOneSphere() {
		List<Quad> pearl = TrackerGeometry.pearl(0L, 0.0F, 0);
		assertEquals(20, pearl.size());
		Set<String> corners = new HashSet<>();
		double radius = 0.04 * Math.sqrt(1.0 + 1.618034 * 1.618034);
		for (Quad face : pearl) {
			assertEquals(face.c(), face.d(), "a face is a triangle");
			for (Vertex corner : face.vertices()) {
				corners.add(Math.round(corner.x() * 1.0e4) + " " + Math.round(corner.y() * 1.0e4) + " " + Math.round(corner.z() * 1.0e4));
				double y = corner.y() - TrackerGeometry.PEARL_HEIGHT;
				assertEquals(radius, Math.sqrt(corner.x() * corner.x() + y * y + corner.z() * corner.z()), EXACT);
			}
		}
		assertEquals(12, corners.size());
	}

	/** Every edge of the solid is as long as the others, so the faces join the right corners. */
	@Test
	void theFacesOfThePearlAreEqual() {
		for (Quad face : TrackerGeometry.pearl(0L, 0.0F, 0)) {
			assertEquals(0.08, distance(face.a(), face.b()), EXACT);
			assertEquals(0.08, distance(face.b(), face.c()), EXACT);
			assertEquals(0.08, distance(face.c(), face.a()), EXACT);
		}
	}

	@Test
	void oneCornerOfThePearlIsOnTop() {
		double top = TrackerGeometry.pearl(0L, 0.0F, 0).stream().flatMap(face -> face.vertices().stream())
				.max((a, b) -> Double.compare(a.y(), b.y())).map(corner -> Math.hypot(corner.x(), corner.z())).orElseThrow();
		assertEquals(0.0, top, EXACT);
	}

	@Test
	void thePearlTurnsOnlyWithAFrequencyAndFloats() {
		assertEquals(0.0, TrackerGeometry.spin(1234L, 0.5F, 0));
		assertEquals((5.96e-4 * 1000 + 0.02) * 6.2832, TrackerGeometry.spin(20L, 0.0F, 1000), EXACT);
		assertTrue(TrackerGeometry.spin(20L, 0.0F, 5000) > TrackerGeometry.spin(20L, 0.0F, 1));
		assertNotEquals(TrackerGeometry.pearl(0L, 0.0F, 0), TrackerGeometry.pearl(10L, 0.0F, 0), "it does not float");
		assertEquals(0.75F, TrackerGeometry.light(0));
		assertEquals(1.0F, TrackerGeometry.light(1));
	}

	/** The cross is six pixels across and one thick; the pedestal, two across and two tall. */
	@Test
	void theBaseIsACrossUnderAPedestal() {
		List<Quad> base = TrackerGeometry.base();
		// Three rectangles above, three below, and five on each of the four sides.
		assertEquals(3 + 3 + 4 * 5, base.size());
		assertEquals(-3.0 / 16.0, min(base, Vertex::x), EXACT);
		assertEquals(3.0 / 16.0, max(base, Vertex::x), EXACT);
		assertEquals(-3.0 / 16.0, min(base, Vertex::z), EXACT);
		assertEquals(3.0 / 16.0, max(base, Vertex::z), EXACT);
		assertEquals(3.0 / 16.0, min(base, Vertex::y), 0.0011);
		assertEquals(6.0 / 16.0, max(base, Vertex::y), EXACT);
		for (Quad quad : base) {
			for (Vertex corner : quad.vertices()) {
				boolean isInCross = Math.min(Math.abs(corner.x()), Math.abs(corner.z())) <= 2.0 / 16.0 + EXACT;
				assertTrue(isInCross, "a corner of the square the cross leaves out: " + corner);
				if (corner.y() > 4.0 / 16.0 + 0.0011) {
					assertTrue(Math.max(Math.abs(corner.x()), Math.abs(corner.z())) <= 1.0 / 16.0 + EXACT, "above the cross and off the pedestal: " + corner);
				}
				assertTrue(corner.u() >= 0.0F && corner.u() <= 1.0F && corner.v() >= 0.0F && corner.v() <= 1.0F, "off the texture: " + corner);
			}
		}
	}

	private static double distance(Vertex a, Vertex b) {
		return Math.sqrt(Math.pow(a.x() - b.x(), 2.0) + Math.pow(a.y() - b.y(), 2.0) + Math.pow(a.z() - b.z(), 2.0));
	}

	private static double min(List<Quad> quads, ToDoubleFunction<Vertex> axis) {
		return quads.stream().flatMap(quad -> quad.vertices().stream()).mapToDouble(axis).min().orElseThrow();
	}

	private static double max(List<Quad> quads, ToDoubleFunction<Vertex> axis) {
		return quads.stream().flatMap(quad -> quad.vertices().stream()).mapToDouble(axis).max().orElseThrow();
	}
}
