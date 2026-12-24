import com.goodoldtimes.redpower.micro.Micro;
import com.goodoldtimes.redpower.micro.Micro.Family;
import com.goodoldtimes.redpower.micro.Micro.Shape;
import com.goodoldtimes.redpower.micro.MicroGeometry;
import com.goodoldtimes.redpower.micro.MicroGeometry.Box;
import com.goodoldtimes.redpower.micro.MicroGeometry.Piece;
import eloraam.core.BlockMultipart;
import eloraam.core.CoverLib;
import eloraam.core.CoverRenderer;
import eloraam.core.RenderContext;
import eloraam.core.RenderContext.Draw;
import eloraam.core.TileCoverable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Draws blocks with the original's renderer and with MicroGeometry and compares every draw, in order: box, faces and
 * the material of each face. Every part alone, every pair that fits, and random blocks of up to 10 parts, with every
 * material opaque or transparent. The two defects of the original that we correct are counted apart, and only when
 * each difference of the block is exactly what the correction makes: the end of a strip that place 23 shortens, and
 * the ends of a lone column. With --sample, fewer random blocks: enough for a planted fault.
 */
public class Compare {
	// The original's number of a thickness, by family.
	private static final int[] COVER = {0, 1, 6, 2, 7, 8, 9};
	private static final int[] HOLLOW = {3, 4, 10, 5, 11, 12, 13};
	private static final int[] SMALL = {0, 1, 3, 2, 4, 5, 6};

	private static final RenderContext CONTEXT = new RenderContext();
	private static final CoverRenderer RENDERER = new CoverRenderer(CONTEXT);

	private static long blocks;
	private static long differences;
	private static long accepted23;
	private static long unexplained23;
	private static long acceptedColumn;
	private static long unexplainedColumn;
	private static long both;
	private static long overlaps;
	private static long apart;
	private static int shown;

	public static void main(String[] args) {
		boolean sample = args.length == 1 && args[0].equals("--sample");
		if (args.length > 0 && !sample) {
			throw new IllegalArgumentException(String.join(" ", args));
		}
		List<Integer> places = new ArrayList<>();
		List<Shape> shapes = new ArrayList<>();
		for (int place = 0; place < Micro.PLACES; place++) {
			for (Shape shape : Micro.SHAPES) {
				if (shape.family() == Micro.familyAt(place, false) || shape.family() == Micro.familyAt(place, true)) {
					places.add(place);
					shapes.add(shape);
				}
			}
		}
		int kinds = places.size();
		long wrongBounds = 0;
		for (int i = 0; i < kinds; i++) {
			TileCoverable tile = new TileCoverable();
			tile.cover = number(shapes.get(i)) << 8;
			BlockMultipart block = new BlockMultipart();
			tile.setPartBounds(block, places.get(i));
			Box box = MicroGeometry.bounds(places.get(i), shapes.get(i));
			if (!Arrays.equals(block.shape, new float[] {box.x0(), box.y0(), box.z0(), box.x1(), box.y1(), box.z1()})) {
				wrongBounds++;
			}
		}
		System.out.println("whole box of each part: cases=" + kinds + " differences=" + wrongBounds);

		for (int i = 0; i < kinds; i++) {
			Shape[] parts = new Shape[Micro.PLACES];
			parts[places.get(i)] = shapes.get(i);
			eachTransparency(parts, places.get(i), places.get(i));
			for (int j = i + 1; j < kinds; j++) {
				if (places.get(j).equals(places.get(i))) {
					continue;
				}
				parts[places.get(j)] = shapes.get(j);
				if (Micro.fits(parts, 0, false)) {
					eachTransparency(parts, places.get(i), places.get(j));
				}
				parts[places.get(j)] = null;
			}
		}
		Random random = new Random(23);
		long until = blocks + (sample ? 200_000 : 6_000_000);
		while (blocks < until) {
			Shape[] parts = new Shape[Micro.PLACES];
			int transparent = random.nextInt() & random.nextInt();
			for (int tries = 0, count = 0; tries < 24 && count < 10; tries++) {
				int pick = random.nextInt(kinds);
				if (parts[places.get(pick)] != null || shapes.get(pick).eighths() > 3 && random.nextInt(3) > 0) {
					continue;
				}
				parts[places.get(pick)] = shapes.get(pick);
				if (Micro.fits(parts, 0, false)) {
					count++;
					compare(parts, transparent);
				} else {
					parts[places.get(pick)] = null;
				}
			}
		}
		System.out.println("blocks drawn: cases=" + blocks + " differences=" + differences);
		System.out.println("blocks where two of our boxes that share a corner overlap (none may): " + overlaps);
		System.out.println("blocks where two that share none do, as in the original, whose fit lets them: " + apart);
		System.out.println("blocks with both corrections, and no other difference: " + both);
		System.out.println("accepted23=" + accepted23 + " unexplained23=" + unexplained23);
		System.out.println("acceptedColumn=" + acceptedColumn + " unexplainedColumn=" + unexplainedColumn);
		boolean good = wrongBounds + differences + overlaps + unexplained23 + unexplainedColumn == 0 && accepted23 > 0 && acceptedColumn > 0;
		System.exit(good ? 0 : 1);
	}

