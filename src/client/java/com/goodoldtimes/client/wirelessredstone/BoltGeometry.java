package com.goodoldtimes.client.wirelessredstone;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.wirelessredstone.ether.BoltRule;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Bolt;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Point;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Segment;

/**
 * The arithmetic of a bolt's drawing, with no game class: which pieces show in a tick, how clear each
 * layer is, and the ribbon of a piece, turned to the camera. The spec is in
 * {@code docs/modpack/wireless-redstone.md}, "Desenho do raio".
 */
final class BoltGeometry {
	/** The two layers, in drawing order: a pale halo and the red bolt over it. */
	enum Layer {
		GLOWSTONE, REDSTONE
	}

	/** A corner of the ribbon, from the camera, and its place in the texture. */
	record Vertex(double x, double y, double z, float u, float v) {
	}

	/** The first and the last {@link Segment#number} drawn in a tick. */
	record Shown(int first, int last) {
		boolean has(Segment segment) {
			return segment.number() >= first && segment.number() <= last;
		}
	}

	/** Half the width of a piece of light 0 at the camera, in blocks. */
	private static final double HALF_WIDTH = 0.025F * 0.5;
	/** At this distance, in blocks, the ribbon is twice as wide as at the camera, at twice this three times, and so on. */
	private static final double WIDENING = 5.0;

	private BoltGeometry() {
	}

	/**
	 * How clear a layer is, before the light of the piece: whole while the bolt travels, then fading
	 * over its life. The halo starts at 40% and goes out; the red bolt ends at half.
	 */
	static float alpha(Layer layer, Bolt bolt, int tick) {
		int age = tick - bolt.travelTicks();
		float spent = age < 0 ? 0.0F : (float) age / bolt.life();
		return layer == Layer.GLOWSTONE ? (1.0F - spent) * 0.4F : 1.0F - spent * 0.5F;
	}

	/** The pieces drawn: the bolt grows to the target, and in its last ticks goes out from its start. */
	static Shown shown(Bolt bolt, int tick) {
		int half = bolt.travelTicks() / 2;
		int age = tick - bolt.travelTicks();
		int first = (int) ((float) (half - bolt.life() + age) / half * BoltRule.TRUNK_SEGMENTS);
		return new Shown(first, bolt.newestSegment(tick));
	}

	/** The ribbon of a piece, four corners a face: the piece, then a rounded tip for each end nothing follows. */
	static List<Vertex> ribbon(Segment segment, Point camera) {
		double[] start = from(camera, segment.start());
		double[] end = from(camera, segment.end());
		double width = HALF_WIDTH * (length(start) / WIDENING + 1.0) * (1.0F + segment.light());
		double[] startSide = side(start, segment.startDirection(), width / segment.startSine());
		double[] endSide = side(start, segment.endDirection(), width / segment.endSine());
		double[] way = scaled(minus(end, start), width);
		List<Vertex> vertices = new ArrayList<>();
		face(vertices, end, endSide, 0.5F, start, startSide, 0.5F);
		if (segment.isLast()) {
			face(vertices, plus(end, way), endSide, 0.0F, end, endSide, 0.5F);
		}
		if (segment.isFirst()) {
			face(vertices, start, startSide, 0.5F, minus(start, way), startSide, 0.0F);
		}
		return vertices;
	}

	/** One face between two cross-sections, counter-clockwise from the camera. */
	private static void face(List<Vertex> out, double[] a, double[] sideA, float u, double[] b, double[] sideB, float uB) {
		out.add(vertex(minus(a, sideA), u, 0.0F));
		out.add(vertex(minus(b, sideB), uB, 0.0F));
		out.add(vertex(plus(b, sideB), uB, 1.0F));
		out.add(vertex(plus(a, sideA), u, 1.0F));
	}

	private static Vertex vertex(double[] at, float u, float v) {
		return new Vertex(at[0], at[1], at[2], u, v);
	}

	/** Across the line of sight and the direction, of the length given; nothing when the two are one line. */
	private static double[] side(double[] sight, Point direction, double length) {
		return scaled(new double[] {
				sight[1] * direction.z() - sight[2] * direction.y(),
				sight[2] * direction.x() - sight[0] * direction.z(),
				sight[0] * direction.y() - sight[1] * direction.x()}, length);
	}

	private static double[] from(Point camera, Point at) {
		return new double[] {at.x() - camera.x(), at.y() - camera.y(), at.z() - camera.z()};
	}

	private static double[] plus(double[] a, double[] b) {
		return new double[] {a[0] + b[0], a[1] + b[1], a[2] + b[2]};
	}

	private static double[] minus(double[] a, double[] b) {
		return new double[] {a[0] - b[0], a[1] - b[1], a[2] - b[2]};
	}

	private static double[] scaled(double[] a, double length) {
		double now = length(a);
		double by = now == 0.0 ? 0.0 : length / now;
		return new double[] {a[0] * by, a[1] * by, a[2] * by};
	}

	private static double length(double[] a) {
		return Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
	}
}
