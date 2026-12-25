package com.goodoldtimes.client.redpower;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.logic.GateIndex;
import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.redpower.logic.GateParts;
import com.goodoldtimes.redpower.logic.GateParts.Piece;
import com.goodoldtimes.redpower.logic.GateParts.Shape;
import com.goodoldtimes.redpower.logic.GateParts.Spot;
import com.goodoldtimes.redpower.logic.GateState;
import com.goodoldtimes.redpower.micro.MicroGeometry;
import com.goodoldtimes.redpower.micro.MicroGeometry.Box;
import com.goodoldtimes.redpower.micro.MicroGeometry.Corner;
import com.goodoldtimes.redpower.wiring.WireGeometry;

/**
 * How a gate of RedPower 2 is drawn: every face with its picture, its place on it and its light. No Minecraft class.
 * {@code tools/oracle/run.sh redpower-gate-draw} runs it beside the original's renderers.
 *
 * <p>Works in the frame of a gate on the floor, x toward FRONT and z toward RIGHT, and turns the result to the face it
 * lies on. The light of a face goes by that frame, not by the compass, as in the original. Its other quirks kept: the
 * underside of the plate is drawn only in the item, so it is missing through glass; the stick of a lever has the light of
 * the last face of its stone; the raised wire of an array cell on the ceiling has its ends traded.
 */
public final class GateGeometry {
	/** What a face shows. The first four are sheets of RedPower; the others are blocks of the game. */
	public enum Picture { LOGIC_1, LOGIC_2, SENSOR, ARRAY, TORCH_LIT, TORCH_DARK, COBBLESTONE, LEVER, SMOOTH_STONE }

	/** A corner, with its place on the picture, 0 to 1: {@code u} to the right and {@code v} down. */
	public record Point(double x, double y, double z, double u, double v) {
	}

	/**
	 * A face to draw.
	 *
	 * @param points its four corners, counterclockwise for who sees it
	 * @param light the share of the light it has, 0 to 1
	 * @param red whether only the red of it is drawn, as a wire is
	 */
	public record Quad(Picture picture, List<Point> points, double light, boolean red) {
		/** The same face of a gate that lies on a face of the block, turned. */
		Quad placed(int face, int rotation) {
			return new Quad(picture, points.stream().map(point -> {
				Spot at = new Spot(point.x - 0.5, point.y - 0.5, point.z - 0.5).turned(face, rotation);
				return new Point(at.x() + 0.5, at.y() + 0.5, at.z() + 0.5, point.u, point.v);
			}).toList(), light, red);
		}
	}

	/**
	 * The two models of the original, on the floor.
	 *
	 * @param groups per model and group, its faces; a group that is not there is empty
	 * @param items per id of a gate that is a model, the groups its item draws
	 */
	public record Models(Map<String, Map<String, List<Quad>>> groups, Map<String, List<String>> items) {
	}

	/** What is drawn of a gate's state; each as {@code GateCore.View} has it. */
	public record Look(GateKind kind, int inputs, int outputs, int flags, int config, int count, int max, List<Integer> strengths, List<Integer> bus) {
		private boolean is(int flag) {
			return (flags & flag) != 0;
		}

		private int strength(int net) {
			return net < strengths.size() ? strengths.get(net) : 0;
		}

		private int fed(int net) {
			return net < bus.size() ? bus.get(net) : 0;
		}
	}

	private static final int SHEET = 16;
	/** The part of a tile, at its edges, that is never shown, so that the tile beside it is not seen. */
	private static final double MARGIN = 0.001;

	private static final String CELLS = "arraycells";
	private static final String TRANSCEIVER = "busxcvr";
	/** The groups of the cells whose colour is the strength of a net. */
	private static final String BACK_FRONT_WIRE = "2_";
	private static final String RIGHT_LEFT_WIRE = "3_";
	private static final String RIGHT_LEFT_ENDS = "4_";
	/** A bit for each face and rotation where the arrows of the transceiver are of the first kind. */
	private static final int ARROWS = 0x363663;

	private static final int ALL = MicroGeometry.ALL_FACES;
	private static final int NOT_BELOW = ALL & ~1;
	private static final int TOP = 1 << 1;
	private static final int ACROSS_X = 1 << 4 | 1 << 5;
	private static final int ACROSS_Z = 1 << 2 | 1 << 3;
	private static final double[] LIGHT = {0.5, 1, 0.8, 0.8, 0.6, 0.6};
	private static final double[] FULL_LIGHT = {1, 1, 1, 1, 1, 1};
	private static final double LEVER_LIGHT = LIGHT[5];