	private static int number(Shape shape) {
		return (switch (shape.family()) {
			case COVER -> COVER;
			case HOLLOW -> HOLLOW;
			case CORNER, STRIP -> SMALL;
			case COLUMN -> new int[] {0, 1, 2};
		})[shape.eighths() - 1];
	}

	private static void eachTransparency(Shape[] parts, int one, int other) {
		compare(parts, 0);
		compare(parts, 1 << one);
		if (one != other) {
			compare(parts, 1 << other);
			compare(parts, 1 << one | 1 << other);
		}
	}

	/** The material of a part is the number of its place. */
	private static void compare(Shape[] parts, int transparent) {
		int mask = 0;
		int opaque = 0;
		short[] covers = new short[Micro.PLACES];
		for (int place = 0; place < Micro.PLACES; place++) {
			CoverLib.transparency[place] = (transparent & 1 << place) != 0;
			if (parts[place] != null) {
				mask |= 1 << place;
				covers[place] = (short) (number(parts[place]) << 8 | place);
				if (place < 6 && !CoverLib.transparency[place] && covers[place] >> 8 <= 2) {
					opaque |= 1 << place;
				}
			}
		}
		CONTEXT.draws.clear();
		RENDERER.render(mask, covers);
		List<Draw> theirs = CONTEXT.draws;
		List<Piece> ours = MicroGeometry.pieces(parts, transparent);
		blocks++;
		if (overlap(ours, true)) {
			overlaps++;
			if (shown++ < 5) {
				show(parts, transparent, List.of(), ours);
			}
		} else if (overlap(ours, false)) {
			apart++;
		}

		boolean strip23 = false;
		boolean column = false;
		boolean other = theirs.size() != ours.size();
		for (int i = 0; i < ours.size() && !other; i++) {
			Draw draw = theirs.get(i);
			Piece piece = ours.get(i);
			double[] box = box(piece);
			if (!sameMaterials(draw, piece)) {
				other = true;
			} else if (draw.faces() != piece.faces()) {
				column |= piece.place() >= 26;
				other = !Arrays.equals(draw.box(), box) || !columnEnds(parts, piece, draw.faces(), opaque);
			} else if (!Arrays.equals(draw.box(), box)) {
				strip23 = true;
				other = !shortenedBy23(parts, ours.subList(0, i), piece.place(), draw.box(), box);
			}
		}
		if (other) {
			if (parts[23] != null) {
				unexplained23++;
			} else if (column) {
				unexplainedColumn++;
			} else {
				differences++;
			}
			if (shown++ < 5) {
				show(parts, transparent, theirs, ours);
			}
		} else if (strip23 && column) {
			both++;
		} else if (strip23) {
			accepted23++;
		} else if (column) {
			acceptedColumn++;
		}
	}

