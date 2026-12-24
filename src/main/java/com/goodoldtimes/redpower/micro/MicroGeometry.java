package com.goodoldtimes.redpower.micro;

import com.goodoldtimes.redpower.micro.Micro.Family;
import com.goodoldtimes.redpower.micro.Micro.Shape;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * The boxes of microblocks: the whole one of a part, to aim at and to bump into, and the ones that are
 * drawn, shrunk so that no two of parts that share a corner of the block overlap. No Minecraft class.
 * Spec: {@code docs/modpack/redpower-2-microblocos.md}; {@code tools/oracle/run.sh redpower-shrink} runs
 * it beside the original.
 */
public final class MicroGeometry {
	/** The {@link Piece#place} of the cube of the block, whose sides show the opaque covers. */
	public static final int SHELL = -1;
	public static final int ALL_FACES = 63;
	/** The faces of a bar between two others along x. */
	private static final int NOT_ALONG_X = 15;
	/** How much wider the foot and the head of a column item are, on each side. */
	private static final float RIM = 0.05F;
	/** The thicknesses of the strips in drawing order: the original's own numbers, not the size, order them. */
	private static final int[] STRIP_ORDER = {7, 6, 5, 3, 4, 2, 1};

	/** A box inside the block, 0 to 1. */
	public record Box(float x0, float y0, float z0, float x1, float y1, float z1) {
		/** Whether nothing of it is left: a strip that its neighbours took whole. */
		public boolean isEmpty() {
			return x1 <= x0 || y1 <= y0 || z1 <= z0;
		}
	}

	/** A corner of a face, with its place on the texture: {@code u} to the right and {@code v} down, 0 to 1. */
	public record Corner(float x, float y, float z, float u, float v) {
	}

	/**
	 * A box to draw: a part has one or more (a hollow cover has four), so this is not the piece of {@link Micro}.
	 *
	 * @param place the place of its part, or {@link #SHELL}
	 * @param faces the faces to draw, as a mask (y- y+ z- z+ x- x+)
	 */
	public record Piece(int place, Box box, int faces) {
		/** The place of the part whose material a drawn face shows. */
		public int part(int face) {
			return place == SHELL ? face : place;
		}
	}

	private MicroGeometry() {
	}

	/** The whole box of a part; the one of a hollow cover has no hole. */
	public static Box bounds(int place, Shape shape) {
		return new Region().at(place, shape.eighths()).box();
	}

	/**
	 * What to draw of a block, in drawing order.
	 *
	 * @param parts the part at each place, null = none; they fit together ({@link Micro#fits})
	 * @param transparent the places whose material is transparent, as a mask
	 */
	public static List<Piece> pieces(@Nullable Shape[] parts, int transparent) {
		return new Drawing(parts, transparent).draw();
	}

	/**
	 * Whether two parts that fit together may still overlap when drawn, as in the original, whose fit never measures
	 * one against the other. No other pair does. Spec: § O que ainda se sobrepõe, one line for each case here.
	 *
	 * @param parts every part of the block, with these two
	 */
	public static boolean overlapsAsInTheOriginal(int placeA, Shape a, int placeB, Shape b, @Nullable Shape[] parts) {
		if (a.family() == Family.CORNER && b.family() == Family.CORNER) {
			// "dois cantos em diagonal pelo centro do bloco (6 e 13, 7 e 12, 8 e 11, 9 e 10)"
			return placeA + placeB == 19 && a.eighths() + b.eighths() > 8;
		}
		if (a.family() == Family.STRIP && b.family() == Family.STRIP) {
			// "duas tiras de direções diferentes que não se tocam, ou a do lugar 21 contra a 18, a 19 ou a 20"
			int faces = Micro.faces(placeA) | Micro.faces(placeB);
			boolean apart = (faces & faces >> 1 & 0b010101) != 0;
			boolean upright = placeA >= 18 && placeA <= 21 && placeB >= 18 && placeB <= 21;
			boolean unmeasured = upright ? placeA == 21 || placeB == 21 : direction(placeA) != direction(placeB);
			return apart && unmeasured && a.eighths() + b.eighths() > 8;
		}
		// "o cubo de colunas cruzadas contra uma cobertura grossa no eixo da mais grossa"
		return placeA < 6 ? inTheCube(placeA, a, placeB, parts) : placeB < 6 && inTheCube(placeB, b, placeA, parts);
	}

