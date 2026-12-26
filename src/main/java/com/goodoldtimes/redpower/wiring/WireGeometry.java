package com.goodoldtimes.redpower.wiring;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.redpower.micro.MicroGeometry;
import com.goodoldtimes.redpower.micro.MicroGeometry.Box;
import com.goodoldtimes.redpower.micro.MicroGeometry.Corner;

/**
 * How a wire of RedPower 2 is drawn: the boxes, which tile of the sheet each face shows, how the tile is turned there
 * and how light the face is. No Minecraft class. {@code tools/oracle/run.sh redpower-wire-draw} runs it beside the
 * original.
 *
 * <p>Works in the frame of a wire lying on the floor, where the joined edges are z- z+ x- x+ (bits 0 to 3), and turns
 * the result to the face it lies on. The boxes of a face do not overlap; the original draws the same surfaces with
 * boxes that share volume.
 *
 * <p>The quirks kept: the side against the support is not drawn in the world, so it is missing through glass; a wire
 * joined to nothing is a short line along one axis; the light of a face goes by the face the wire lies on, not by
 * the compass; the material of a jacket is turned a quarter on its top and bottom.
 *
 * <p>Not drawn: the margin of a thousandth of a tile inside each tile, which is left to who draws. The original's
 * height of 0.188 is 3 sixteenths here, and while a block is being broken it cracks the covers alone, never the wire.
 */
public final class WireGeometry {
	/** What a face shows. */
	public enum Look {
		/** The long side of a straight wire. */
		SIDE,
		/** The wire cut across, at an end, and the top of a junction. */
		CUT,
		/** What surrounds a junction. */
		JUNCTION,
		/** The material of the jacket. */
		JACKET,
		/** The wire seen at an open end of the jacket. */
		JACKET_END
	}

	/**
	 * A face to draw.
	 *
	 * @param face where it looks (y- y+ z- z+ x- x+)
	 * @param shade the share of the light it has, 0 to 1
	 * @param corners as {@link MicroGeometry#corner} orders them; u and v go from 0 to 1 over ONE tile
	 */
	public record Side(int face, Look look, float shade, List<Corner> corners) {
	}

	/** A box and the faces of it that are drawn. The tip that turns an outer corner lies outside the block. */
	public record Piece(Box box, List<Side> sides) {
	}

	/** Tiles in a row of the sheet. */
	public static final int SHEET = 16;

	private static final int ALL = MicroGeometry.ALL_FACES;
	private static final int BOTTOM = 1;
	private static final int TOP = 1 << 1;
	/** For each face it lies on, where the faces y- y+ z- z+ x- x+ of a wire on the floor go. */
	private static final int[][] TURNED = {{0, 1, 2, 3, 4, 5}, {1, 0, 3, 2, 4, 5}, {2, 3, 4, 5, 0, 1}, {3, 2, 5, 4, 0, 1}, {4, 5, 3, 2, 0, 1},
			{5, 4, 2, 3, 0, 1}};
	/** The faces on which the original mirrors the tiles that run along x. */
	private static final int MIRRORED = 1 << 1 | 1 << 2 | 1 << 4;

	// How the tile is turned on each face, one octal digit per face, y- the last: 1 mirrors u, 2 mirrors v, 4 then swaps them.
	private static final int AS_IT_IS = 0;
	private static final int ALONG_Z = 0651050;
	private static final int ALONG_X = 0105600;
	private static final int ALONG_X_MIRRORED = 0016530;
	private static final int CENTRE = 0655600;
	private static final int CENTRE_MIRRORED = 0656510;
	private static final int BEND_Z = 0220000;
	private static final int[] BEND_X = {03300, 02200};
	private static final int TIP_Z = 0113054;
	private static final int[] TIP_X = {0000003, 0311101};
	private static final int[] TIP_X_MIRRORED = {0131132, 0000030};
	private static final int ITEM_JACKET = 067;

