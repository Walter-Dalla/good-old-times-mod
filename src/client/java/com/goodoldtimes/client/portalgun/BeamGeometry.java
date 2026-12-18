package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.portalgun.rule.BeamRule;
import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;

/**
 * What the heat beam's renderer draws, free of any game class so plain tests can check it: each
 * segment as two thin quads along it, crossed at right angles, so it shows from every side.
 */
final class BeamGeometry {
	/** Width of each quad, in blocks. */
	static final double WIDTH = 0.1;
	/** Corners of one segment: four for each of its two quads. */
	static final int CORNERS = 8;
	/** How far from the emitter a beam can reach: every segment at its longest, end to end. */
	static final int REACH = BeamRule.SEGMENTS * (int) Math.ceil(BeamRule.LENGTH);

	private BeamGeometry() {
	}

	/**
	 * The corners of the two quads of {@code segment}, relative to {@code origin}: for each quad, the
	 * two corners at the segment's start, then the two at its end, so the four go round the quad. The
	 * quads are {@code width} wide, their middle lines run along the segment, and they cross at right
	 * angles; the first lies level when the segment is not vertical.
	 */
	static Point[] corners(BeamRule.Segment segment, double width, Point origin) {
		Point from = minus(segment.from(), origin);
		Point to = minus(segment.to(), origin);
		Point along = unit(minus(to, from));
		Point side = cross(along, new Point(0.0, 1.0, 0.0));
		if (length(side) < 1.0E-6) {
			side = new Point(1.0, 0.0, 0.0);
		}
		side = scale(unit(side), width / 2.0);
		Point other = scale(unit(cross(along, side)), width / 2.0);
		Point[] corners = new Point[CORNERS];
		int i = 0;
		for (Point half : new Point[] {side, other}) {
			corners[i++] = minus(from, half);
			corners[i++] = plus(from, half);
			corners[i++] = plus(to, half);
			corners[i++] = minus(to, half);
		}
		return corners;
	}

	private static Point plus(Point a, Point b) {
		return new Point(a.x() + b.x(), a.y() + b.y(), a.z() + b.z());
	}

	private static Point minus(Point a, Point b) {
		return new Point(a.x() - b.x(), a.y() - b.y(), a.z() - b.z());
	}

	private static Point scale(Point a, double factor) {
		return new Point(a.x() * factor, a.y() * factor, a.z() * factor);
	}

	private static Point cross(Point a, Point b) {
		return new Point(a.y() * b.z() - a.z() * b.y(), a.z() * b.x() - a.x() * b.z(), a.x() * b.y() - a.y() * b.x());
	}

	private static double length(Point a) {
		return Math.sqrt(a.x() * a.x() + a.y() * a.y() + a.z() * a.z());
	}

	private static Point unit(Point a) {
		double length = length(a);
		return length == 0.0 ? new Point(0.0, 0.0, 1.0) : scale(a, 1.0 / length);
	}
}