	/** The axis along which a strip runs. */
	private static int direction(int strip) {
		int axis = 0;
		while ((Micro.faces(strip) >> 2 * axis & 3) != 0) {
			axis++;
		}
		return axis;
	}

	private static boolean inTheCube(int face, Shape cover, int column, @Nullable Shape[] parts) {
		if (column != 26 + face / 2) {
			return false;
		}
		boolean crossed = false;
		for (int other = 26; other < 29; other++) {
			if (other != column && parts[other] != null) {
				crossed = true;
				if (parts[other].eighths() >= parts[column].eighths()) {
					return false;
				}
			}
		}
		return crossed && cover.eighths() + parts[column].eighths() > 4;
	}

	/**
	 * A corner of a face, seen from outside the box: 0 top left, 1 bottom left, 2 bottom right, 3 top right. The
	 * texture is the one of a whole block's face, cut where the box is: it neither stretches nor moves.
	 */
	public static Corner corner(Box box, int face, int corner) {
		boolean right = corner >= 2;
		boolean top = corner == 0 || corner == 3;
		return switch (face) {
			case 0 -> flat(right ? box.x1 : box.x0, box.y0, top ? box.z1 : box.z0, true);
			case 1 -> flat(right ? box.x1 : box.x0, box.y1, top ? box.z0 : box.z1, false);
			case 2 -> alongX(right ? box.x0 : box.x1, top ? box.y1 : box.y0, box.z0, true);
			case 3 -> alongX(right ? box.x1 : box.x0, top ? box.y1 : box.y0, box.z1, false);
			case 4 -> alongZ(box.x0, top ? box.y1 : box.y0, right ? box.z1 : box.z0, false);
			case 5 -> alongZ(box.x1, top ? box.y1 : box.y0, right ? box.z0 : box.z1, true);
			default -> throw new IllegalArgumentException("face " + face);
		};
	}

	/** Whether a face lies on the side of the block, where the neighbour may hide it. */
	public static boolean isOnTheSide(Box box, int face) {
		return switch (face) {
			case 0 -> box.y0 == 0;
			case 1 -> box.y1 == 1;
			case 2 -> box.z0 == 0;
			case 3 -> box.z1 == 1;
			case 4 -> box.x0 == 0;
			case 5 -> box.x1 == 1;
			default -> throw new IllegalArgumentException("face " + face);
		};
	}

	private static Corner flat(float x, float y, float z, boolean fromBelow) {
		return new Corner(x, y, z, x, fromBelow ? 1 - z : z);
	}

	private static Corner alongX(float x, float y, float z, boolean mirrored) {
		return new Corner(x, y, z, mirrored ? 1 - x : x, 1 - y);
	}

	private static Corner alongZ(float x, float y, float z, boolean mirrored) {
		return new Corner(x, y, z, mirrored ? 1 - z : z, 1 - y);
	}