	private static final float[] LIGHT = {0.5F, 1, 0.7F, 0.7F, 0.7F, 0.7F};
	private static final float[] FULL_LIGHT = {1, 1, 1, 1, 1, 1};
	private static final float TIP_LIGHT = 0.7F;
	private static final int OPAQUE = 0xFF000000;
	private static final int FULL_STRENGTH = 255;

	/** Where a line joined to nothing begins and ends. */
	private static final float SHORT = 0.26F;
	private static final float LOW = 0.25F;
	private static final float HIGH = 0.75F;
	/** How far the item of a bare wire is raised, to stand in the middle of its slot. */
	private static final float RAISED = 0.3F;

	private WireGeometry() {
	}

	/**
	 * What to draw of a wire in the world.
	 *
	 * @param faces the faces it lies on, as a mask
	 * @param connected the places joined straight, as {@link WireMask} numbers them
	 * @param connectedOutside the edges joined around an outer corner
	 * @param jacket whether it also crosses the middle inside a jacket
	 */
	public static List<Piece> boxes(int widthSixteenths, int heightSixteenths, int faces, int connected, int connectedOutside, boolean jacket) {
		List<Piece> pieces = new ArrayList<>();
		for (int face = 0; face < 6; face++) {
			if (has(faces, face)) {
				new Lying(pieces, face, widthSixteenths, heightSixteenths).draw(faces, connected | connectedOutside, connectedOutside);
			}
		}
		if (jacket) {
			jacket(pieces, (connected | connectedOutside) >> WireMask.CENTRES & ALL | faces, AS_IT_IS, LIGHT);
		}
		return pieces;
	}

	/** What to draw of a wire as an item: joined on every side, with its underside; a jacketed one is the jacket alone. */
	public static List<Piece> itemBoxes(int widthSixteenths, int heightSixteenths, boolean jacket) {
		List<Piece> pieces = new ArrayList<>();
		if (jacket) {
			jacket(pieces, ALL, ITEM_JACKET, FULL_LIGHT);
			return pieces;
		}
		new Lying(pieces, 0, widthSixteenths, heightSixteenths).lines(0b1111, 0, true);
		return pieces.stream().map(WireGeometry::raised).toList();
	}

	/**
	 * The tile that a look shows, counted by rows, on the sheet of the wires; for a ribbon cable, on the sheet of the computer.
	 *
	 * @param colour 0-15, -1 for none
	 * @param lit whether it has signal; a cable never shows it, and blue alloy has none
	 */
	public static int tile(WireKind kind, int colour, boolean lit, Look look) {
		return switch (kind) {
			case RED_ALLOY -> pick(look, 1, 2, 1, lit ? 6 : 5);
			case INSULATED -> pick(look, 16 + colour, (lit ? 48 : 32) + colour, 16 + colour, -1);
			case CABLE -> colour < 0 ? pick(look, 3, 4, 3, 7) : pick(look, 64 + colour, 80 + colour, 3, 7);
			case BLUE_ALLOY -> pick(look, 8, 9, 8, 10);
			case RIBBON -> pick(look, 1, 2, 1, -1);
			case ARRAY, BUS -> throw new IllegalArgumentException(kind + " is not drawn as a wire");
		};
	}

	private static int pick(Look look, int side, int cut, int junction, int jacketEnd) {
		int tile = switch (look) {
			case SIDE -> side;
			case CUT -> cut;
			case JUNCTION -> junction;
			case JACKET -> -1;
			case JACKET_END -> jacketEnd;
		};
		if (tile < 0) {
			throw new IllegalArgumentException(look + " is not on the sheet");
		}
		return tile;
	}

	/**
	 * What the tile is multiplied by, 0xAARRGGBB: the light of the face, and for red alloy its red alone, which goes from
	 * dark to full with the strength. The wire seen at the end of a jacket is not tinted: it has tiles of its own.
	 *
	 * @param shade the {@link Side#shade}
	 * @param strength 0-255
	 */
	public static int colour(WireKind kind, Look look, float shade, int strength) {
		if (kind == WireKind.RED_ALLOY && look != Look.JACKET && look != Look.JACKET_END) {
			return OPAQUE | Math.round(shade * red(strength) * 0xFF) << 16;
		}
		return OPAQUE | Math.round(shade * 0xFF) * 0x010101;
	}

