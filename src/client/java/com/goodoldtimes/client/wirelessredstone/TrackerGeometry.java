package com.goodoldtimes.client.wirelessredstone;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

import com.goodoldtimes.wirelessredstone.ether.Ether;

/**
 * The shape of the tracker, with no game class: the obsidian base and the pearl that turns over it.
 * In blocks, from the point under the tracker's middle; the entity and the item draw the same.
 */
final class TrackerGeometry {
	/** Half the side of the square the base reaches to. */
	static final double BASE_REACH = 3.0 / 16.0;
	static final double BASE_BOTTOM = 3.0 / 16.0;
	static final double BASE_TOP = 4.0 / 16.0;
	/** The pedestal over the base, under the pearl. */
	static final double PEDESTAL_REACH = 1.0 / 16.0;
	static final double PEDESTAL_TOP = 6.0 / 16.0;
	/** The middle of the pearl, at rest. */
	static final double PEARL_HEIGHT = 0.44;
	/** How far up and down it floats. */
	static final double PEARL_FLOAT = 0.02;
	/** The pearl's light with no frequency, and with one. */
	static final float DIM = 0.75F;
	static final float LIT = 1.0F;

	/** The size of the pearl: what the coordinates 1 and {@link #PHI} are multiplied by. */
	private static final double PEARL_SCALE = 0.04;
	private static final double PHI = 1.618034;
	/** The tilt that puts one corner of the pearl on top. */
	private static final double TILT = Math.atan(1.0 / PHI);
	/** The middle square of the top is this much over the arms. */
	private static final double RAISED = 0.001;
	/** The original lowers the middle of the pedestal's top. */
	private static final double PEDESTAL_DIP = 0.08;
	private static final double PIXEL = 1.0 / 16.0;
	private static final int QUARTERS = 4;

	/** The twelve corners of the pearl, before it is scaled. */
	private static final double[][] CORNERS = {
			{-1.0, PHI, 0.0}, {1.0, PHI, 0.0}, {1.0, -PHI, 0.0}, {-1.0, -PHI, 0.0},
			{0.0, -1.0, PHI}, {0.0, 1.0, PHI}, {0.0, 1.0, -PHI}, {0.0, -1.0, -PHI},
			{PHI, 0.0, -1.0}, {PHI, 0.0, 1.0}, {-PHI, 0.0, 1.0}, {-PHI, 0.0, -1.0}};
	/** The twenty faces, by corner: five around the top, ten around the middle, five around the bottom. */
	private static final int[][] FACES = {
			{1, 0, 5}, {1, 5, 9}, {1, 9, 8}, {1, 8, 6}, {1, 6, 0},
			{0, 11, 10}, {5, 10, 4}, {9, 4, 2}, {8, 2, 7}, {6, 7, 11},
			{2, 8, 9}, {7, 6, 8}, {11, 0, 6}, {10, 5, 0}, {4, 9, 5},
			{3, 2, 4}, {3, 7, 2}, {3, 11, 7}, {3, 10, 11}, {3, 4, 10}};
	/** For each five faces, where the first corner and the other two are on the texture, from the top. */
	private static final float[][] FACE_V = {{0.0F, 0.25F}, {0.25F, 0.75F}, {0.75F, 0.25F}, {1.0F, 0.75F}};

	private static final List<Quad> BASE = buildBase();

	/** A corner, and its place on the texture, each from 0 to 1. */
	record Vertex(double x, double y, double z, float u, float v) {
		private Vertex up(double by) {
			return new Vertex(x, y + by, z, u, v);
		}

		/** Turned about the vertical, counterclockwise from above. */
		Vertex turned(double angle) {
			double cos = Math.cos(angle);
			double sin = Math.sin(angle);
			return new Vertex(x * cos + z * sin, y, z * cos - x * sin, u, v);
		}

		/** Turned about z, from x to y. */
		Vertex leaning(double angle) {
			double cos = Math.cos(angle);
			double sin = Math.sin(angle);
			return new Vertex(x * cos - y * sin, x * sin + y * cos, z, u, v);
		}

		Vertex moved(double byX, double byY, double byZ) {
			return new Vertex(x + byX, y + byY, z + byZ, u, v);
		}
	}

	/** Four corners, or a triangle whose last corner comes twice. */
	record Quad(Vertex a, Vertex b, Vertex c, Vertex d) {
		List<Vertex> vertices() {
			return List.of(a, b, c, d);
		}
	}

	private TrackerGeometry() {
	}

	/** The base, on the texture of a block of obsidian. */
	static List<Quad> base() {
		return BASE;
	}

	/**
	 * The pearl, on its own texture: twenty triangles.
	 *
	 * @param time    the game time
	 * @param partial how much of the next tick has gone
	 */
	static List<Quad> pearl(long time, float partial, int frequency) {
		// The original draws it after the last of the four sides, still turned by it.
		double turn = spin(time, partial, frequency) + Math.PI * 1.5;
		double height = PEARL_HEIGHT + PEARL_FLOAT * Math.sin((time + partial) * 0.017453 * 7.0);
		return pearl(PEARL_SCALE, corner -> corner.turned(turn).up(height));
	}