	// How the picture is turned on each face, one octal digit per face, y- the last: 1 mirrors u, 2 mirrors v, 4 then swaps them.
	private static final int AS_IT_IS = 0;
	private static final int TORCH_TOP = 030;
	private static final int LEVER_STONE = 054;
	private static final int SENSOR_BOX = 0100;
	/** The tile of the sensor's two sides across z. */
	private static final int SENSOR_SIDES = 20;

	private static final double PLATE = 2 / 16.0;
	/** Half the thickness of a torch or of a lever's stick. */
	private static final double THIN = 1 / 16.0;

	/** The corners of the pointer below, then above: the tip and the three others. */
	private static final double[][] KITE = {{0.4, 0}, {0, 0.2}, {-0.2, 0}, {0, -0.2}};
	private static final double KITE_HEIGHT = 0.1;
	private static final int[][] KITE_FACES = {{0, 1, 2, 3}, {4, 7, 6, 5}, {0, 4, 5, 1}, {0, 3, 7, 4}, {2, 6, 7, 3}, {2, 1, 5, 6}};
	/** The places of the pointer's faces on the slab's stone, in pixels. */
	private static final double FROM = 4;
	private static final double TO = 11.99;
	private static final double EDGE = 1.99;
	private static final double[][][] KITE_PLACES = {
			{{FROM, FROM}, {TO, FROM}, {TO, TO}, {FROM, TO}}, {{FROM, FROM}, {FROM, TO}, {TO, TO}, {TO, FROM}},
			{{FROM + EDGE, FROM}, {FROM, FROM}, {FROM, TO}, {FROM + EDGE, TO}}, {{FROM, FROM + EDGE}, {TO, FROM + EDGE}, {TO, FROM}, {FROM, FROM}},
			{{TO, TO - EDGE}, {TO, TO}, {FROM, TO}, {FROM, TO - EDGE}}, {{TO, TO - EDGE}, {FROM, TO - EDGE}, {FROM, TO}, {TO, TO}}};
	private static final double KITE_FLAT_LIGHT = 0.9;
	private static final double KITE_SIDE_LIGHT = 0.6;

	/** The corners of a stick, foot then tip, by face: its two ends and its four sides. */
	private static final int[][] STICK_FACES = {{0, 1, 2, 3}, {7, 6, 5, 4}, {1, 0, 4, 5}, {2, 1, 5, 6}, {3, 2, 6, 7}, {0, 3, 7, 4}};
	/** Where the stick is on the lever's picture, in pixels: left, right, top, bottom of an end, bottom of a side. */
	private static final double[] STICK_PLACES = {7, 8.99, 6, 7.99, 11.99};

	private GateGeometry() {
	}

	/**
	 * What to draw of a gate in the world, but the pointers that move by themselves ({@link GatePointer#moves}).
	 *
	 * @param leftGoesOn whether the raised wire of an array cell goes on in the cell beside LEFT ({@link #goesOn})
	 */
	public static List<Quad> placed(Look look, int face, int rotation, boolean leftGoesOn, boolean rightGoesOn, Models models) {
		GateKind kind = look.kind;
		List<Quad> quads = new ArrayList<>();
		if (GateIndex.sheet(kind) == GateIndex.NO_PLATE) {
			boolean cell = kind != GateKind.BUS_TRANSCEIVER;
			List<String> groups = cell ? cell(look, face, leftGoesOn, rightGoesOn) : transceiver(look, face, rotation);
			quads.addAll(model(models, cell, groups, look.strength(0), look.strength(1)));
		} else {
			plate(quads, GateIndex.sheet(kind), GateIndex.tile(kind, look.inputs, look.outputs, look.flags, look.config, look.count), NOT_BELOW);
		}
		int lit = GateParts.lit(kind, look.inputs, look.outputs, look.flags, look.config, look.count, look.max);
		for (Piece piece : GateParts.of(kind, look.config)) {
			if (piece.shape() != Shape.POINTER) {
				piece(quads, piece, (lit >> piece.bit() & 1) != 0, LEVER_LIGHT);
			} else if (!GatePointer.moves(kind)) {
				quads.addAll(pointer(piece, GatePointer.counter(look.count, look.max)));
			}
		}
		return quads.stream().map(quad -> quad.placed(face, rotation)).toList();
	}