	/** The share of red of a red alloy wire, which has no other colour. */
	public static float red(int strength) {
		return 0.3F + 0.7F * (strength / (float) FULL_STRENGTH);
	}

	/** The strength with which an item is drawn: bare red alloy is as if lit, everything else is dark. */
	public static int itemStrength(WireKind kind, boolean jacket) {
		return kind == WireKind.RED_ALLOY && !jacket ? FULL_STRENGTH : 0;
	}

	// ---- a wire on one face ----

	private static final class Lying {
		private final List<Piece> pieces;
		private final int face;
		private final boolean mirrored;
		private final float height;
		/** The two sides of the wire. */
		private final float left;
		private final float right;

		Lying(List<Piece> pieces, int face, int width, int height) {
			this.pieces = pieces;
			this.face = face;
			this.mirrored = has(MIRRORED, face);
			this.height = height / 16.0F;
			this.left = 0.5F - width / 32.0F;
			this.right = 0.5F + width / 32.0F;
		}

		void draw(int faces, int joined, int around) {
			int inside = 0;
			int arms = 0;
			int tips = 0;
			for (int arm = 0; arm < 4; arm++) {
				int towards = TURNED[face][2 + arm];
				int edge = WireMask.edge(face, towards);
				inside |= bit(faces, towards) << arm;
				arms |= bit(joined, edge) << arm;
				tips |= bit(around, edge) << arm;
			}
			lines(arms | inside, inside, false);
			// Of two wires that meet in a corner, only one draws it: a wall's, never toward z-.
			if (face >= 2) {
				bends(inside);
				tips(tips);
			}
		}

		/** The arms and what is between them; an arm toward {@code inside} stops where the wire of that wall begins. */
		void lines(int arms, int inside, boolean underside) {
			int bottom = underside ? BOTTOM : 0;
			float[] ends = new float[4];
			for (int arm = 0; arm < 4; arm++) {
				float length = has(inside, arm) ? height : has(arms, arm) ? 0 : SHORT;
				ends[arm] = arm % 2 == 0 ? length : 1 - length;
			}
			int endFaces = ~(inside << 2);
			int alongX = mirrored ? ALONG_X_MIRRORED : ALONG_X;
			if ((arms & 0b1100) == 0) {
				add(new Box(left, 0, ends[0], right, height, ends[1]), ALL & ~BOTTOM & endFaces, 0b001100, Look.SIDE, ALONG_Z, LIGHT);
				return;
			}
			if ((arms & 0b0011) == 0) {
				add(new Box(ends[2], 0, left, ends[3], height, right), ALL & ~BOTTOM & endFaces, 0b110000, Look.SIDE, alongX, LIGHT);
				return;
			}
			int centre = mirrored ? CENTRE_MIRRORED : CENTRE;
			// A side that a line runs past goes on with the tile as the line has it.
			if ((arms & 0b0011) == 0b0011) {
				centre = centre & 007777 | ALONG_Z & 0770000;
			}
			if ((arms & 0b1100) == 0b1100) {
				centre = centre & 0770077 | alongX & 007700;
			}
			add(new Box(left, 0, left, right, height, right), TOP | bottom | ~(arms << 2) & 0b111100, TOP | BOTTOM, Look.JUNCTION, centre, LIGHT);
			for (int arm = 0; arm < 4; arm++) {
				if (!has(arms, arm)) {
					continue;
				}
				float from = arm % 2 == 0 ? ends[arm] : right;
				float to = arm % 2 == 0 ? left : ends[arm];
				int cut = 1 << 2 + arm;
				int drawn = TOP | bottom | (has(inside, arm) ? 0 : cut);
				if (arm < 2) {
					add(new Box(left, 0, from, right, height, to), 0b110000 | drawn, cut, Look.JUNCTION, ALONG_Z, LIGHT);
				} else {
					add(new Box(from, 0, left, to, height, right), 0b001100 | drawn, cut, Look.JUNCTION, alongX, LIGHT);
				}
			}
		}

