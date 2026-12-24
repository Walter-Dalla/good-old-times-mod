package com.goodoldtimes.client.forestry;

import com.goodoldtimes.client.forestry.BioGeneratorGeometry.Facing;
import com.goodoldtimes.client.forestry.PlanterGeometry.Face;
import com.goodoldtimes.client.forestry.PlanterGeometry.FaceUv;

/**
 * The apiarist's chest as the 1.2.5 renderer draws it: one box the size of the block, unwrapped from the
 * corner of its sheet. Like the other machines ({@link BioGeneratorGeometry}) the box is laid on its side
 * and turned to the facing: the top of the unwrap, with the latch, is the front, and its east side, with
 * the comb, is the top.
 */
public final class ApiaristChestGeometry {
	/** The upright box, {x0, y0, z0, x1, y1, z1}, in sixteenths of a block. */
	static final float[] BOX = {0, 0, 0, 16, 16, 16};
	public static final int SHEET_WIDTH = 64;
	public static final int SHEET_HEIGHT = 32;
	private static final int SIDE = 16;

	private ApiaristChestGeometry() {
	}

	/** How far the box is laid on its side, about z, before {@link #turnDegrees}. */
	static float laidDegrees() {
		return BioGeneratorGeometry.QUARTER;
	}

	/** The clockwise turn of the laid box about the vertical axis, seen from above. */
	static float turnDegrees(Facing facing) {
		return facing.turnDegrees();
	}

	/** The part of the sheet on a face of the item, which the original shows as a chest that faces east. */
	public static FaceUv itemFace(Face face) {
		int[][] corners = corners(face);
		int[][] uv = new int[4][];
		for (int i = 0; i < 4; i++) {
			// the turns of the east facing take the upright point (x, y, z) to (y, x, -z)
			uv[i] = unwrap(corners[i][1] > 0, corners[i][0] > 0, corners[i][2] < 0, face);
		}
		// a block model's face turned 90 degrees starts its sheet at the top right corner
		return uv[0][0] == uv[1][0] ? new FaceUv(uv[0][0], uv[0][1], uv[2][0], uv[2][1], 0)
				: new FaceUv(uv[3][0], uv[3][1], uv[1][0], uv[1][1], 90);
	}

	/** The corners of a face from the centre: top left, bottom left, bottom right, top right, seen from outside. */
	private static int[][] corners(Face face) {
		return switch (face) {
			case DOWN -> new int[][] {{-1, -1, 1}, {-1, -1, -1}, {1, -1, -1}, {1, -1, 1}};
			case UP -> new int[][] {{-1, 1, -1}, {-1, 1, 1}, {1, 1, 1}, {1, 1, -1}};
			case NORTH -> new int[][] {{1, 1, -1}, {1, -1, -1}, {-1, -1, -1}, {-1, 1, -1}};
			case SOUTH -> new int[][] {{-1, 1, 1}, {-1, -1, 1}, {1, -1, 1}, {1, 1, 1}};
			case WEST -> new int[][] {{-1, 1, -1}, {-1, -1, -1}, {-1, -1, 1}, {-1, 1, 1}};
			case EAST -> new int[][] {{1, 1, 1}, {1, -1, 1}, {1, -1, -1}, {1, 1, -1}};
		};
	}

	/** The pixel of a corner of the upright box, on the side of it that is {@code face} of the item. */
	private static int[] unwrap(boolean highX, boolean highY, boolean highZ, Face face) {
		return switch (face) {
			case UP, DOWN -> new int[] {highX ? (highZ ? 3 : 2) * SIDE : highZ ? 0 : SIDE, (highY ? 2 : 1) * SIDE};
			case EAST, WEST -> new int[] {SIDE + (highY ? SIDE : 0) + (highX ? SIDE : 0), highZ ? 0 : SIDE};
			case NORTH, SOUTH -> new int[] {highZ ? (highX ? 3 : 4) * SIDE : SIDE + (highX ? SIDE : 0), (highY ? 2 : 1) * SIDE};
		};
	}
}
