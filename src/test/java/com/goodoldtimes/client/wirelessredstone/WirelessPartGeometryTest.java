package com.goodoldtimes.client.wirelessredstone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.client.wirelessredstone.TrackerGeometry.Quad;
import com.goodoldtimes.client.wirelessredstone.TrackerGeometry.Vertex;
import com.goodoldtimes.wirelessredstone.ether.PartRule;

/** What holds without the original beside; the oracle case {@code wireless-parts-draw} compares every corner with it. */
class WirelessPartGeometryTest {
	private static final double EXACT = 1.0e-6;

	@Test
	void everyShapeStaysInItsBlockHoweverThePartLies() {
		for (int face = 0; face < 6; face++) {
			for (int rotation = 0; rotation < 4; rotation++) {
				List<Quad> quads = new ArrayList<>();
				for (WirelessPartGeometry.Side side : WirelessPartGeometry.plate(true, true)) {
					quads.add(WirelessPartGeometry.turned(side, face, rotation).quad());
				}
				quads.addAll(WirelessPartGeometry.turned(WirelessPartGeometry.obsidianRod(), face, rotation));
				quads.addAll(WirelessPartGeometry.turned(WirelessPartGeometry.dishRods(), face, rotation));
				quads.addAll(WirelessPartGeometry.turned(WirelessPartGeometry.dish(), face, rotation));
				for (Quad quad : quads) {
					for (Vertex corner : quad.vertices()) {
						for (double place : new double[] {corner.x(), corner.y(), corner.z()}) {
							assertTrue(place >= -EXACT && place <= 1.0 + EXACT, "on " + face + " turned " + rotation + ": " + corner);
						}
					}
				}
			}
		}
	}

	@Test
	void onlyTheTopOfThePlateTellsThatThePartIsOn() {
		List<WirelessPartGeometry.Side> off = WirelessPartGeometry.plate(false, false);
		List<WirelessPartGeometry.Side> on = WirelessPartGeometry.plate(true, false);
		assertEquals(List.of(1, 2, 3, 4, 5), off.stream().map(WirelessPartGeometry.Side::face).toList(), "the underside is of an item alone");
		assertNotEquals(off.getFirst(), on.getFirst());
		assertEquals(off.subList(1, 5), on.subList(1, 5));
	}

	@Test
	void thePearlIsAroundItsPlace() {
		for (int type : new int[] {PartRule.TRANSMITTER, PartRule.RECEIVER, PartRule.JAMMER}) {
			double[] place = PartRule.pearlOffset(type);
			double radius = PartRule.pearlScale(type) * Math.sqrt(1.0 + 1.618034 * 1.618034);
			for (Quad face : WirelessPartGeometry.pearl(type, 1.3F, 0.0)) {
				for (Vertex corner : face.vertices()) {
					double x = corner.x() - place[0];
					double y = corner.y() - place[1];
					double z = corner.z() - place[2];
					assertEquals(radius, Math.sqrt(x * x + y * y + z * z), EXACT);
				}
			}
		}
	}

	@Test
	void theTwoNumbersAreReadFromOppositeSides() {
		Vertex first = WirelessPartGeometry.onNumber(false, 0.1, 0.05);
		Vertex second = WirelessPartGeometry.onNumber(true, 0.1, 0.05);
		assertEquals(-first.x(), second.x(), EXACT);
		assertEquals(-first.z(), second.z(), EXACT);
		assertTrue(first.y() > 0.125 && first.y() == second.y(), "over the plate");
	}
}