	/**
	 * What to draw of a part as an item: alone, in the middle of the block; a cover stands up, and a column has a
	 * wider foot and head. The place of these pieces means nothing.
	 */
	public static List<Piece> itemPieces(Shape shape) {
		float half = shape.eighths() / 16F;
		float low = 0.5F - half;
		float high = 0.5F + half;
		return switch (shape.family()) {
			case COVER -> List.of(whole(new Box(0, 0, low, 1, 1, high)));
			case HOLLOW -> List.of(
					whole(new Box(0, 0, low, 0.25F, 1, high)),
					whole(new Box(0.75F, 0, low, 1, 1, high)),
					new Piece(0, new Box(0.25F, 0, low, 0.75F, 0.25F, high), NOT_ALONG_X),
					new Piece(0, new Box(0.25F, 0.75F, low, 0.75F, 1, high), NOT_ALONG_X));
			case CORNER -> List.of(whole(new Box(low, low, low, high, high, high)));
			case STRIP -> List.of(whole(new Box(low, 0, low, high, 1, high)));
			case COLUMN -> {
				// Its number is already half its side.
				float from = 0.5F - 2 * half;
				float to = 0.5F + 2 * half;
				yield List.of(
						whole(new Box(from, 0.125F, from, to, 0.875F, to)),
						whole(new Box(from - RIM, 0, from - RIM, to + RIM, 0.125F, to + RIM)),
						whole(new Box(from - RIM, 0.875F, from - RIM, to + RIM, 1, to + RIM)));
			}
		};
	}

	private static Piece whole(Box box) {
		return new Piece(0, box, ALL_FACES);
	}

	/** A box in eighths, by axis: y, z, x, as the faces are numbered. */
	private static final class Region {
		final int[] from = {0, 0, 0};
		final int[] to = {8, 8, 8};

		/** Narrows it to a place of that thickness, on the axes the place sets. */
		Region at(int place, int eighths) {
			for (int axis = 0; axis < 3; axis++) {
				int side = Micro.faces(place) >> 2 * axis & 3;
				if (place >= 26 && axis != place - 26) {
					from[axis] = 4 - eighths;
					to[axis] = 4 + eighths;
				} else if (side == 1) {
					to[axis] = eighths;
				} else if (side == 2) {
					from[axis] = 8 - eighths;
				}
			}
			return this;
		}

		Region between(int axis, int low, int high) {
			from[axis] = low;
			to[axis] = high;
			return this;
		}

		Box box() {
			return new Box(from[2] / 8F, from[0] / 8F, from[1] / 8F, to[2] / 8F, to[0] / 8F, to[1] / 8F);
		}
	}

	/** One block being drawn: each piece takes what the ones before it left. */
	private static final class Drawing {
		final @Nullable Shape[] parts;
		final int transparent;
		/** The faces that a full opaque cover closes. */
		final int opaque;
		/** How far the covers reach in from each face. */
		final int[] depth = new int[6];
		/** At each corner and axis, how far in a strip along that axis begins. */
		final int[][] ends = new int[8][3];
		final List<Piece> pieces = new ArrayList<>();

		Drawing(@Nullable Shape[] parts, int transparent) {
			this.parts = parts;
			this.transparent = transparent;
			int closed = 0;
			for (int face = 0; face < 6; face++) {
				if (parts[face] != null && closes(parts[face]) && (transparent & 1 << face) == 0) {
					closed |= 1 << face;
				}
			}
			opaque = closed;
		}

		/** Only 1/8, 1/4 and 1/2: the original takes the other full covers for hollow ones here, and draws all their faces. */
		private static boolean closes(Shape shape) {
			return shape.family() == Family.COVER && Integer.bitCount(shape.eighths()) == 1;
		}

		List<Piece> draw() {
			if (opaque != 0) {
				pieces.add(new Piece(SHELL, new Region().box(), opaque));
			}
			covers(false);
			covers(true);
			columns();
			for (int corner = 0; corner < 8; corner++) {
				for (int axis = 0; axis < 3; axis++) {
					ends[corner][axis] = depth[2 * axis + (Micro.faces(6 + corner) >> 2 * axis + 1 & 1)];
				}
			}
			corners();
			strips();
			return List.copyOf(pieces);
		}

		private Region left() {
			Region region = new Region();
			for (int axis = 0; axis < 3; axis++) {
				region.between(axis, depth[2 * axis], 8 - depth[2 * axis + 1]);
			}
			return region;
		}

		private void add(int place, Region region, int faces) {
			pieces.add(new Piece(place, region.box(), faces));
		}

