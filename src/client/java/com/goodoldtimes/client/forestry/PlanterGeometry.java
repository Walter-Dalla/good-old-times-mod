package com.goodoldtimes.client.forestry;

import java.util.List;

/**
 * The planter as the 1.2.5 renderer draws it: four boxes, each over its own skin
 * ({@code <planter>_<part>}), the same for every planter and every placement. Skins are cut out, never
 * blended.
 * <p>
 * The original lays its boxes out upside down and gives the placed planter half a turn, so a box keeps
 * both forms: {@link Box#model} with its {@link Box#turn} for a model part, which unwraps a skin as
 * 1.2.5 did, and {@link Box#corners} with {@link #faceUv} for an item model. The mills share both
 * ({@link MillGeometry}).
 */
public final class PlanterGeometry {
	/** Size of every skin file, in pixels. */
	public static final int SKIN_WIDTH = 64;
	public static final int SKIN_HEIGHT = 32;

	private static final float CENTRE = 8.0F;

	private static final List<Box> BOXES = boxes(Turn.HALF_ABOUT_Z);
	private static final List<Box> ITEM_BOXES = boxes(Turn.QUARTER_BACK_ABOUT_Z);

	/** How a model part is turned about the centre of the block, in degrees about the game's positive axes. */
	public enum Turn {
		NONE(0, 0),
		HALF_ABOUT_Z(0, 180),
		QUARTER_BACK_ABOUT_Z(0, -90),
		QUARTER_ABOUT_Y(90, 0);

		private final float degreesAboutY;
		private final float degreesAboutZ;

		Turn(float degreesAboutY, float degreesAboutZ) {
			this.degreesAboutY = degreesAboutY;
			this.degreesAboutZ = degreesAboutZ;
		}

		public float degreesAboutY() {
			return degreesAboutY;
		}

		public float degreesAboutZ() {
			return degreesAboutZ;
		}

		/** Where the turn takes a point told from the centre. */
		private float[] apply(float x, float y, float z) {
			return switch (this) {
				case NONE -> new float[] {x, y, z};
				case HALF_ABOUT_Z -> new float[] {-x, -y, z};
				case QUARTER_BACK_ABOUT_Z -> new float[] {y, -x, z};
				case QUARTER_ABOUT_Y -> new float[] {z, y, -x};
			};
		}

		/** The point the turn takes to this one. */
		private float[] undo(float x, float y, float z) {
			return switch (this) {
				case NONE, HALF_ABOUT_Z -> apply(x, y, z);
				case QUARTER_BACK_ABOUT_Z -> new float[] {-y, x, z};
				case QUARTER_ABOUT_Y -> new float[] {-z, y, x};
			};
		}
	}

	/** A face of the drawn box and where its corners are: top left, bottom left, bottom right, top right, seen from outside. */
	public enum Face {
		DOWN(new int[][] {{-1, -1, 1}, {-1, -1, -1}, {1, -1, -1}, {1, -1, 1}}),
		UP(new int[][] {{-1, 1, -1}, {-1, 1, 1}, {1, 1, 1}, {1, 1, -1}}),
		NORTH(new int[][] {{1, 1, -1}, {1, -1, -1}, {-1, -1, -1}, {-1, 1, -1}}),
		SOUTH(new int[][] {{-1, 1, 1}, {-1, -1, 1}, {1, -1, 1}, {1, 1, 1}}),
		WEST(new int[][] {{-1, 1, -1}, {-1, -1, -1}, {-1, -1, 1}, {-1, 1, 1}}),
		EAST(new int[][] {{1, 1, 1}, {1, -1, 1}, {1, -1, -1}, {1, 1, -1}});

		private final int[][] corners;

		Face(int[][] corners) {
			this.corners = corners;
		}
	}

	/**
	 * One box of a machine.
	 *
	 * @param part the end of its skin's name
	 * @param model its corners {x0, y0, z0, x1, y1, z1} before the turn, in sixteenths of a block
	 * @param turn the turn of the model part about the centre of the block
	 * @param textureU where its unwrap starts in the skin, in pixels
	 * @param textureV the same, down the skin
	 */
	public record Box(String part, float[] model, Turn turn, int textureU, int textureV) {
		/** The corners {x0, y0, z0, x1, y1, z1} as drawn, in sixteenths of a block. */
		public float[] corners() {
			float[] a = turn.apply(model[0] - CENTRE, model[1] - CENTRE, model[2] - CENTRE);
			float[] b = turn.apply(model[3] - CENTRE, model[4] - CENTRE, model[5] - CENTRE);
			float[] corners = new float[6];
			for (int axis = 0; axis < 3; axis++) {
				corners[axis] = Math.min(a[axis], b[axis]) + CENTRE;
				corners[axis + 3] = Math.max(a[axis], b[axis]) + CENTRE;
			}
			return corners;
		}
	}

