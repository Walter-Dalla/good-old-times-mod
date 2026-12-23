package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.portalgun.rule.PortalPlane;

/**
 * Where the image of a portal is taken from, free of any game class so plain tests can check it. The
 * camera stands at the linked portal and follows the direction in which the viewer looks at this one,
 * within narrow limits: the values are those of the 1.2.5 mod ({@code docs/modpack/portal-gun-visao.md}).
 */
final class PortalViewCamera {
	/** Radians the original turns per quarter turn; not exactly half of pi. */
	private static final float QUARTER_TURN = 1.57075F;
	/** Radians the original takes from the direction's angle to get a yaw; not exactly half of pi either. */
	private static final double YAW_ORIGIN = 1.57;
	private static final float DEGREES = (float) (180.0 / Math.PI);
	/** Eye height the 1.2.5 game adds to the point the mod gives its camera, a player. */
	private static final double EYE_HEIGHT = 1.62;
	/** Blocks the camera's point is lowered by at a floor, a ceiling and a wall exit. */
	private static final double FLOOR_DROP = 2.0;
	private static final double CEILING_DROP = 1.0;
	private static final double WALL_DROP = 1.62;
	private static final float MAX_YAW_DEVIATION = 35.0F;
	private static final float MAX_PITCH = 17.0F;
	private static final float CEILING_PITCH = -15.0F;
	/** Degrees from the bottom to the top of the projection at a wall exit, and at a floor or ceiling exit. */
	private static final float WALL_FIELD_OF_VIEW = 70.0F + 1.7F * 40.0F;
	private static final float TURNED_FIELD_OF_VIEW = 90.0F;
	/** Pixels of the original's image, and the height the 1.2.5 game projects for: the image is its lower rows. */
	private static final int IMAGE_WIDTH = 683;
	private static final int IMAGE_HEIGHT = 1355;
	private static final int PROJECTED_HEIGHT = 2048;
	/** The image's sizes by level: the original's, a half and a quarter of it. */
	private static final int[] WIDTHS = {IMAGE_WIDTH, 342, 171};
	private static final int[] HEIGHTS = {IMAGE_HEIGHT, 678, 339};
	/** Share of a smaller image's height the portal must be below on screen for that image to be taken. */
	private static final double SHRINK_BELOW = 0.8;
	/** From the supporting block to the portal's centre. */
	private static final double CENTRE_DEPTH = 0.05;

	private PortalViewCamera() {
	}

	/**
	 * The camera of one image.
	 *
	 * @param x     the eye, with {@code y} and {@code z}. The 1.2.5 game draws every first person view
	 *              from 0.1 block behind this point, against the camera's forward; that step is not in here
	 * @param yaw   degrees, 0 looking at +z and 90 at -x
	 * @param pitch degrees, positive looking down
	 * @param roll  quarter turns; the original rolls the camera by -90 degrees for each
	 * @param turn  degrees the world is turned about its x axis, around the eye, before the rest
	 */
	record Pose(double x, double y, double z, float yaw, float pitch, int roll, int turn) {
	}

	/**
	 * The camera for the image of the portal {@code in}, linked to {@code out}. The cells are the
	 * bottom ones, those that own the link.
	 *
	 * @param viewerX the viewer's <b>eye</b>, with {@code viewerY} and {@code viewerZ}. The original reads
	 *                the player's position, and in 1.2.5 the local player's y is 1.62 above the feet, at the
	 *                eyes; the caller passes the eye position of the frame
	 */
	static Pose camera(PortalPlane in, int inX, int inY, int inZ, PortalPlane out, int outX, int outY, int outZ,
			double viewerX, double viewerY, double viewerZ) {
		double[] entry = focalPoint(in, inX, inY, inZ);
		double[] exit = focalPoint(out, outX, outY, outZ);
		double[] look = normalised(entry[0] - viewerX, entry[1] - viewerY, entry[2] - viewerZ);
		// Into the entry portal's frame, then out through the exit portal's.
		look = turnY(look, QUARTER_TURN * turnsY(in));
		look = turnX(look, QUARTER_TURN * turnsX(in));
		look = turnX(look, QUARTER_TURN * turnsX(out));
		look = turnY(look, -QUARTER_TURN * (turnsY(out) + 2));

		return switch (out.set()) {
			case PortalPlane.FLOOR -> new Pose(exit[0], exit[1] - FLOOR_DROP + EYE_HEIGHT, exit[2],
					limitedYaw((float) Math.atan2(-look[0], look[1]) * DEGREES, 0.0F),
					limitedPitch((float) Math.atan2(look[2], look[1]) * DEGREES), turnsY(out), 90);
			case PortalPlane.CEILING -> new Pose(exit[0], exit[1] - CEILING_DROP + EYE_HEIGHT, exit[2],
					limitedYaw((float) Math.atan2(-look[0], look[1]) * DEGREES - 180.0F, 0.0F),
					CEILING_PITCH, turnsY(out), -90);
			default -> new Pose(exit[0], exit[1] - WALL_DROP + EYE_HEIGHT, exit[2],
					limitedYaw((float) (Math.atan2(look[2], look[0]) - YAW_ORIGIN) * DEGREES % 360.0F, turnsY(out) * 90.0F),
					limitedPitch((float) Math.atan2(look[1], Math.sqrt(look[0] * look[0] + look[2] * look[2])) * -DEGREES), 0, 0);
		};
	}