	private static double[] box(Piece piece) {
		Box box = piece.box();
		return new double[] {box.x0(), box.y0(), box.z0(), box.x1(), box.y1(), box.z1()};
	}

	private static boolean sameMaterials(Draw draw, Piece piece) {
		for (int face = 0; face < 6; face++) {
			if ((draw.faces() & piece.faces() & 1 << face) != 0 && draw.tex()[face] != piece.part(face) * 8 + face) {
				return false;
			}
		}
		return true;
	}

	/** A lone column along y or x: the original drops two other faces, ours the two ends, where an opaque cover is. */
	private static boolean columnEnds(Shape[] parts, Piece piece, int original, int opaque) {
		int place = piece.place();
		int columns = 0;
		for (int at = 26; at < 29; at++) {
			columns += parts[at] == null ? 0 : 1;
		}
		return columns == 1 && (place == 26 || place == 28)
				&& original == (63 & ~((place == 26 ? 0b000110 : 0b011000) & opaque))
				&& piece.faces() == (63 & ~((place == 26 ? 0b000011 : 0b110000) & opaque));
	}

	/**
	 * The strips 24 and 25 end, on the side of z+, where the pieces before them at that corner begin. In the original
	 * the strip at 23 puts that end back to where it begins itself, when that is further on.
	 */
	private static boolean shortenedBy23(Shape[] parts, List<Piece> before, int place, double[] original, double[] ours) {
		if (parts[23] == null || place != 24 && place != 25) {
			return false;
		}
		int corner = place == 24 ? 11 : 13;
		double end = parts[3] == null ? 1 : 1 - parts[3].eighths() / 8.0;
		double slipped = end;
		for (Piece piece : before) {
			if (piece.place() == corner || piece.place() == (place == 24 ? 19 : 21) || piece.place() == 23) {
				double begins = 1 - parts[piece.place()].eighths() / 8.0;
				end = Math.min(end, begins);
				slipped = piece.place() == 23 ? Math.max(slipped, begins) : Math.min(slipped, begins);
			}
		}
		double[] shortened = original.clone();
		shortened[5] = end;
		return original[5] == slipped && Arrays.equals(shortened, ours);
	}

	/** Whether two boxes overlap, among those whose parts share a corner of the block or among the others. */
	private static boolean overlap(List<Piece> pieces, boolean sharing) {
		for (int i = 0; i < pieces.size(); i++) {
			if (pieces.get(i).place() == MicroGeometry.SHELL) {
				continue;
			}
			double[] a = box(pieces.get(i));
			for (int j = i + 1; j < pieces.size(); j++) {
				double[] b = box(pieces.get(j));
				if (a[0] < b[3] && b[0] < a[3] && a[1] < b[4] && b[1] < a[4] && a[2] < b[5] && b[2] < a[5]
						&& shareACorner(pieces.get(i).place(), pieces.get(j).place()) == sharing) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean shareACorner(int one, int other) {
		int faces = Micro.faces(one) | Micro.faces(other);
		for (int corner = 6; corner < 14; corner++) {
			if (one < 26 && other < 26 && (Micro.faces(corner) & faces) == faces) {
				return true;
			}
		}
		return false;
	}

	private static void show(Shape[] parts, int transparent, List<Draw> theirs, List<Piece> ours) {
		StringBuilder text = new StringBuilder("  DIFF");
		for (int place = 0; place < Micro.PLACES; place++) {
			if (parts[place] != null) {
				text.append(' ').append(place).append('=').append(parts[place].name()).append((transparent & 1 << place) != 0 ? "(glass)" : "");
			}
		}
		theirs.forEach(draw -> text.append("\n    original ").append(Arrays.toString(draw.box())).append(" faces ").append(draw.faces()));
		ours.forEach(piece -> text.append("\n    ours     ").append(Arrays.toString(box(piece))).append(" faces ").append(piece.faces()).append(" of ").append(piece.place()));
		System.out.println(text);
	}
}
