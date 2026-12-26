package com.goodoldtimes.redpower.machine;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.redpower.micro.MicroGeometry;
import com.goodoldtimes.redpower.micro.MicroGeometry.Box;
import com.goodoldtimes.redpower.micro.MicroGeometry.Corner;

/**
 * How a tube is drawn, in the world and as an item, and where an item on its way through it is seen. No Minecraft class.
 * Spec: {@code docs/modpack/redpower-2-tubos.md}; {@code tools/oracle/run.sh redpower-tube-draw} runs it beside the
 * original.
 *
 * <p>The wall of a tube has holes, so it is drawn from both sides. The paint is a second coat over the same boxes, and
 * goes after them.
 */
public final class TubeShape {
	/**
	 * A face to draw.
	 *
	 * @param face where it looks (y- y+ z- z+ x- x+)
	 * @param tile on the sheet, counted by rows
	 * @param paint 0 for none, 1-16 for the colour the tile is multiplied by
	 * @param shade the share of the light it has, 0 to 1
	 * @param corners as {@link MicroGeometry#corner} orders them; u and v go from 0 to 1 over ONE tile
	 */
	public record Side(int face, int tile, int paint, float shade, List<Corner> corners) {
		/** What the tile is multiplied by, 0xAARRGGBB: the light of the face, and its paint. */
		public int colour() {
			int rgb = paint == 0 ? WHITE : rgbOf(paint);
			return 0xFF << 24 | lit(rgb >> 16) << 16 | lit(rgb >> 8) << 8 | lit(rgb);
		}

		private int lit(int channel) {
			return Math.round(shade * (channel & 0xFF));
		}
	}

	/** A box and the faces of it that are drawn. */
	public record Piece(Box box, List<Side> sides) {
	}

	/** A place in the block, 0 to 1. */
	public record Place(float x, float y, float z) {
	}

	/** Tiles in a row of the sheet. */
	public static final int SHEET = 16;

	private static final int WHITE = 0xFFFFFF;
	/** Of the colours 1 to 16, written by hand: the oracle case compares each with the original. */
	private static final int[] PAINTS = {0xFFFFFF, 0xFF8000, 0xFF00FF, 0x6C80FF, 0xFFFF00, 0x00FF00, 0xFF6480, 0x535353, 0x939393, 0x00FFFF, 0x8000FF,
			0x0000FF, 0x4F2700, 0x008000, 0xFF0000, 0x1F1F1F};

	private static final int ALL = MicroGeometry.ALL_FACES;
	private static final int[] STRAIGHT = {0b000011, 0b001100, 0b110000};
	private static final float LOW = 0.25F;
	private static final float HIGH = 0.75F;
	/** The inner wall of the item stands a little inside the outer one. */
	private static final float INNER = 0.01F;

	private static final int PLAIN_SIDE = 64;
	private static final int PLAIN_END = 65;
	/** The first of four tiles, by glow. */
	private static final int REDSTONE_SIDE = 68;
	private static final int REDSTONE_END = 72;
	private static final int RESTRICTION_SIDE = 76;
	private static final int RESTRICTION_END = 77;
	/** The band of paint on the centre; the next tile is the one along an arm. */
	private static final int PAINT = 66;
	private static final int RESTRICTION_PAINT = 78;
	private static final int MARK = 3;

	// How the tile is turned on each face, one octal digit per face, y- the last: 1 mirrors u, 2 mirrors v, 4 then swaps them.
	private static final int AS_IT_IS = 0;
	private static final int CENTRE = 067;
	/** Along y, z and x. */
	private static final int[] ALONG = {03355, 0550055, 0555500};

	private static final float[] LIGHT = {0.5F, 1, 0.8F, 0.8F, 0.6F, 0.6F};
	private static final float[] FULL_LIGHT = {1, 1, 1, 1, 1, 1};

	/** What an item with no extra speed moves in a tick, as {@link TubeItem#advance} has it. */
	private static final int SPEED = 16;

	private TubeShape() {
	}

	/** What a paint, 1-16 in the order of the dyes, multiplies white by, 0xRRGGBB; the screens of the machines show the same. */
	public static int rgbOf(int paint) {
		return PAINTS[paint - 1];
	}

	/**
	 * What to draw of a tube in the world, in drawing order. A tube joined to nothing shows no paint, as in the original.
	 *
	 * @param joined the joined sides, as a mask
	 * @param paint 0 for none, 1-16
	 * @param glow of a redstone tube, 0-3
	 */
	public static List<Piece> pieces(TubeKind kind, int joined, int paint, int glow) {
		List<Piece> pieces = new ArrayList<>();
		coat(pieces, joined, side(kind, glow), end(kind, glow), 0, CENTRE);
		if (paint > 0 && joined != 0) {
			int band = kind == TubeKind.RESTRICTION ? RESTRICTION_PAINT : PAINT;
			// The original leaves the centre turned as the last arm it drew.
			int last = 31 - Integer.numberOfLeadingZeros(joined);
			coat(pieces, joined, band + 1, band, paint, ALONG[last / 2]);
		}
		return pieces;
	}

	/** What to draw of a tube as an item: a piece that goes from the floor to the ceiling, closed. */
	public static List<Piece> itemPieces(TubeKind kind) {
		int[] tiles = new int[6];
		for (int face = 0; face < 6; face++) {
			// The restriction tube has the plain ends here, as in the original.
			tiles[face] = face >= 2 ? side(kind, 0) : kind == TubeKind.RESTRICTION ? PLAIN_END : end(kind, 0);
		}
		Box outer = new Box(LOW, 0, LOW, HIGH, 1, HIGH);
		Box inner = new Box(LOW + INNER, INNER, LOW + INNER, HIGH - INNER, 1 - INNER, HIGH - INNER);
		List<Side> outside = new ArrayList<>();
		sides(outside, outer, ALL, tiles, 0, AS_IT_IS, LIGHT);
		List<Side> inside = new ArrayList<>();
		sides(inside, insideOut(inner), ALL, tiles, 0, AS_IT_IS, LIGHT);
		return List.of(new Piece(outer, List.copyOf(outside)), new Piece(inner, List.copyOf(inside)));
	}