		/** The corner between this wire and the one of a wall beside it. */
		private void bends(int inside) {
			if (has(inside, 1)) {
				add(new Box(left, 0, 1 - height, right, height, 1), 0b110000, 0b110000, Look.SIDE, BEND_Z, LIGHT);
			}
			if (has(inside, 2)) {
				add(new Box(0, 0, left, height, height, right), 0b001100, 0b001100, Look.SIDE, BEND_X[mirrored ? 1 : 0], LIGHT);
			}
			if (has(inside, 3)) {
				add(new Box(1 - height, 0, left, 1, height, right), 0b001100, 0b001100, Look.SIDE, BEND_X[mirrored ? 0 : 1], LIGHT);
			}
		}

		/** The corner around the edge of the block it lies on, in the neighbour's cell; its end is the other wire's top. */
		private void tips(int tips) {
			if (has(tips, 1)) {
				tip(3, new Box(left, 0, 0, right, height, height), 0, 1, TIP_Z);
			}
			if (has(tips, 2)) {
				tip(4, new Box(1 - height, 0, left, 1, height, right), -1, 0, (mirrored ? TIP_X_MIRRORED : TIP_X)[0]);
			}
			if (has(tips, 3)) {
				tip(5, new Box(0, 0, left, height, height, right), 1, 0, (mirrored ? TIP_X_MIRRORED : TIP_X)[1]);
			}
		}

		/** @param end the face that looks away from the block */
		private void tip(int end, Box box, int dx, int dz, int turns) {
			float[] light = {TIP_LIGHT, 1, TIP_LIGHT, TIP_LIGHT, TIP_LIGHT, TIP_LIGHT};
			light[end] = 1;
			int sides = end < 4 ? 0b110000 : 0b001100;
			pieces.add(piece(face, box, dx, dz, TOP | BOTTOM | sides | 1 << end, BOTTOM | sides, Look.CUT, Look.SIDE, turns, light));
		}

		private void add(Box box, int faces, int cut, Look other, int turns, float[] light) {
			pieces.add(piece(face, box, 0, 0, faces, cut, Look.CUT, other, turns, light));
		}
	}

	// ---- the jacket ----

	/** @param open the faces through which the wire leaves */
	private static void jacket(List<Piece> pieces, int open, int turns, float[] light) {
		if (open == 0b000011) {
			pieces.add(jacketPiece(new Box(LOW, 0, LOW, HIGH, 1, HIGH), ALL, open, turns, light));
			return;
		}
		if (open == 0b001100) {
			pieces.add(jacketPiece(new Box(LOW, LOW, 0, HIGH, HIGH, 1), ALL, open, turns, light));
			return;
		}
		if (open == 0b110000) {
			pieces.add(jacketPiece(new Box(0, LOW, LOW, 1, HIGH, HIGH), ALL, open, turns, light));
			return;
		}
		// With one way out, or none, the wire also shows opposite: there it ends.
		int ends = open == 0 ? 0b000011 : Integer.bitCount(open) == 1 ? 1 << (Integer.numberOfTrailingZeros(open) ^ 1) : 0;
		pieces.add(jacketPiece(new Box(LOW, LOW, LOW, HIGH, HIGH, HIGH), ALL & ~open, ends, turns, light));
		for (int face = 0; face < 6; face++) {
			if (has(open, face)) {
				Box stub = switch (face) {
					case 0 -> new Box(LOW, 0, LOW, HIGH, LOW, HIGH);
					case 1 -> new Box(LOW, HIGH, LOW, HIGH, 1, HIGH);
					case 2 -> new Box(LOW, LOW, 0, HIGH, HIGH, LOW);
					case 3 -> new Box(LOW, LOW, HIGH, HIGH, HIGH, 1);
					case 4 -> new Box(0, LOW, LOW, LOW, HIGH, HIGH);
					default -> new Box(HIGH, LOW, LOW, 1, HIGH, HIGH);
				};
				pieces.add(jacketPiece(stub, ALL & ~(1 << (face ^ 1)), 1 << face, turns, light));
			}
		}
	}