	/**
	 * The camera's forward and up unit vectors in the world: {forward x, y, z, up x, y, z}. The 1.2.5
	 * camera applies to a point of the world the turn, the yaw, the pitch and the roll, in this order,
	 * and looks along -z with +y up; this undoes them from the last to the first.
	 */
	static double[] forwardAndUp(Pose pose) {
		double[] forward = toWorld(pose, new double[] {0.0, 0.0, -1.0});
		double[] up = toWorld(pose, new double[] {0.0, 1.0, 0.0});
		return new double[] {forward[0], forward[1], forward[2], up[0], up[1], up[2]};
	}

	/** Degrees from the bottom to the top of the projection {@link #aspect} belongs to. */
	static float fieldOfView(PortalPlane out) {
		return out.set() == PortalPlane.WALL ? WALL_FIELD_OF_VIEW : TURNED_FIELD_OF_VIEW;
	}

	/** Whether the image has only terrain, water, weather and clouds: no entity, block entity or particle. */
	static boolean terrainOnly(PortalPlane out) {
		return out.set() != PortalPlane.WALL;
	}

	/** Width over height of the projection, which is taller than the image: see {@link #crop}. */
	static float aspect() {
		return (float) IMAGE_WIDTH / PROJECTED_HEIGHT;
	}

	/**
	 * What turns the symmetric projection's x and y (-1 to 1) into the image's, which is the lower part
	 * of it: {scaleX, scaleY, offsetX, offsetY}, scale first.
	 */
	static float[] crop() {
		float scale = (float) PROJECTED_HEIGHT / IMAGE_HEIGHT;
		return new float[] {1.0F, scale, 0.0F, scale - 1.0F};
	}

	/** Fraction of the image's height, from its bottom, at which the camera's axis lies. */
	static float horizon() {
		return PROJECTED_HEIGHT / 2.0F / IMAGE_HEIGHT;
	}

	/** Where in a cell's block, {x, y, z}, the portal's centre sits: near the supporting block. */
	static double[] centre(PortalPlane plane) {
		double[] centre = {0.5, 0.5, 0.5};
		switch (plane.set()) {
			case PortalPlane.CEILING -> centre[1] = 1.0 - CENTRE_DEPTH;
			case PortalPlane.FLOOR -> centre[1] = CENTRE_DEPTH;
			default -> {
				switch (plane.type()) {
					case 1 -> centre[2] = CENTRE_DEPTH;
					case 2 -> centre[0] = 1.0 - CENTRE_DEPTH;
					case 3 -> centre[2] = 1.0 - CENTRE_DEPTH;
					default -> centre[0] = CENTRE_DEPTH;
				}
			}
		}
		return centre;
	}

	/** Whether the eye is on the open side of the face the portal lies on; (x, y, z) is either cell. */
	static boolean inFront(PortalPlane plane, int x, int y, int z, double eyeX, double eyeY, double eyeZ) {
		return switch (plane.set()) {
			case PortalPlane.CEILING -> eyeY < y + 1;
			case PortalPlane.FLOOR -> eyeY > y;
			default -> switch (plane.type()) {
				case 1 -> eyeZ > z;
				case 2 -> eyeX < x + 1;
				case 3 -> eyeZ < z + 1;
				default -> eyeX > x;
			};
		};
	}