	/** The mark around an item painted 1-16, for an item in the middle of the block. */
	public static Piece mark(int colour) {
		Box box = new Box(LOW + INNER, LOW + INNER, LOW + INNER, HIGH - INNER, HIGH - INNER, HIGH - INNER);
		List<Side> sides = new ArrayList<>();
		sides(sides, box, ALL, all(MARK), colour, AS_IT_IS, FULL_LIGHT);
		return new Piece(box, List.copyOf(sides));
	}

	/**
	 * Where the middle of an item is, {@code partialTick} after its last tick: on the line from the face it came in by to
	 * the centre, then from the centre to the face it leaves by, and never past the end of its half.
	 */
	public static Place place(TubeItem<?> item, float partialTick) {
		float progress = Math.min(TubeItem.HALF, item.progress + (item.power + SPEED) * partialTick);
		float half = progress / TubeItem.HALF * 0.5F;
		float away = item.scheduled ? half : 0.5F - half;
		float along = 0.5F + (item.side % 2 == 1 ? away : -away);
		return switch (item.side / 2) {
			case 0 -> new Place(0.5F, along, 0.5F);
			case 1 -> new Place(0.5F, 0.5F, along);
			default -> new Place(along, 0.5F, 0.5F);
		};
	}

	/** The tile of a side of a tube, or of an arm. */
	private static int side(TubeKind kind, int glow) {
		return switch (kind) {
			case PNEUMATIC -> PLAIN_SIDE;
			case REDSTONE -> REDSTONE_SIDE + glow;
			case RESTRICTION -> RESTRICTION_SIDE;
		};
	}

	/** The tile of a face of the centre with no arm. */
	private static int end(TubeKind kind, int glow) {
		return switch (kind) {
			case PNEUMATIC -> PLAIN_END;
			case REDSTONE -> REDSTONE_END + glow;
			case RESTRICTION -> RESTRICTION_END;
		};
	}

	/** One piece from side to side when it goes straight on; otherwise the centre and an arm to each joined side. */
	private static void coat(List<Piece> pieces, int joined, int side, int end, int paint, int centreTurns) {
		for (int axis = 0; axis < 3; axis++) {
			if (joined == STRAIGHT[axis]) {
				pieces.add(wall(along(axis, 0, 1), ALL ^ joined, side, paint, ALONG[axis]));
				return;
			}
		}
		pieces.add(wall(new Box(LOW, LOW, LOW, HIGH, HIGH, HIGH), ALL ^ joined, end, paint, centreTurns));
		for (int face = 0; face < 6; face++) {
			if ((joined >> face & 1) != 0) {
				int axis = face / 2;
				Box arm = face % 2 == 0 ? along(axis, 0, LOW) : along(axis, HIGH, 1);
				pieces.add(wall(arm, ALL ^ STRAIGHT[axis], side, paint, ALONG[axis]));
			}
		}
	}

	/** @param axis y, z or x, as the faces are numbered */
	private static Box along(int axis, float from, float to) {
		return switch (axis) {
			case 0 -> new Box(LOW, from, LOW, HIGH, to, HIGH);
			case 1 -> new Box(LOW, LOW, from, HIGH, HIGH, to);
			default -> new Box(from, LOW, LOW, to, HIGH, HIGH);
		};
	}

	/** The walls of a box on the given faces, each seen from outside and from inside. */
	private static Piece wall(Box box, int faces, int tile, int paint, int turns) {
		List<Side> sides = new ArrayList<>();
		sides(sides, box, faces, all(tile), paint, turns, LIGHT);
		// Seen from inside, the wall below looks up: every face changes with the opposite one.
		sides(sides, insideOut(box), (faces & 0b010101) << 1 | (faces & 0b101010) >> 1, all(tile), paint, turns, LIGHT);
		return new Piece(box, List.copyOf(sides));
	}

	private static Box insideOut(Box box) {
		return new Box(box.x1(), box.y1(), box.z1(), box.x0(), box.y0(), box.z0());
	}

	private static int[] all(int tile) {
		return new int[] {tile, tile, tile, tile, tile, tile};
	}

	private static void sides(List<Side> sides, Box box, int faces, int[] tiles, int paint, int turns, float[] light) {
		for (int face = 0; face < 6; face++) {
			if ((faces >> face & 1) == 0) {
				continue;
			}
			List<Corner> corners = new ArrayList<>();
			for (int i = 0; i < 4; i++) {
				corners.add(turned(MicroGeometry.corner(box, face, i), face, turns >> face * 3 & 7));
			}
			sides.add(new Side(face, tiles[face], paint, light[face], List.copyOf(corners)));
		}
	}

	/** The original lays a tile on the floor and the ceiling a quarter turned from how the game does, then mirrors and swaps. */
	private static Corner turned(Corner at, int face, int turn) {
		float u = face < 2 ? at.v() : at.u();
		float v = face < 2 ? 1 - at.u() : at.v();
		u = (turn & 1) != 0 ? 1 - u : u;
		v = (turn & 2) != 0 ? 1 - v : v;
		return (turn & 4) != 0 ? new Corner(at.x(), at.y(), at.z(), v, u) : new Corner(at.x(), at.y(), at.z(), u, v);
	}
}