	/**
	 * Where an item is seen. The game now holds and shows a block by other angles than 1.2.5 did, so a gate is turned for its
	 * FRONT to point where the player saw it ({@code ItemRenderer.java:154-164}, {@code PlayerRenderer.java:270-276},
	 * {@code ItemInHandRenderer.java:340}). In the hand of a player seen from outside 1.2.5 showed every block as in a mirror,
	 * which no turn gives: there FRONT and BACK are as they were, and RIGHT and LEFT trade.
	 */
	public enum Held {
		SLOT(3),
		/** In the hand of a player seen from outside. The turn is for the rotations 1 and 3, the only ones of the original's items. */
		THIRD_PERSON(1),
		/** In the player's own hand and on the ground, with the angles of 1.2.5; and where 1.2.5 had no items. */
		ELSEWHERE(0);

		private final int turns;

		Held(int turns) {
			this.turns = turns;
		}

		/** The rotation to draw today for the one that the original drew. */
		public int rotation(int original) {
			return original + turns & 3;
		}
	}

	/** What to draw of a gate as an item, on the floor and turned for where it is seen. */
	public static List<Quad> item(GateKind kind, Models models, Held held) {
		GateParts.Item item = GateParts.item(kind);
		List<Quad> quads = new ArrayList<>();
		if (item.tile() == GateParts.NO_TILE) {
			quads.addAll(model(models, kind != GateKind.BUS_TRANSCEIVER, models.items.getOrDefault(kind.id(), List.of()), 0, 0));
		} else {
			plate(quads, item.tile() / (SHEET * SHEET), item.tile() % (SHEET * SHEET), ALL);
		}
		for (Piece piece : GateParts.of(kind, 0)) {
			if (piece.shape() == Shape.POINTER) {
				quads.addAll(pointer(piece, item.pointer()));
			} else {
				piece(quads, piece, (item.lit() >> piece.bit() & 1) != 0, 1);
			}
		}
		return quads.stream().map(quad -> quad.placed(0, held.rotation(item.rotation()))).toList();
	}

	/** A pointer toward FRONT, for a gate on the floor, around the foot of its axis. */
	static List<Quad> pointer() {
		return List.copyOf(pointer(new Piece(Shape.POINTER, 1, GateParts.NEVER_LIT, GateParts.NO_TILE, 0, 0, 0, 0), 0));
	}

	/** The pointer of a gate that moves by itself, in the world; nothing for another kind. */
	public static List<Quad> pointer(GateKind kind, int config, double turns, int face, int rotation) {
		if (!GatePointer.moves(kind)) {
			return List.of();
		}
		return GateParts.of(kind, config).stream().filter(piece -> piece.shape() == Shape.POINTER)
				.flatMap(piece -> pointer(piece, turns).stream()).map(quad -> quad.placed(face, rotation)).toList();
	}

	/**
	 * Whether the raised wire of an array cell goes on in a cell beside it, in the way of that wire.
	 *
	 * @param beside the kind of the gate there
	 */
	public static boolean goesOn(int face, int rotation, GateKind beside, int itsFace, int itsRotation) {
		return beside.family() == GateKind.Family.ARRAY && face == itsFace && (rotation - itsRotation) % 2 == 0;
	}

	// ---- the models ----

	private static List<String> cell(Look look, int face, boolean leftGoesOn, boolean rightGoesOn) {
		boolean lit = look.strength(0) > 0;
		List<String> groups = new ArrayList<>(List.of("0"));
		if (look.kind == GateKind.NULL_CELL) {
			groups.addAll(List.of("1_1", BACK_FRONT_WIRE + 1, RIGHT_LEFT_WIRE + 1));
		} else {
			int body = look.kind == GateKind.INVERT_CELL ? 2 : look.is(GateState.POWERED) ? 4 : 6;
			groups.addAll(List.of("1_" + (body + (lit ? 1 : 0)), "5", BACK_FRONT_WIRE + 2, RIGHT_LEFT_WIRE + 2));
		}
		boolean ceiling = face == 1;
		boolean first = ceiling ? rightGoesOn : leftGoesOn;
		boolean second = ceiling ? leftGoesOn : rightGoesOn;
		groups.add(RIGHT_LEFT_ENDS + ((first ? 0 : 1) + (second ? 0 : 2)));
		return groups;
	}

	private static List<String> transceiver(Look look, int face, int rotation) {
		boolean first = look.config == 0;
		List<String> groups = new ArrayList<>();
		groups.add("1_" + (1 + ((ARROWS >> face * 4 + rotation & 1) == 0 ? 1 : 0) + (first ? 2 : 0)));
		groups.add("2_" + (1 + ((look.inputs & FaceFrame.RIGHT) != 0 ? 1 : 0) + ((look.inputs & FaceFrame.LEFT) != 0 ? 2 : 0)));
		for (int four = 0; four < 4; four++) {
			groups.add(3 + four + "_" + (1 + (look.fed(first ? 1 : 0) >> 4 * four & 15)));
			groups.add(7 + four + "_" + (1 + (look.fed(first ? 0 : 1) >> 4 * four & 15)));
		}
		return groups;
	}

