package com.goodoldtimes.redpower.micro;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

/**
 * The whole microblock rule of RedPower 2 as data plus one engine: the 31 shapes, the 29 places, what
 * fits with what, where a click puts a part, and the crafting. No Minecraft class.
 * Spec: {@code docs/modpack/redpower-2-microblocos.md}; {@code tools/oracle/run.sh microblocks} runs it
 * beside the original.
 */
public final class Micro {
	/** The five kinds of piece. */
	public enum Family { COVER, HOLLOW, CORNER, STRIP, COLUMN }

	/** A shape: its family and its thickness in eighths (a column: half its side, in eighths). */
	public record Shape(Family family, int eighths) {
		/** The text form saved in worlds: {@code cover_1} to {@code column_3}. */
		public String name() {
			return family.name().toLowerCase(Locale.ROOT) + "_" + eighths;
		}

		/** The shape of a text form; null for a text that is none of the 31. */
		public static @Nullable Shape parse(String text) {
			for (Shape shape : SHAPES) {
				if (shape.name().equals(text)) {
					return shape;
				}
			}
			return null;
		}
	}

	/** The 31 shapes, by family and then by thickness. */
	public static final List<Shape> SHAPES = shapes();

	private Micro() {
	}

	private static List<Shape> shapes() {
		List<Shape> shapes = new ArrayList<>();
		for (Family f : Family.values()) {
			for (int q = 1; q <= (f == Family.COLUMN ? 3 : 7); q++) {
				shapes.add(new Shape(f, q));
			}
		}
		return List.copyOf(shapes);
	}

	// ---- places: 0-5 faces (y- y+ z- z+ x- x+), 6-13 corners, 14-25 edges, 26-28 columns (y z x) ----
	public static final int PLACES = 29;
	/** The two faces each edge lies on: the only table of the geometry. */
	private static final int[][] EDGE = {{0, 2}, {0, 3}, {0, 4}, {0, 5}, {2, 4}, {3, 4}, {2, 5}, {3, 5}, {1, 2}, {1, 3}, {1, 4}, {1, 5}};
	/** Axis (face / 2) of each bit of a corner number. */
	private static final int[] CORNER_AXIS = {1, 2, 0};

	/** Faces a place touches, as a mask; a column touches none. */
	public static int faces(int place) {
		if (place < 6) return 1 << place;
		if (place < 14) {
			int m = 0;
			for (int bit = 0; bit < 3; bit++) m |= 1 << (CORNER_AXIS[bit] * 2 + ((place - 6) >> bit & 1));
			return m;
		}
		return place < 26 ? 1 << EDGE[place - 14][0] | 1 << EDGE[place - 14][1] : 0;
	}

	private static final int[] CORNERS = new int[PLACES]; // corners a place covers
	private static final int[] EDGES = new int[PLACES];   // edges a place covers
	static {
		for (int p = 0; p < 26; p++) {
			for (int c = 0; c < 8; c++) if ((faces(6 + c) & faces(p)) == faces(p)) CORNERS[p] |= 1 << c;
			for (int e = 0; e < 12; e++) if ((faces(14 + e) & faces(p)) == faces(p)) EDGES[p] |= 1 << e;
		}
	}

	/** The family that goes in a place; on a face, the hollow cover or the full one. */
	public static Family familyAt(int place, boolean hollow) {
		return place < 6 ? hollow ? Family.HOLLOW : Family.COVER : place < 14 ? Family.CORNER : place < 26 ? Family.STRIP : Family.COLUMN;
	}

	// ---- what fits: one pass per (thickness, how strict), in the original's order ----
	private enum Pass { THICK, PLAIN, HOLLOW, THIN_HOLLOW }

	/** Groups of places of which any two may not add up to more than a block. */
	private static final int[][] OPPOSED = {{14, 15, 22, 23}, {16, 17, 24, 25}, {18, 19, 20, 22}, // 22, not 21: the original's slip, kept
			{6, 7, 8, 9}, {10, 11, 12, 13}, {6, 8, 10, 12}, {7, 9, 11, 13}, {6, 7, 10, 11}, {8, 9, 12, 13}};

	/** Whether the parts ({@code parts[place]}, null = none) fit together with the wires on {@code wires} faces. */
	public static boolean fits(@Nullable Shape[] parts, int wires, boolean jacket) {
		int[] q = new int[PLACES];
		for (int p = 0; p < PLACES; p++) q[p] = parts[p] == null ? 0 : parts[p].eighths();
		return !impinges(q) && new Filling(parts, wires, jacket).fits();
	}

