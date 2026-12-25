package com.goodoldtimes.redpower.logic;

/**
 * The four sides of a part that lies on a face of its cell, and where they point in the world. No Minecraft class.
 *
 * <p>A local side is one bit, named for a part on the floor that looks ahead to its output. A face is 0-5 = down, up,
 * north, south, west, east. Rotation 0 looks east on the floor and on the ceiling and up on a wall; each rotation more
 * is a quarter turn clockwise, seen by who looks at the part.
 */
public final class FaceFrame {
	public static final int RIGHT = 1;
	public static final int BACK = 2;
	public static final int LEFT = 4;
	public static final int FRONT = 8;
	public static final int ALL = RIGHT | BACK | LEFT | FRONT;

	/** Per face, the four faces around it, clockwise from the front of rotation 0. */
	private static final int[][] AROUND = {
			{5, 3, 4, 2}, {5, 2, 4, 3}, {1, 5, 0, 4}, {1, 4, 0, 5}, {1, 2, 0, 3}, {1, 3, 0, 2}};

	private FaceFrame() {
	}

	/** The world face one local side points to, for a part on {@code face} turned by {@code rotation} (0-3). */
	public static int worldFace(int face, int rotation, int local) {
		// The bits go clockwise from the right, and the front, the last of them, starts the ring.
		return AROUND[face][rotation + Integer.numberOfTrailingZeros(local) + 1 & 3];
	}

	/**
	 * The connection places of a set of local sides. A place is bit {@code face * 4 + turn}: an edge of the face the
	 * part lies on, and the turn counts the four faces around it in the order of their numbers.
	 */
	public static int places(int face, int rotation, int locals) {
		int places = 0;
		for (int local = RIGHT; local <= FRONT; local <<= 1) {
			if ((locals & local) != 0) {
				int towards = worldFace(face, rotation, local);
				int turn = towards / 2 > face / 2 ? towards - 2 : towards;
				places |= 1 << face * 4 + turn;
			}
		}
		return places;
	}
}
