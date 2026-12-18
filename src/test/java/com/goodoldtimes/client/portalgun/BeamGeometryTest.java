package com.goodoldtimes.client.portalgun;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.portalgun.rule.BeamRule;
import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;

class BeamGeometryTest {
	private static final double EPSILON = 1.0E-9;
	private static final Point ORIGIN = new Point(10.0, 64.0, -20.0);

	/** Along z, straight up, level and diagonal, and a slope: each quad's ends sit on the segment's ends, 0.1 wide. */
	@Test
	void quadsRunTheWholeSegment() {
		List<BeamRule.Segment> segments = List.of(
				new BeamRule.Segment(new Point(10.5, 64.5, -19.9), new Point(10.5, 64.5, -15.0)),
				new BeamRule.Segment(new Point(10.5, 64.1, -19.5), new Point(10.5, 104.09, -19.5)),
				new BeamRule.Segment(new Point(13.05, 66.5, -12.5), new Point(9.0, 66.5, -16.55)),
				new BeamRule.Segment(new Point(11.25, 65.0, -18.0), new Point(14.0, 61.5, -15.25)));
		for (BeamRule.Segment segment : segments) {
			Point from = minus(segment.from(), ORIGIN);
			Point to = minus(segment.to(), ORIGIN);
			Point along = minus(to, from);
			Point[] corners = BeamGeometry.corners(segment, BeamGeometry.WIDTH, ORIGIN);
			assertEquals(BeamGeometry.CORNERS, corners.length);
			Point[] sides = new Point[2];
			for (int quad = 0; quad < 2; quad++) {
				Point a = corners[4 * quad];
				Point b = corners[4 * quad + 1];
				Point c = corners[4 * quad + 2];
				Point d = corners[4 * quad + 3];
				assertClose(from, middle(a, b), segment + ": start of quad " + quad);
				assertClose(to, middle(c, d), segment + ": end of quad " + quad);
				assertEquals(BeamGeometry.WIDTH, length(minus(b, a)), EPSILON, segment + ": width at the start");
				assertEquals(BeamGeometry.WIDTH, length(minus(c, d)), EPSILON, segment + ": width at the end");
				assertEquals(0.0, dot(minus(b, a), along), EPSILON, segment + ": quad " + quad + " is not square to the segment");
				assertClose(minus(c, b), along, segment + ": quad " + quad + " does not run along the segment");
				sides[quad] = minus(b, a);
			}
			assertEquals(0.0, dot(sides[0], sides[1]), EPSILON, segment + ": the quads do not cross square");
		}
	}

	@Test
	void reachCoversEverySegmentAtItsLongest() {
		assertEquals(BeamRule.SEGMENTS * 40, BeamGeometry.REACH);
	}

	private static void assertClose(Point expected, Point actual, String message) {
		assertEquals(expected.x(), actual.x(), EPSILON, message + " (x)");
		assertEquals(expected.y(), actual.y(), EPSILON, message + " (y)");
		assertEquals(expected.z(), actual.z(), EPSILON, message + " (z)");
	}

	private static Point middle(Point a, Point b) {
		return new Point((a.x() + b.x()) / 2.0, (a.y() + b.y()) / 2.0, (a.z() + b.z()) / 2.0);
	}

	private static Point minus(Point a, Point b) {
		return new Point(a.x() - b.x(), a.y() - b.y(), a.z() - b.z());
	}

	private static double dot(Point a, Point b) {
		return a.x() * b.x() + a.y() * b.y() + a.z() * b.z();
	}

	private static double length(Point a) {
		return Math.sqrt(dot(a, a));
	}
}