	/**
	 * The pearl that the tracker shares with the wireless parts, twenty triangles.
	 *
	 * @param scale what the coordinates 1 and {@link #PHI} of its corners are multiplied by
	 * @param place takes each corner from a pearl around the origin, with one corner on top, to where it is drawn
	 */
	static List<Quad> pearl(double scale, UnaryOperator<Vertex> place) {
		Vertex[] corners = new Vertex[CORNERS.length];
		for (int i = 0; i < corners.length; i++) {
			corners[i] = place.apply(new Vertex(CORNERS[i][0] * scale, CORNERS[i][1] * scale, CORNERS[i][2] * scale, 0.0F, 0.0F).leaning(TILT));
		}
		List<Quad> faces = new ArrayList<>();
		for (int i = 0; i < FACES.length; i++) {
			float[] v = FACE_V[i / 5];
			Vertex last = on(corners[FACES[i][2]], 1.0F, v[1]);
			faces.add(new Quad(on(corners[FACES[i][0]], 0.5F, v[0]), on(corners[FACES[i][1]], 0.0F, v[1]), last, last));
		}
		return faces;
	}

	/** How far the pearl has turned, in radians: faster the higher the frequency, still with none. */
	static double spin(long time, float partial, int frequency) {
		return frequency == Ether.NO_FREQUENCY ? 0.0 : (time % 100000L + partial) / 20.0 * (5.96e-4 * frequency + 0.02) * 6.2832;
	}

	static float light(int frequency) {
		return frequency == Ether.NO_FREQUENCY ? DIM : LIT;
	}

	private static Vertex on(Vertex corner, float u, float v) {
		return new Vertex(corner.x, corner.y, corner.z, u, v);
	}

	private static List<Quad> buildBase() {
		List<Quad> quads = new ArrayList<>();
		for (Quad flat : flat()) {
			quads.add(moved(flat, BASE_TOP));
			// The underside is the top turned over.
			quads.add(new Quad(underside(flat.a), underside(flat.b), underside(flat.c), underside(flat.d)));
		}
		for (int quarter = 0; quarter < QUARTERS; quarter++) {
			double angle = Math.PI / 2.0 * quarter;
			for (Quad side : side()) {
				Quad raised = moved(side, BASE_TOP);
				quads.add(new Quad(raised.a.turned(angle), raised.b.turned(angle), raised.c.turned(angle), raised.d.turned(angle)));
			}
		}
		return List.copyOf(quads);
	}

	private static Quad moved(Quad quad, double up) {
		return new Quad(quad.a.up(up), quad.b.up(up), quad.c.up(up), quad.d.up(up));
	}

	private static Vertex underside(Vertex top) {
		return new Vertex(top.x, BASE_BOTTOM - top.y, -top.z, top.u, top.v);
	}

	/** The cross seen from above: the middle square and the two arms. */
	private static List<Quad> flat() {
		return List.of(level(2, 2, RAISED), level(2, 3, 0.0), level(3, 2, 0.0));
	}

	/** A level rectangle, half its sides in pixels, on the same pixels of the texture. */
	private static Quad level(int halfWidth, int halfDepth, double y) {
		double x = halfWidth * PIXEL;
		double z = halfDepth * PIXEL;
		return new Quad(at(-x, y, z, 8 - halfWidth, 8 + halfDepth), at(x, y, z, 8 + halfWidth, 8 + halfDepth),
				at(x, y, -z, 8 + halfWidth, 8 - halfDepth), at(-x, y, -z, 8 - halfWidth, 8 - halfDepth));
	}

	/** One side of the four: the end of an arm, the inner corner beside it, and a face of the pedestal with a quarter of its top. */
	private static List<Quad> side() {
		double arm = 2.0 * PIXEL;
		double low = BASE_BOTTOM - BASE_TOP;
		double pedestal = PEDESTAL_TOP - BASE_TOP;
		return List.of(
				new Quad(at(-arm, low, BASE_REACH, 6, 1), at(arm, low, BASE_REACH, 10, 1), at(arm, 0.0, BASE_REACH, 10, 0), at(-arm, 0.0, BASE_REACH, 6, 0)),
				new Quad(at(arm, low, BASE_REACH, 1, 1), at(arm, low, arm, 0, 1), at(arm, 0.0, arm, 0, 0), at(arm, 0.0, BASE_REACH, 1, 0)),
				new Quad(at(arm, low, arm, 2, 1), at(BASE_REACH, low, arm, 1, 1), at(BASE_REACH, 0.0, arm, 1, 0), at(arm, 0.0, arm, 2, 0)),
				new Quad(at(-PEDESTAL_REACH, 0.0, PEDESTAL_REACH, 9, 8), at(PEDESTAL_REACH, 0.0, PEDESTAL_REACH, 11, 8),
						at(PEDESTAL_REACH, pedestal, PEDESTAL_REACH, 11, 10), at(-PEDESTAL_REACH, pedestal, PEDESTAL_REACH, 9, 10)),
				new Quad(at(-PEDESTAL_REACH, pedestal, PEDESTAL_REACH, 9, 8), at(PEDESTAL_REACH, pedestal, PEDESTAL_REACH, 11, 8),
						at(0.0, PEDESTAL_DIP, 0.0, 11, 10), at(0.0, PEDESTAL_DIP, 0.0, 9, 10)));
	}

	private static Vertex at(double x, double y, double z, int pixelU, int pixelV) {
		return new Vertex(x, y, z, pixelU / 16.0F, pixelV / 16.0F);
	}
}
