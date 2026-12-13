package com.goodoldtimes.client.buildcraft;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.buildcraft.factory.QuarryArea;

/**
 * The boxes the quarry renderer draws, free of any game class so plain tests can check them.
 * Every box is {x0, y0, z0, x1, y1, z1} in world coordinates. The arm's sizes and places are those
 * of the 1.2.5 mechanical arm, the outline's those of the 1.2.5 striped box lasers.
 */
final class QuarryRenderGeometry {
	/** Indexes of {@link #arm}'s boxes. */
	static final int X_BEAM = 0;
	static final int Z_BEAM = 1;
	static final int UPRIGHT = 2;
	static final int HEAD = 3;

	/** Thickness of the three beams of the arm. */
	static final double BEAM = 0.5;
	/** Where the beams start, inward from the box's low corner on x and z. */
	static final double BEAM_START = 0.75;
	/** Height of the beams' bottom above the box's top layer. */
	static final double BEAM_LIFT = 0.25;
	/** Offset of a beam from the head position, on the axis across it. */
	static final double BEAM_OFFSET = 0.25;
	/** Side and height of the head, and its offset from the head position on x and z. */
	static final double HEAD_SIDE = 0.2;
	static final double HEAD_HEIGHT = 1.0;
	static final double HEAD_OFFSET = 0.4;
	/** Thickness of an outline laser, and its offset from a block's low corner on the two axes across it. */
	static final double LASER = 0.1;
	static final double LASER_OFFSET = 0.45;
	/** Side of the builder robot's cube. */
	static final double ROBOT = 0.5;
	/** Fastest the robot moves along one axis, in blocks per tick. */
	static final double ROBOT_SPEED = 0.04;
	/** Shortest period of the robot's sway, in ticks. */
	static final double ROBOT_MIN_PERIOD = 200.0;
	/** Stretch of each axis's period (x, y, z), so the three sways drift apart. */
	static final double[] ROBOT_PERIOD_FACTORS = {1.0, 1.37, 1.21};

	private QuarryRenderGeometry() {
	}

	/**
	 * The arm of a quarry at height {@code quarryY} working in {@code box}, its head at
	 * {@code (headX, headY, headZ)}: the beam along x, the beam along z, the upright from above the
	 * head up to the beams, and the head. The beams span the dug area plus half a block, at the
	 * top of the box; the beam along x crosses at the head's z, the beam along z at the head's x.
	 * The upright is empty when the head is within a block of the beams.
	 */
	static double[][] arm(QuarryArea box, int quarryY, double headX, double headY, double headZ) {
		double startX = box.xMin() + BEAM_START;
		double startZ = box.zMin() + BEAM_START;
		double top = quarryY + box.sizeY() - 1 + BEAM_LIFT;
		double xLength = box.digSizeX() + BEAM;
		double zLength = box.digSizeZ() + BEAM;
		double armX = headX + BEAM_OFFSET;
		double armZ = headZ + BEAM_OFFSET;
		double uprightBottom = headY + HEAD_HEIGHT;
		double[][] boxes = new double[4][];
		boxes[X_BEAM] = new double[] {startX, top, armZ, startX + xLength, top + BEAM, armZ + BEAM};
		boxes[Z_BEAM] = new double[] {armX, top, startZ, armX + BEAM, top + BEAM, startZ + zLength};
		boxes[UPRIGHT] = new double[] {armX, uprightBottom, armZ, armX + BEAM, Math.max(top, uprightBottom), armZ + BEAM};
		boxes[HEAD] = new double[] {headX + HEAD_OFFSET, headY, headZ + HEAD_OFFSET,
				headX + HEAD_OFFSET + HEAD_SIDE, headY + HEAD_HEIGHT, headZ + HEAD_OFFSET + HEAD_SIDE};
		return boxes;
	}

	/**
	 * The twelve edges of the box as thin lasers joining the centres of its corner blocks: the
	 * four along x, then the four along y, then the four along z.
	 */
	static double[][] outline(QuarryArea box) {
		double[][] edges = new double[12][];
		int n = 0;
		for (int y : new int[] {box.yMin(), box.yMax()}) {
			for (int z : new int[] {box.zMin(), box.zMax()}) {
				edges[n++] = laser(box.xMin() + 0.5, y + LASER_OFFSET, z + LASER_OFFSET, box.xMax() - box.xMin(), LASER, LASER);
			}
		}
		for (int x : new int[] {box.xMin(), box.xMax()}) {
			for (int z : new int[] {box.zMin(), box.zMax()}) {
				edges[n++] = laser(x + LASER_OFFSET, box.yMin() + 0.5, z + LASER_OFFSET, LASER, box.yMax() - box.yMin(), LASER);
			}
		}
		for (int x : new int[] {box.xMin(), box.xMax()}) {
			for (int y : new int[] {box.yMin(), box.yMax()}) {
				edges[n++] = laser(x + LASER_OFFSET, y + LASER_OFFSET, box.zMin() + 0.5, LASER, LASER, box.zMax() - box.zMin());
			}
		}
		return edges;
	}

	private static double[] laser(double x, double y, double z, double sizeX, double sizeY, double sizeZ) {
		return new double[] {x, y, z, x + sizeX, y + sizeY, z + sizeZ};
	}

	/**
	 * The box cut into pieces of at most one block per side, from its low corner, the last piece
	 * on each axis taking what remains; nothing when a side is not positive. Each piece carries
	 * one repeat of a texture.
	 */
	static List<double[]> pieces(double[] box) {
		double sizeX = box[3] - box[0];
		double sizeY = box[4] - box[1];
		double sizeZ = box[5] - box[2];
		List<double[]> pieces = new ArrayList<>();
		for (int i = 0; i < sizeX; i++) {
			for (int j = 0; j < sizeY; j++) {
				for (int k = 0; k < sizeZ; k++) {
					double x = box[0] + i;
					double y = box[1] + j;
					double z = box[2] + k;
					pieces.add(new double[] {x, y, z, x + Math.min(1.0, sizeX - i), y + Math.min(1.0, sizeY - j), z + Math.min(1.0, sizeZ - k)});
				}
			}
		}
		return pieces;
	}

	/**
	 * Centre of the builder robot at {@code time} ticks: a slow sway on each axis between the
	 * frame's inner faces, never faster than {@link #ROBOT_SPEED}, the robot's cube kept inside,
	 * its phases picked by {@code seed}.
	 * Cosmetic only; the same seed and time give the same place.
	 */
	static double[] robot(QuarryArea box, long seed, double time) {
		int[] min = {box.xMin(), box.yMin(), box.zMin()};
		int[] max = {box.xMax(), box.yMax(), box.zMax()};
		double[] centre = new double[3];
		for (int axis = 0; axis < 3; axis++) {
			double low = min[axis] + 1 + ROBOT / 2;
			double high = max[axis] - ROBOT / 2;
			double middle = (low + high) / 2;
			double half = Math.max(0.0, (high - low) / 2);
			double phase = unit(seed + axis) * 2 * Math.PI;
			// A sine of amplitude a and period p moves at most 2 pi a / p per tick.
			double period = ROBOT_PERIOD_FACTORS[axis] * Math.max(ROBOT_MIN_PERIOD, 2 * Math.PI * half / ROBOT_SPEED);
			centre[axis] = middle + half * Math.sin(2 * Math.PI * time / period + phase);
		}
		return centre;
	}

	/** A fraction in [0, 1) mixed from {@code value}. */
	private static double unit(long value) {
		long z = value * 0x9E3779B97F4A7C15L;
		z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
		z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
		z ^= z >>> 31;
		return (z >>> 11) * 0x1.0p-53;
	}
}