	private static List<Quad> model(Models models, boolean cell, List<String> names, int backFront, int rightLeft) {
		Map<String, List<Quad>> groups = models.groups.getOrDefault(cell ? CELLS : TRANSCEIVER, Map.of());
		List<Quad> quads = new ArrayList<>();
		for (String name : names) {
			boolean first = cell && name.startsWith(BACK_FRONT_WIRE);
			boolean second = cell && (name.startsWith(RIGHT_LEFT_WIRE) || name.startsWith(RIGHT_LEFT_ENDS));
			for (Quad quad : groups.getOrDefault(name, List.of())) {
				quads.add(first || second ? new Quad(quad.picture, quad.points, quad.light * WireGeometry.red(first ? backFront : rightLeft), true) : quad);
			}
		}
		return quads;
	}

	/** The light of a face of a model, by where it looks. */
	public static double light(double normalX, double normalY, double normalZ) {
		return normalY > 0 ? LIGHT[1] : normalY < 0 ? LIGHT[0] : normalZ != 0 ? LIGHT[2] : LIGHT[4];
	}

	// ---- the plate and what stands on it ----

	private static void plate(List<Quad> quads, int sheet, int tile, int faces) {
		Picture picture = switch (sheet) {
			case GateIndex.LOGIC_1 -> Picture.LOGIC_1;
			case GateIndex.LOGIC_2 -> Picture.LOGIC_2;
			default -> Picture.SENSOR;
		};
		Box box = new Box(0, 0, 0, 1, (float) PLATE, 1);
		box(quads, picture, box, TOP, tile, AS_IT_IS, LIGHT, new Spot(0, 0, 0));
		// The first tile of each sheet is the plain stone of the sides.
		box(quads, picture, box, faces & ~TOP, 0, AS_IT_IS, LIGHT, new Spot(0, 0, 0));
	}

	private static void piece(List<Quad> quads, Piece piece, boolean lit, double leverLight) {
		double x = piece.x() / 16;
		double y = piece.y() / 16;
		double z = piece.z() / 16;
		double height = piece.height() / 16;
		switch (piece.shape()) {
			case TORCH -> torch(quads, lit ? Picture.TORCH_LIT : Picture.TORCH_DARK, x, y, z, height + GateParts.TORCH_TIP / 16.0);
			// Its picture is the one of a box in the middle of the block, wherever it stands.
			case CHIP -> box(quads, Picture.LOGIC_1, new Box(0.375F, (float) y, 0.375F, 0.625F, (float) (y + height), 0.625F), NOT_BELOW,
					piece.tile() + (lit ? 1 : 0), AS_IT_IS, LIGHT, new Spot(x - 0.5, 0, z - 0.5));
			case LEVER_BASE -> box(quads, Picture.COBBLESTONE, standing(piece), NOT_BELOW, 0, LEVER_STONE, LIGHT, new Spot(0, 0, 0));
			case LEVER -> lever(quads, x, y, z, height, Math.toRadians(lit ? -GateParts.LEVER_LEAN : GateParts.LEVER_LEAN), leverLight);
			case SENSOR -> {
				box(quads, Picture.SENSOR, standing(piece), NOT_BELOW & ~ACROSS_Z, piece.tile(), SENSOR_BOX, LIGHT, new Spot(0, 0, 0));
				box(quads, Picture.SENSOR, standing(piece), ACROSS_Z, SENSOR_SIDES, SENSOR_BOX, LIGHT, new Spot(0, 0, 0));
			}
			case POINTER -> throw new IllegalArgumentException("a pointer needs to know where it points");
		}
	}

	private static Box standing(Piece piece) {
		double x = piece.shape().width() / 2;
		double z = piece.shape().depth() / 2;
		return new Box((float) (piece.x() - x) / 16, (float) piece.y() / 16, (float) (piece.z() - z) / 16, (float) (piece.x() + x) / 16,
				(float) (piece.y() + piece.height()) / 16, (float) (piece.z() + z) / 16);
	}

