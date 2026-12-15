package com.goodoldtimes.enderstorage;

/**
 * Geometry of the three dye buttons on the lid of an ender chest, in block-local coordinates.
 *
 * <p>Each button is a box of 8 vertices that turns with the lid around the hinge and then around
 * the block's vertical centre axis by the chest's facing, given as quarter turns (SOUTH 0, WEST 1,
 * NORTH 2, EAST 3). Its hit box is the axis-aligned box between its vertex of lowest
 * {@code x+y+z} and its vertex of highest {@code x+y+z}, as the original; on some facings and lid
 * angles that box is inverted on one axis and cannot be hit.
 */
public final class EnderButtons {
	/** The original's value of pi for the facing turn. */
	private static final double PI = 3.14159;
	/** The original's quarter turn that lays the button flat on the lid. */
	private static final double LAY_FLAT = -1.570795;
	private static final double HINGE_Y = 0.5625;
	private static final double HINGE_Z = 0.0625;
	/** Below this squared distance from the eye a button hit counts (the original's start value). */
	private static final double MAX_HIT_DISTANCE_SQ = 100.0;

	/** Vertices of each button with the lid closed and the chest facing south. */
	private static final double[][][] CLOSED = new double[EnderFrequency.BUTTONS][][];

	static {
		for (int button = 0; button < EnderFrequency.BUTTONS; button++) {
			double[][] v = {
				{0.0, -0.25, -0.0625}, {0.125, -0.25, -0.0625}, {0.125, -0.25, 0.0}, {0.0, -0.25, 0.0},
				{0.0, 0.0, -0.0625}, {0.125, 0.0, -0.0625}, {0.125, 0.0, 0.0}, {0.0, 0.0, 0.0}
			};
			double[] q = quat(1.0, 0.0, 0.0, LAY_FLAT);
			for (double[] p : v) {
				p[0] += 0.25 + 0.1875 * button;
				p[1] += -0.375;
				p[2] += 0.9375;
				rotate(q, p);
			}
			CLOSED[button] = v;
		}
	}

	private EnderButtons() {
	}

	/**
	 * Hit box of a button as {@code {minX, minY, minZ, maxX, maxY, maxZ}} (the lowest and highest
	 * {@code x+y+z} vertices), with the chest turned by {@code quarterTurns} and the lid at
	 * {@code lid} (0 closed, 1 open: {@link EnderLid#radians}).
	 */
	public static double[] box(int button, int quarterTurns, float lid) {
		if (button < 0 || button >= EnderFrequency.BUTTONS) {
			throw new IllegalArgumentException("button " + button);
		}
		double[][] v = new double[8][];
		for (int i = 0; i < 8; i++) {
			v[i] = CLOSED[button][i].clone();
		}
		turn(v, 0.0, HINGE_Y, HINGE_Z, quat(1.0, 0.0, 0.0, EnderLid.radians(lid)));
		turn(v, 0.5, 0.0, 0.5, quat(0.0, 1.0, 0.0, quarterTurns * -0.5 * PI));

		int min = 0;
		double minSum = 100.0;
		for (int i = 0; i < 8; i++) {
			double sum = v[i][0] + v[i][1] + v[i][2];
			if (sum < minSum) {
				minSum = sum;
				min = i;
			}
		}
		int max = 0;
		double maxSum = 0.0;
		for (int i = 0; i < 8; i++) {
			double sum = v[i][0] + v[i][1] + v[i][2];
			if (sum > maxSum) {
				maxSum = sum;
				max = i;
			}
		}
		return new double[] {v[min][0], v[min][1], v[min][2], v[max][0], v[max][1], v[max][2]};
	}

	/**
	 * The button whose box the segment {@code eye → end} enters nearest to the eye, or −1.
	 * Coordinates are block-local; the caller first checks that the block was hit on its top face.
	 */
	public static int hit(double[] eye, double[] end, int quarterTurns, float lid) {
		int closest = -1;
		double closestDistSq = MAX_HIT_DISTANCE_SQ;
		for (int button = 0; button < EnderFrequency.BUTTONS; button++) {
			double[] b = box(button, quarterTurns, lid);
			double[] box = new double[6];
			for (int i = 0; i < 6; i++) {
				box[i] = (float) b[i];
			}
			double[] entry = trace(box, eye, end);
			if (entry != null) {
				double distSq = distSq(entry, eye);
				if (distSq < closestDistSq) {
					closestDistSq = distSq;
					closest = button;
				}
			}
		}
		return closest;
	}

	/** Nearest point where the segment crosses a face of the box, or null (the 1.2.5 block trace). */
	private static double[] trace(double[] box, double[] from, double[] to) {
		double[] best = null;
		for (int axis = 0; axis < 3; axis++) {
			for (int side = 0; side < 2; side++) {
				double[] p = onPlane(from, to, axis, box[axis + 3 * side]);
				if (p != null && inFace(box, p, axis)
					&& (best == null || Math.sqrt(distSq(p, from)) < Math.sqrt(distSq(best, from)))) {
					best = p;
				}
			}
		}
		return best;
	}

	private static double[] onPlane(double[] from, double[] to, int axis, double value) {
		double dx = to[0] - from[0];
		double dy = to[1] - from[1];
		double dz = to[2] - from[2];
		double d = axis == 0 ? dx : axis == 1 ? dy : dz;
		if (d * d < 1.0E-7F) {
			return null;
		}
		double t = (value - from[axis]) / d;
		if (t < 0.0 || t > 1.0) {
			return null;
		}
		return new double[] {from[0] + dx * t, from[1] + dy * t, from[2] + dz * t};
	}

	private static boolean inFace(double[] box, double[] p, int axis) {
		for (int other = 0; other < 3; other++) {
			if (other != axis && (p[other] < box[other] || p[other] > box[other + 3])) {
				return false;
			}
		}
		return true;
	}

	private static double distSq(double[] a, double[] b) {
		double dx = a[0] - b[0];
		double dy = a[1] - b[1];
		double dz = a[2] - b[2];
		return dx * dx + dy * dy + dz * dz;
	}

	private static void turn(double[][] v, double px, double py, double pz, double[] q) {
		for (double[] p : v) {
			p[0] -= px;
			p[1] -= py;
			p[2] -= pz;
			rotate(q, p);
			p[0] += px;
			p[1] += py;
			p[2] += pz;
		}
	}

	/** Quaternion {@code {s, x, y, z}} turning by {@code angle} radians around a unit axis. */
	private static double[] quat(double ax, double ay, double az, double angle) {
		double half = angle * 0.5;
		double sin = Math.sin(half);
		return new double[] {Math.cos(half), ax * sin, ay * sin, az * sin};
	}

	/** Rotates the point in place by the quaternion. */
	private static void rotate(double[] q, double[] v) {
		double s = q[0];
		double x = q[1];
		double y = q[2];
		double z = q[3];
		double w = -x * v[0] - y * v[1] - z * v[2];
		double i = s * v[0] + y * v[2] - z * v[1];
		double j = s * v[1] - x * v[2] + z * v[0];
		double k = s * v[2] + x * v[1] - y * v[0];
		v[0] = i * s - w * x - j * z + k * y;
		v[1] = j * s - w * y + i * z - k * x;
		v[2] = k * s - w * z - i * y + j * x;
	}
}