	/**
	 * The size of image, 0 the largest, for a portal {@code distance} blocks away: the smallest that is
	 * not below the portal's height on screen. A larger one is taken at once, a smaller one only when
	 * the portal is clearly below it, so that a viewer standing at a border does not make it flap.
	 *
	 * @param fovDegrees   the viewer's vertical field of view
	 * @param screenHeight pixels
	 * @param current      the level the portal has now; the smallest, 2, for a portal without an image
	 */
	static int imageLevel(double distance, double fovDegrees, int screenHeight, int current) {
		// A portal is 2 blocks tall and the screen shows 2 x distance x tan(fov / 2) blocks.
		double projected = screenHeight / (distance * Math.tan(Math.toRadians(fovDegrees) / 2.0));
		int level = current;
		while (level > 0 && projected > HEIGHTS[level]) {
			level--;
		}
		while (level < HEIGHTS.length - 1 && projected < SHRINK_BELOW * HEIGHTS[level + 1]) {
			level++;
		}
		return level;
	}

	static int imageWidth(int level) {
		return WIDTHS[level];
	}

	static int imageHeight(int level) {
		return HEIGHTS[level];
	}

	private static double[] toWorld(Pose pose, double[] vector) {
		double roll = Math.toRadians(pose.roll() * 90.0);
		double[] rolled = {
				vector[0] * Math.cos(roll) - vector[1] * Math.sin(roll),
				vector[0] * Math.sin(roll) + vector[1] * Math.cos(roll),
				vector[2]};
		// The game's rotation about x runs against turnX, its rotation about y with turnY: this is the way back.
		double[] pitched = turnX(rolled, Math.toRadians(pose.pitch()));
		double[] yawed = turnY(pitched, -Math.toRadians(pose.yaw() + 180.0));
		return turnX(yawed, Math.toRadians(pose.turn()));
	}

	/** The point the original measures directions from and puts the camera at: the middle of the top cell's plane. */
	private static double[] focalPoint(PortalPlane plane, int x, int y, int z) {
		double[] offset = {0.0, plane.set() == PortalPlane.CEILING ? -1.0 : 1.0, -0.5};
		offset = turnX(offset, -QUARTER_TURN * turnsX(plane));
		offset = turnY(offset, -QUARTER_TURN * turnsY(plane));
		return new double[] {x + 0.5 + offset[0], y + 0.5 + offset[1], z + 0.5 + offset[2]};
	}

	private static int turnsX(PortalPlane plane) {
		return switch (plane.set()) {
			case PortalPlane.CEILING -> 1;
			case PortalPlane.FLOOR -> -1;
			default -> 0;
		};
	}

	private static int turnsY(PortalPlane plane) {
		return plane.type() - 1;
	}

	private static float limitedYaw(float yaw, float straight) {
		float wrapped = straight - yaw > 180.0F ? yaw + 360.0F : yaw;
		float deviation = wrapped - straight;
		return Math.abs(deviation) > MAX_YAW_DEVIATION ? straight + Math.signum(deviation) * MAX_YAW_DEVIATION : wrapped;
	}

	private static float limitedPitch(float pitch) {
		return Math.clamp(pitch, -MAX_PITCH, MAX_PITCH);
	}

	/** Zero for a viewer standing on the point itself, as the 1.2.5 vector. */
	private static double[] normalised(double x, double y, double z) {
		double length = Math.sqrt(x * x + y * y + z * z);
		return length < 1.0E-4 ? new double[3] : new double[] {x / length, y / length, z / length};
	}

	/** The 1.2.5 vector's turn about x: from +z towards +y for a positive angle. */
	private static double[] turnX(double[] vector, double angle) {
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		return new double[] {vector[0], vector[1] * cos + vector[2] * sin, vector[2] * cos - vector[1] * sin};
	}

	/** The 1.2.5 vector's turn about y: from +z towards +x for a positive angle. */
	private static double[] turnY(double[] vector, double angle) {
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		return new double[] {vector[0] * cos + vector[2] * sin, vector[1], vector[2] * cos - vector[0] * sin};
	}
}
