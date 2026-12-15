package com.goodoldtimes.client.logisticspipes;

import com.goodoldtimes.buildcraft.energy.MjSide;

/**
 * The boxes drawn over a logistics pipe, free of any game class so plain tests can check them.
 * Every box is {x0, y0, z0, x1, y1, z1} in block units from the pipe's block.
 */
final class LogisticsOverlayGeometry {
	/** Bounds of a pipe's core, and of an arm across its axis, in the model {@code block/pipe_arm}. */
	private static final float CORE_MIN = 0.25F;
	private static final float CORE_MAX = 0.75F;
	/** What keeps two faces from being drawn in the same plane, where they would flicker. */
	private static final float GAP = 1.0F / 512.0F;

	/** Half the thickness of a beam: the original's lasers are a tenth of a block thick. */
	private static final float BEAM_HALF = 0.05F;

	private LogisticsOverlayGeometry() {
	}

	/**
	 * A box over the model's arm on {@code face}: a hair wider on the four sides around it, and as
	 * much shorter at both ends, clear of the core's face and of the arm's own end.
	 */
	static float[] armShell(MjSide face) {
		float min = CORE_MIN - GAP;
		float max = CORE_MAX + GAP;
		float near = GAP;
		float far = 1.0F - GAP;
		return switch (face) {
			case DOWN -> new float[] {min, near, min, max, min, max};
			case UP -> new float[] {min, max, min, max, far, max};
			case NORTH -> new float[] {min, min, near, max, max, min};
			case SOUTH -> new float[] {min, min, max, max, max, far};
			case WEST -> new float[] {near, min, min, min, max, max};
			case EAST -> new float[] {max, min, min, far, max, max};
		};
	}

	/**
	 * The beam from the centre of one block to the centre of another on the same axis.
	 *
	 * @param from the x, y and z of the first block, in blocks from the pipe the box is drawn from
	 * @param to   those of the second, which differs from the first on one axis only
	 */
	static float[] segment(int[] from, int[] to) {
		float[] box = new float[6];
		for (int axis = 0; axis < 3; axis++) {
			float half = from[axis] == to[axis] ? BEAM_HALF : 0.0F;
			box[axis] = Math.min(from[axis], to[axis]) + 0.5F - half;
			box[axis + 3] = Math.max(from[axis], to[axis]) + 0.5F + half;
		}
		return box;
	}
}