	/**
	 * The skin of one face as a block model names it, but in pixels of the skin: {@code u0} above
	 * {@code u1}, or {@code v0} above {@code v1}, mirrors it.
	 *
	 * @param rotation the {@code rotation} of the model's face, 0 or 90
	 */
	public record FaceUv(int u0, int v0, int u1, int v1, int rotation) {
	}

	private PlanterGeometry() {
	}

	/** Base, ceiling, terrarium and showcase of a placed planter, in the order they are drawn. */
	public static List<Box> boxes() {
		return BOXES;
	}

	/** The same four boxes as the item shows them: the planter lies on its side, its base to the east. */
	public static List<Box> itemBoxes() {
		return ITEM_BOXES;
	}

	private static List<Box> boxes(Turn turn) {
		return List.of(
				centred("base", -8, 4, -8, 16, 4, 16, turn),
				centred("ceiling", -8, -8, -8, 16, 4, 16, turn),
				centred("terrarium", -6, -7, -6, 12, 12, 12, turn),
				centred("showcase", -4, -4, -4, 8, 8, 8, turn));
	}

	/** A box told, as the original does, by its first corner from the centre and its size. */
	static Box centred(String part, int x, int y, int z, int sizeX, int sizeY, int sizeZ, Turn turn) {
		float[] model = {x + CENTRE, y + CENTRE, z + CENTRE, x + sizeX + CENTRE, y + sizeY + CENTRE, z + sizeZ + CENTRE};
		return new Box(part, model, turn, 0, 0);
	}

	/** The part of the skin on one face of the box as drawn, by the 1.2.5 unwrap of a model box. */
	public static FaceUv faceUv(Box box, Face face) {
		float[][] model = new float[4][];
		for (int i = 0; i < 4; i++) {
			int[] corner = face.corners[i];
			model[i] = box.turn().undo(corner[0], corner[1], corner[2]);
		}
		// the axis along which the corners do not differ tells the face of the model box
		int axis = 0;
		while (model[0][axis] != model[1][axis] || model[1][axis] != model[2][axis]) {
			axis++;
		}
		int[][] uv = new int[4][];
		for (int i = 0; i < 4; i++) {
			uv[i] = unwrap(box, axis, model[i]);
		}
		// a block model's face turned 90 degrees starts its skin at the top right corner
		return uv[0][0] == uv[1][0]
				? new FaceUv(uv[0][0], uv[0][1], uv[2][0], uv[2][1], 0)
				: new FaceUv(uv[3][0], uv[3][1], uv[1][0], uv[1][1], 90);
	}

	/** The pixel of a corner of the model box, {@code corner} telling which, on its face across {@code axis}. */
	private static int[] unwrap(Box box, int axis, float[] corner) {
		int sizeX = (int) (box.model()[3] - box.model()[0]);
		int sizeY = (int) (box.model()[4] - box.model()[1]);
		int sizeZ = (int) (box.model()[5] - box.model()[2]);
		boolean highX = corner[0] > 0;
		boolean highY = corner[1] > 0;
		boolean highZ = corner[2] > 0;
		// the upper band holds the two faces across y, the lower one the four others side by side
		int v = axis == 1 ? highZ ? 0 : sizeZ : highY ? sizeZ + sizeY : sizeZ;
		int u = switch (axis) {
			case 0 -> highX ? sizeZ + sizeX + (highZ ? sizeZ : 0) : highZ ? 0 : sizeZ;
			case 1 -> sizeZ + (highY ? sizeX : 0) + (highX ? sizeX : 0);
			default -> highZ ? 2 * sizeZ + sizeX + (highX ? 0 : sizeX) : sizeZ + (highX ? sizeX : 0);
		};
		return new int[] {box.textureU() + u, box.textureV() + v};
	}
}