	private static boolean impinges(int[] q) {
		for (int f = 0; f < 6; f += 2) if (q[f] + q[f + 1] > 8) return true;
		for (int[] group : OPPOSED)
			for (int a = 0; a < 4; a++) for (int b = a + 1; b < 4; b++) if (q[group[a]] + q[group[b]] > 8) return true;
		for (int p = 0; p < 26; p++) {
			if (q[p] == 0 || p >= 6 && p < 14) continue;
			for (int s = 6; s < (p < 6 ? 26 : 14); s++) { // smaller pieces: corners, and for a face the edges too
				boolean on = (faces(s) & faces(p)) == faces(p);
				boolean against = p >= 14 || s < 14 ? !on : (faces(s) & 1 << (p ^ 1)) != 0;
				if (against && q[p] + q[s] > 8 || on && q[s] > 0 && q[s] < q[p]) return true;
			}
		}
		for (int c = 26; c < 29; c++) {
			if (q[c] == 0) continue;
			for (int s = 0; s < 26; s++) if ((s >= 6 || s >> 1 != c - 26) && q[c] + q[s] > 4) return true;
		}
		return false;
	}

	private static final class Filling {
		final @Nullable Shape[] parts;
		final int wires;
		final boolean jacket;
		int filled;   // corners filled by thick parts
		int corners;  // corners taken by any part
		int hollow;   // corners taken by hollow covers
		int edges;    // edges taken

		Filling(@Nullable Shape[] parts, int wires, boolean jacket) {
			this.parts = parts;
			this.wires = wires;
			this.jacket = jacket;
		}

		boolean fits() {
			for (int q : new int[] {7, 6, 5, 4}) if (!solids(Pass.THICK, q)) return false;
			corners = filled;
			if (!solids(Pass.PLAIN, 3)) return false;
			if ((parts[26] != null || parts[27] != null || parts[28] != null) && (jacket || wires != 0)) return false;
			if (wiresMeet(corners) || !solids(Pass.PLAIN, 2)) return false;
			if (jacket && (corners != 0 || edges != 0)) return false;
			for (int q : new int[] {7, 6, 5, 3, 4}) if (!pass(Pass.HOLLOW, 0, 6, Family.HOLLOW, q)) return false;
			if (wiresMeet(hollow)) return false;
			if (!pass(Pass.HOLLOW, 0, 6, Family.HOLLOW, 2) || !pass(Pass.THIN_HOLLOW, 0, 6, Family.HOLLOW, 1)) return false;
			if (!solids(Pass.PLAIN, 1)) return false;
			for (int e = 14; e < 26; e++) if (parts[e] != null && (wires & faces(e)) == faces(e)) return false;
			return true;
		}

		private boolean wiresMeet(int mask) {
			for (int f = 0; f < 6; f++) if ((wires & 1 << f) != 0 && (mask & CORNERS[f]) != 0) return true;
			return false;
		}

		/** Faces, then edges, then corners of one thickness. */
		private boolean solids(Pass how, int q) {
			return pass(how, 0, 6, Family.COVER, q) && pass(how, 14, 26, Family.STRIP, q) && pass(how, 6, 14, Family.CORNER, q);
		}

		private boolean pass(Pass how, int from, int to, Family family, int q) {
			int newCorners = 0;
			int newEdges = 0;
			for (int p = from; p < to; p++) {
				if (parts[p] == null || parts[p].family() != family || parts[p].eighths() != q) continue;
				int c = CORNERS[p];
				int e = EDGES[p];
				boolean bad = switch (how) {
					case THICK -> (filled & c) != 0;
					case PLAIN -> family == Family.CORNER ? (corners & c) != 0
							: (filled & c) == c || family == Family.STRIP && (edges & e) != 0;
					case HOLLOW, THIN_HOLLOW -> (corners & c) != 0 || (edges & e) != 0;
				};
				if (bad) return false;
				if (how == Pass.THIN_HOLLOW) { // thin hollow covers do not see each other
					newCorners |= c;
					newEdges |= e;
					continue;
				}
				if (how == Pass.THICK) filled |= c; else corners |= c;
				if (how == Pass.HOLLOW) hollow |= c;
				edges |= e;
			}
			corners |= newCorners;
			edges |= newEdges;
			return true;
		}
	}

	// ---- where a click puts a part ----
	/** A place to try: in the clicked block, or in the one its face looks at. */
	public record Try(boolean next, int place) { }