		private void covers(boolean glass) {
			for (int face = 0; face < 6; face++) {
				Shape shape = parts[face];
				if (shape == null || (transparent >> face & 1) != 0 != glass) {
					continue;
				}
				// Its inner side, and the sides that no opaque cover closes.
				int faces = 1 << (face ^ 1) | ALL_FACES & ~opaque;
				if (shape.family() == Family.HOLLOW) {
					int longAxis = face < 4 ? 2 : 1;
					int shortAxis = face < 2 ? 1 : 0;
					add(face, left().at(face, shape.eighths()).between(longAxis, left().from[longAxis], 2), faces | 2 << 2 * longAxis);
					add(face, left().at(face, shape.eighths()).between(longAxis, 6, left().to[longAxis]), faces | 1 << 2 * longAxis);
					add(face, left().at(face, shape.eighths()).between(longAxis, 2, 6).between(shortAxis, left().from[shortAxis], 2),
							faces | 2 << 2 * shortAxis);
					add(face, left().at(face, shape.eighths()).between(longAxis, 2, 6).between(shortAxis, 6, left().to[shortAxis]),
							faces | 1 << 2 * shortAxis);
				} else {
					add(face, left().at(face, shape.eighths()), faces);
				}
				depth[face] = shape.eighths();
			}
		}

		/** One column goes through; two or three meet in a cube of the thickest, and their arms leave from it. */
		private void columns() {
			int count = 0;
			int thickest = -1;
			for (int place = 26; place < 29; place++) {
				if (parts[place] != null) {
					count++;
					if (thickest < 0 || parts[place].eighths() > parts[thickest].eighths()) {
						thickest = place;
					}
				}
			}
			if (count == 0) {
				return;
			}
			int half = parts[thickest].eighths();
			if (count == 1) {
				// The original drops the wrong faces of the columns along y and x: see the spec.
				int ownEnds = 3 << 2 * (thickest - 26);
				add(thickest, left().at(thickest, half), ALL_FACES & ~(ownEnds & opaque));
				return;
			}
			add(thickest, new Region().between(0, 4 - half, 4 + half).between(1, 4 - half, 4 + half).between(2, 4 - half, 4 + half), ALL_FACES);
			for (int place = 26; place < 29; place++) {
				if (parts[place] == null) {
					continue;
				}
				int axis = place - 26;
				int eighths = parts[place].eighths();
				if (left().from[axis] < 4 - half) {
					add(place, left().at(place, eighths).between(axis, left().from[axis], 4 - half), ALL_FACES);
				}
				if (left().to[axis] > 4 + half) {
					add(place, left().at(place, eighths).between(axis, 4 + half, left().to[axis]), ALL_FACES);
				}
			}
		}

		private void corners() {
			for (int place = 6; place < 14; place++) {
				if (parts[place] != null) {
					int eighths = parts[place].eighths();
					add(place, left().at(place, eighths), ALL_FACES);
					for (int axis = 0; axis < 3; axis++) {
						take(place - 6, axis, eighths);
					}
				}
			}
		}

		private void strips() {
			for (int eighths : STRIP_ORDER) {
				for (int place = 14; place < 26; place++) {
					if (parts[place] != null && parts[place].eighths() == eighths) {
						strip(place, eighths);
					}
				}
			}
		}

		/** A strip goes from what is taken at one of its corners to what is taken at the other, and shortens its neighbours there. */
		private void strip(int place, int eighths) {
			int along = direction(place);
			int[] at = new int[2];
			for (int corner = 0; corner < 8; corner++) {
				int faces = Micro.faces(6 + corner);
				if ((faces & Micro.faces(place)) == Micro.faces(place)) {
					at[faces >> 2 * along + 1 & 1] = corner;
				}
			}
			add(place, left().at(place, eighths).between(along, ends[at[0]][along], 8 - ends[at[1]][along]), ALL_FACES);
			for (int corner : at) {
				for (int axis = 0; axis < 3; axis++) {
					if (axis != along) {
						take(corner, axis, eighths);
					}
				}
			}
		}

		private void take(int corner, int axis, int eighths) {
			ends[corner][axis] = Math.max(ends[corner][axis], eighths);
		}
	}
}
