package com.goodoldtimes.redpower.wiring;

/**
 * The geometry of the wires of RedPower 2 as masks of connection places: 24 edges and 6 centres per cell, numbered as
 * {@link SignalNode} says. No Minecraft class.
 *
 * <p>Covers come as plain numbers, a mask of the places of {@code com.goodoldtimes.redpower.micro.Micro}: 0-5 the
 * covers on the faces, 6-13 the corners, 14-25 the strips, 26-28 the columns.
 */
public final class WireMask {
	/** The directions in which a wire lying on a face leaves its cell, by turn. */
	public static final int[][] TOWARDS = {{2, 3, 4, 5}, {2, 3, 4, 5}, {0, 1, 4, 5}, {0, 1, 4, 5}, {0, 1, 2, 3}, {0, 1, 2, 3}};
	public static final int PLACES = 30;
	/** The first of the six centres: a place below it is an edge. */
	public static final int CENTRES = 24;
	public static final int ALL_EDGES = (1 << CENTRES) - 1;
	public static final int ALL_CENTRES = 0b111111 << CENTRES;

	private static final int FACES = 0b111111;
	private static final int FIRST_STRIP = 14;
	/** The two faces between which each strip lies, in the order of the places of {@code Micro}. */
	private static final int[][] STRIPS = {{0, 2}, {0, 3}, {0, 4}, {0, 5}, {2, 4}, {3, 4}, {2, 5}, {3, 5}, {1, 2}, {1, 3}, {1, 4}, {1, 5}};
	/**
	 * The pieces of a cell that stop a wire lying on each face from turning around a corner through it, besides the
	 * cover on the side it comes from: the cover on that same face and, on four of the faces, a few corners and strips
	 * that have nothing to do with the turn. The original folds the places of all its pieces over the faces and these
	 * fall there; a strip on the very edge the wire turns around mostly closes nothing.
	 */
	private static final int[] CLOSED_BY = {1, 1 << 1, 1 << 2 | 1 << 8, 1 << 3 | 1 << 9, 1 << 4 | 1 << 10 | 1 << 16, 1 << 5 | 1 << 11 | 1 << 17};

	private static final int[] TOWARD = new int[6];

	static {
		for (int face = 0; face < 6; face++) {
			TOWARD[face] = 1 << CENTRES + face;
		}
		for (int edge = 0; edge < CENTRES; edge++) {
			TOWARD[towards(edge)] |= 1 << edge;
		}
	}

	private WireMask() {
	}

	/** The edge of a wire lying on {@code face} that leaves toward {@code towards}. */
	public static int edge(int face, int towards) {
		for (int turn = 0; turn < 4; turn++) {
			if (TOWARDS[face][turn] == towards) {
				return face * 4 + turn;
			}
		}
		throw new IllegalArgumentException("a wire on face " + face + " does not leave toward " + towards);
	}

	/** The direction in which a place leaves the cell. */
	public static int towards(int place) {
		return place < CENTRES ? TOWARDS[place / 4][place % 4] : place - CENTRES;
	}

	/** Every place, edge or centre, that leaves the cell in a direction. */
	public static int toward(int direction) {
		return TOWARD[direction];
	}

	/** The four edges of a wire lying on a face. */
	public static int edgesOn(int face) {
		return 0b1111 << face * 4;
	}

	/** The place of the neighbour in the direction of {@code place} that meets it. */
	public static int straight(int place) {
		return place ^ 1;
	}

	/**
	 * The edge that meets {@code edge} around the outer corner: the wire there lies on the other side of the same block,
	 * in the cell reached by going {@code towards(edge)} and then toward the face on which {@code edge} lies.
	 */
	public static int around(int edge) {
		return edge(towards(edge) ^ 1, edge / 4 ^ 1);
	}

	/**
	 * The places on which a wire accepts a connection.
	 *
	 * @param faces the faces on which it lies, as a mask
	 * @param jacketed whether it also crosses the middle of the cell inside a jacket
	 * @param covers the places of the cell taken by pieces, as a mask
	 * @param hollow the faces whose cover is hollow, of any thickness, as a mask
	 * @param half the faces whose cover is hollow and four eighths thick, as a mask
	 */
	public static int offered(WireKind kind, int faces, boolean jacketed, int covers, int hollow, int half) {
		int places = 0;
		for (int face = 0; face < 6; face++) {
			if (has(faces, face)) {
				places |= edgesOn(face);
			}
		}
		for (int face = 0; face < 6; face++) {
			if (has(covers, face)) {
				places &= ~(TOWARD[face] & ALL_EDGES);
			}
		}
		for (int strip = 0; strip < STRIPS.length; strip++) {
			if (has(covers, FIRST_STRIP + strip)) {
				int a = STRIPS[strip][0];
				int b = STRIPS[strip][1];
				places &= ~(1 << edge(a, b) | 1 << edge(b, a));
			}
		}
		if (jacketed && kind.jacketable()) {
			places |= ALL_CENTRES & ~((covers & ~hollow & FACES) << CENTRES);
			for (int face = 0; face < 6; face++) {
				if (has(covers & half, face)) {
					// Leaves only the axis of the cover: the other four ways out and every wire on a face are cut.
					places &= 0b11 << CENTRES + (face & ~1);
				}
			}
		}
		if (kind.touchesSupport()) {
			places |= (faces & FACES) << CENTRES;
		}
		return places;
	}

	/**
	 * Whether the pieces of a cell stop a wire from turning around a corner through it. It is asked once from each end
	 * and the two answers may differ when the cell holds strips or corners: then only one of the wires reads the other.
	 *
	 * @param covers the places of that cell taken by pieces, as a mask
	 * @param face the face on which the wire that asks lies, in its own cell
	 * @param towards the direction in which it enters that cell
	 */
	public static boolean closesCorner(int covers, int face, int towards) {
		return has(covers, towards ^ 1) || (covers & CLOSED_BY[face]) != 0;
	}

	/**
	 * Whether a lit wire gives weak power to the block on {@code side}: an offered place toward it is enough, joined or
	 * not.
	 *
	 * @param faces the faces on which the wire lies, as a mask
	 * @param offered its places, as {@link SignalNode#offered}
	 */
	public static boolean weakTo(WireKind kind, int faces, int offered, int side) {
		return strongTo(kind, faces, offered, side) || kind.powersSides() && (offered & TOWARD[side]) != 0;
	}

	/** Whether a lit wire gives strong power to the block on {@code side}; the parameters are those of {@link #weakTo}. */
	public static boolean strongTo(WireKind kind, int faces, int offered, int side) {
		if (kind == WireKind.ARRAY) {
			return (offered & TOWARD[side]) != 0;
		}
		return kind.touchesSupport() && has(faces, side) && (offered & edgesOn(side)) != 0;
	}

	private static boolean has(int mask, int bit) {
		return (mask >> bit & 1) != 0;
	}
}