	private static Piece jacketPiece(Box box, int faces, int ends, int turns, float[] light) {
		return piece(0, box, 0, 0, faces, ends, Look.JACKET_END, Look.JACKET, turns, light);
	}

	// ---- from the floor to a face ----

	/**
	 * @param box in the frame of the floor; the tile goes by it, before it is moved by {@code dx} and {@code dz}
	 * @param first the faces that show {@code firstLook}; the others show {@code otherLook}
	 */
	private static Piece piece(int lying, Box box, int dx, int dz, int faces, int first, Look firstLook, Look otherLook, int turns, float[] light) {
		Box placed = placed(lying, box, dx, dz);
		List<Side> sides = new ArrayList<>();
		for (int side = 0; side < 6; side++) {
			if (!has(faces, side)) {
				continue;
			}
			int face = TURNED[lying][side];
			List<Corner> corners = new ArrayList<>();
			for (int i = 0; i < 4; i++) {
				Corner at = MicroGeometry.corner(placed, face, i);
				float x = back(lying, 5, at) - dx;
				float y = back(lying, 1, at);
				float z = back(lying, 3, at) - dz;
				corners.add(textured(at, side, x, y, z, turns >> side * 3 & 7));
			}
			sides.add(new Side(face, has(first, side) ? firstLook : otherLook, light[side], List.copyOf(corners)));
		}
		return new Piece(placed, List.copyOf(sides));
	}

	/** The corner with its place on the tile, which the original reads across the box, then mirrors and swaps. */
	private static Corner textured(Corner at, int side, float x, float y, float z, int turn) {
		float u = switch (side) {
			case 0, 5 -> 1 - z;
			case 1, 4 -> z;
			case 2 -> 1 - x;
			default -> x;
		};
		float v = 1 - (side < 2 ? x : y);
		u = (turn & 1) != 0 ? 1 - u : u;
		v = (turn & 2) != 0 ? 1 - v : v;
		return (turn & 4) != 0 ? new Corner(at.x(), at.y(), at.z(), v, u) : new Corner(at.x(), at.y(), at.z(), u, v);
	}

	private static Box placed(int lying, Box box, int dx, int dz) {
		float[] low = new float[3];
		float[] high = new float[3];
		put(lying, 1, box.y0(), box.y1(), low, high);
		put(lying, 3, box.z0() + dz, box.z1() + dz, low, high);
		put(lying, 5, box.x0() + dx, box.x1() + dx, low, high);
		return new Box(low[2], low[0], low[1], high[2], high[0], high[1]);
	}

	/** Puts the extent of an axis of the floor's frame, named by its positive face, on the axis where it goes: y, z, x. */
	private static void put(int lying, int positive, float from, float to, float[] low, float[] high) {
		int face = TURNED[lying][positive];
		low[face / 2] = face % 2 == 1 ? from : 1 - to;
		high[face / 2] = face % 2 == 1 ? to : 1 - from;
	}

	/** The coordinate of a corner along an axis of the floor's frame. */
	private static float back(int lying, int positive, Corner at) {
		int face = TURNED[lying][positive];
		float value = switch (face / 2) {
			case 0 -> at.y();
			case 1 -> at.z();
			default -> at.x();
		};
		return face % 2 == 1 ? value : 1 - value;
	}

	private static Piece raised(Piece piece) {
		Box box = piece.box();
		return new Piece(new Box(box.x0(), box.y0() + RAISED, box.z0(), box.x1(), box.y1() + RAISED, box.z1()),
				piece.sides().stream().map(side -> new Side(side.face(), side.look(), side.shade(), side.corners().stream()
						.map(at -> new Corner(at.x(), at.y() + RAISED, at.z(), at.u(), at.v())).toList())).toList());
	}

	private static int bit(int mask, int bit) {
		return mask >> bit & 1;
	}

	private static boolean has(int mask, int bit) {
		return bit(mask, bit) != 0;
	}
}