	/**
	 * Four sides, each with the whole width of the picture, cut at the foot, and the tip.
	 *
	 * @param shown how much of the picture is seen
	 */
	private static void torch(List<Quad> quads, Picture picture, double x, double y, double z, double shown) {
		float foot = (float) (1 - shown);
		float low = (float) (0.5 - THIN);
		float high = (float) (0.5 + THIN);
		Spot moved = new Spot(x - 0.5, y - foot, z - 0.5);
		box(quads, picture, new Box(low, foot, 0, high, 1, 1), ACROSS_X, 0, AS_IT_IS, FULL_LIGHT, moved);
		box(quads, picture, new Box(0, foot, low, 1, 1, high), ACROSS_Z, 0, AS_IT_IS, FULL_LIGHT, moved);
		// The tip is cut out of the picture a pixel aside, where its lightest four are.
		box(quads, picture, new Box(low - (float) THIN, 0, low, high - (float) THIN, 1, high), TOP, 0, TORCH_TOP, FULL_LIGHT,
				new Spot(moved.x() + THIN, moved.y() - GateParts.TORCH_TIP / 16.0, moved.z()));
	}

	/** @param lean how far the stick leans from upright toward FRONT */
	private static void lever(List<Quad> quads, double x, double y, double z, double height, double lean, double light) {
		double[][] corners = new double[8][];
		for (int i = 0; i < 8; i++) {
			double across = (i & 3) == 0 || (i & 3) == 3 ? THIN : -THIN;
			double along = (i & 3) < 2 ? -THIN : THIN;
			double up = i < 4 ? 0 : height;
			corners[i] = new double[] {x + up * Math.sin(lean) + along * Math.cos(lean), y + up * Math.cos(lean) - along * Math.sin(lean), z + across};
		}
		for (int face = 0; face < STICK_FACES.length; face++) {
			List<Point> points = new ArrayList<>();
			for (int i = 0; i < 4; i++) {
				double[] at = corners[STICK_FACES[face][i]];
				double u = STICK_PLACES[i == 0 || i == 3 ? 0 : 1];
				double v = STICK_PLACES[i >= 2 ? 2 : face < 2 ? 3 : 4];
				points.add(new Point(at[0], at[1], at[2], u / 16, v / 16));
			}
			quads.add(new Quad(Picture.LEVER, List.copyOf(points), light, false));
		}
	}

	private static List<Quad> pointer(Piece piece, double turns) {
		double angle = turns * 2 * Math.PI;
		List<Quad> quads = new ArrayList<>();
		for (int face = 0; face < KITE_FACES.length; face++) {
			List<Point> points = new ArrayList<>();
			for (int i = 0; i < 4; i++) {
				int corner = KITE_FACES[face][i];
				double[] at = KITE[corner % 4];
				double[] place = KITE_PLACES[face][i];
				points.add(new Point(piece.x() / 16 + at[0] * Math.cos(angle) - at[1] * Math.sin(angle), piece.y() / 16 + (corner < 4 ? 0 : KITE_HEIGHT),
						piece.z() / 16 + at[0] * Math.sin(angle) + at[1] * Math.cos(angle), place[0] / 16, place[1] / 16));
			}
			quads.add(new Quad(Picture.SMOOTH_STONE, List.copyOf(points), face < 2 ? KITE_FLAT_LIGHT : KITE_SIDE_LIGHT, false));
		}
		return quads;
	}

	/**
	 * Some faces of a box.
	 *
	 * @param box where the picture is cut
	 * @param tile the tile of a sheet; 0 for a block of the game, whose picture is one tile
	 * @param moved from there to where the box stands
	 */
	private static void box(List<Quad> quads, Picture picture, Box box, int faces, int tile, int turns, double[] light, Spot moved) {
		boolean sheet = picture.ordinal() <= Picture.ARRAY.ordinal();
		for (int face = 0; face < 6; face++) {
			if ((faces >> face & 1) == 0) {
				continue;
			}
			int turn = turns >> face * 3 & 7;
			List<Point> points = new ArrayList<>();
			for (int i = 0; i < 4; i++) {
				Corner at = MicroGeometry.corner(box, face, i);
				// Above and below the original reads the picture with its top toward FRONT.
				double u = face > 1 ? at.u() : face == 1 ? at.z() : 1 - at.z();
				double v = face > 1 ? at.v() : 1 - at.x();
				u = inside((turn & 1) != 0 ? 1 - u : u);
				v = inside((turn & 2) != 0 ? 1 - v : v);
				double right = (turn & 4) != 0 ? v : u;
				double down = (turn & 4) != 0 ? u : v;
				points.add(new Point(at.x() + moved.x(), at.y() + moved.y(), at.z() + moved.z(),
						sheet ? (tile % SHEET + right) / SHEET : right, sheet ? (tile / SHEET + down) / SHEET : down));
			}
			quads.add(new Quad(picture, List.copyOf(points), light[face], false));
		}
	}

	private static double inside(double place) {
		return Math.clamp(place, MARGIN, 1 - MARGIN);
	}
}