	/** Places to try in order; {@code x, y, z} is the point clicked inside the block, {@code hit} the part hit (-1: none). */
	public static List<Try> tries(Family family, int face, double x, double y, double z, int hit) {
		boolean outside = hit < 26 ? hit < 0 || (faces(hit) & 1 << (face ^ 1)) == 0 : hit <= 29;
		int side = side(face, x - 0.5, y - 0.5, z - 0.5);
		List<Try> tries = new ArrayList<>();
		switch (family) {
			case COVER, HOLLOW -> {
				if (side != face) {
					if (!outside) tries.add(new Try(false, side));
					tries.add(new Try(true, side));
				} else {
					if (!outside) tries.add(new Try(false, face ^ 1));
					tries.add(new Try(false, face));
					if (outside) tries.add(new Try(true, face ^ 1));
				}
			}
			case CORNER -> {
				int near = (z > 0.5 ? 1 : 0) | (x > 0.5 ? 2 : 0) | (y > 0.5 ? 4 : 0);
				int bit = new int[] {4, 1, 2}[face >> 1];
				near = (face & 1) == 0 ? near & ~bit : near | bit;
				tries.add(new Try(outside, 6 + (near ^ bit)));
				if (!outside) tries.add(new Try(false, 6 + near));
			}
			case STRIP -> {
				if (side != face) {
					tries.add(new Try(outside, edge(side, face ^ 1)));
					if (!outside) tries.add(new Try(false, edge(side, face)));
				}
			}
			case COLUMN -> {
				if (side == face) tries.add(new Try(outside, 26 + (face >> 1)));
			}
		}
		return tries;
	}

	private static int edge(int a, int b) {
		for (int e = 14; e < 26; e++) if (faces(e) == (1 << a | 1 << b)) return e;
		throw new IllegalArgumentException(a + " " + b);
	}

	/** The face a click aims at: the clicked one in the middle half, else the nearest of its four neighbours. */
	private static int side(int face, double x, double y, double z) {
		int axisA = face < 2 ? 1 : 0;
		int axisB = face < 4 ? 2 : 1;
		double[] by = {y, z, x};
		double a = by[axisA];
		double b = by[axisB];
		if (Math.abs(a) < 0.25 && Math.abs(b) < 0.25) return face;
		return a > b ? a > -b ? axisA * 2 + 1 : axisB * 2 : a > -b ? axisB * 2 + 1 : axisA * 2;
	}

	// ---- crafting; a full block is (null shape) ----
	/** {@code count} of {@code shape} (null: the full block). */
	public record Result(@Nullable Shape shape, int count) { }

	/** Cut by a saw above or below the piece ({@code across} false) or beside it (true); null: no recipe. */
	public static @Nullable Result cut(@Nullable Shape piece, boolean across) {
		if (piece == null) return across ? null : new Result(new Shape(Family.COVER, 4), 2);
		Family f = piece.family();
		int q = piece.eighths();
		if (across) {
			return f == Family.COVER ? new Result(new Shape(Family.STRIP, q), 2)
					: f == Family.STRIP ? new Result(new Shape(Family.CORNER, q), 2) : null;
		}
		return (f == Family.COVER || f == Family.HOLLOW) && q % 2 == 0 ? new Result(new Shape(f, q / 2), 2) : null;
	}

	/**
	 * Two or more pieces of one family and material; null: no recipe.
	 *
	 * @param sum the eighths of all the pieces together
	 * @param eighths the thickness of the first piece
	 * @param ring eight equal ones around an empty middle
	 */
	public static @Nullable Result join(Family family, int count, int sum, int eighths, boolean ring) {
		// Only the thinnest: the original looks the piece up by the wrong number, so the other six give nothing.
		if (ring && family == Family.COVER && eighths == 1) return new Result(new Shape(Family.HOLLOW, 1), 8);
		return switch (family) {
			case COVER, HOLLOW -> sum > 8 ? null : new Result(sum == 8 ? null : new Shape(family, sum), 1);
			case STRIP -> doubling(sum, 2, Family.COVER);
			case CORNER -> count == 2 ? sum == 2 || sum == 4 || sum == 8 ? new Result(new Shape(Family.STRIP, sum / 2), 1) : null
					: doubling(sum, 4, Family.COVER);
			case COLUMN -> null;
		};
	}

	/** Only 1, 2, 4 and 8 eighths come out of joined strips and corners: the original has no 3, 5, 6 or 7. */
	private static @Nullable Result doubling(int sum, int per, Family out) {
		int q = sum / per;
		if (sum % per != 0 || q > 8 || Integer.bitCount(q) != 1) return null;
		return new Result(q == 8 ? null : new Shape(out, q), 1);
	}

	/** A piece alone on the table: strip of 2, 4 or 6 eighths to column and back; null: no recipe. */
	public static @Nullable Result turn(Shape piece) {
		if (piece.family() == Family.STRIP && piece.eighths() % 2 == 0) return new Result(new Shape(Family.COLUMN, piece.eighths() / 2), 1);
		return piece.family() == Family.COLUMN ? new Result(new Shape(Family.STRIP, piece.eighths() * 2), 1) : null;
	}
}
