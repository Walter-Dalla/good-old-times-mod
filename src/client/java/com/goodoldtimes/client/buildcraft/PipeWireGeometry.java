package com.goodoldtimes.client.buildcraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.gate.WireColor;

/**
 * The boxes of the wires and the gate drawn on a pipe, free of any game class so plain tests can
 * check them. Every box is {x0, y0, z0, x1, y1, z1} in block units; the sizes and places are those
 * of the 1.2.5 pipe renderer.
 * <p>
 * Each wire colour runs along its own edge of the pipe's core: a thin bar 0.05 block across, on the
 * outer side of its centre line. Alone, a wire draws three bars along the core's edges meeting at
 * its corner, plus the corner cube. Towards each neighbour it joins, the bar on that axis reaches
 * the block's face; a bar that leaves the core on one side only while the wire also turns on
 * another axis stops at the corner when the corner is on that side, and otherwise the corner cube
 * is added to close the turn.
 * <p>
 * The gate shows a flat plate 0.1 thick and 0.4 wide just outside the core, on each face where the
 * pipe has no connection.
 */
final class PipeWireGeometry {
	/** The core of a pipe, from its low face to its high face on each axis. */
	static final float CORE_MIN = 0.25F;
	static final float CORE_MAX = 0.75F;
	/** Thickness of a wire bar. */
	static final float WIRE = 0.05F;
	/** The gate plate: from the core's face outward, and its square across. */
	static final float GATE_DEPTH = 0.1F;
	static final float GATE_MIN = 0.3F;
	static final float GATE_MAX = 0.7F;

	private PipeWireGeometry() {
	}

	/** The point of the core where the wire of {@code color} runs, {x, y, z}: one corner each. */
	static float[] centre(WireColor color) {
		return switch (color) {
			case RED -> new float[] {CORE_MIN, CORE_MAX, CORE_MIN};
			case BLUE -> new float[] {CORE_MAX, CORE_MAX, CORE_MAX};
			case GREEN -> new float[] {CORE_MAX, CORE_MIN, CORE_MIN};
			case YELLOW -> new float[] {CORE_MIN, CORE_MIN, CORE_MAX};
		};
	}

	/**
	 * The bars of the wire of {@code color} in a pipe whose wire of that colour joins the
	 * neighbours on {@code joined}: the bar along z, then along x, then along y, then the corner
	 * cube, each only when drawn.
	 */
	static List<float[]> wire(WireColor color, Set<MjSide> joined) {
		float[] c = centre(color);
		float[] min = {CORE_MIN, CORE_MIN, CORE_MIN};
		float[] max = {CORE_MAX, CORE_MAX, CORE_MAX};
		boolean[] found = new boolean[3];
		reach(joined, MjSide.WEST, MjSide.EAST, 0, min, max, found);
		reach(joined, MjSide.DOWN, MjSide.UP, 1, min, max, found);
		reach(joined, MjSide.NORTH, MjSide.SOUTH, 2, min, max, found);
		boolean corner = false;
		for (int axis = 0; axis < 3; axis++) {
			boolean turns = found[(axis + 1) % 3] || found[(axis + 2) % 3];
			if (!turns) {
				continue;
			}
			if (min[axis] == 0.0F && max[axis] != 1.0F) {
				// Leaves the core on the low side only.
				if (c[axis] == CORE_MIN) {
					max[axis] = CORE_MIN;
				} else {
					corner = true;
				}
			}
			if (min[axis] != 0.0F && max[axis] == 1.0F) {
				// Leaves the core on the high side only.
				if (c[axis] == CORE_MAX) {
					min[axis] = CORE_MAX;
				} else {
					corner = true;
				}
			}
		}
		boolean any = found[0] || found[1] || found[2];
		float[] low = new float[3];
		float[] high = new float[3];
		for (int axis = 0; axis < 3; axis++) {
			low[axis] = c[axis] == CORE_MIN ? c[axis] - WIRE : c[axis];
			high[axis] = c[axis] == CORE_MIN ? c[axis] : c[axis] + WIRE;
		}
		List<float[]> boxes = new ArrayList<>(4);
		if (min[2] != CORE_MIN || max[2] != CORE_MAX || !any) {
			boxes.add(new float[] {low[0], low[1], min[2], high[0], high[1], max[2]});
		}
		if (min[0] != CORE_MIN || max[0] != CORE_MAX || !any) {
			boxes.add(new float[] {min[0], low[1], low[2], max[0], high[1], high[2]});
		}
		if (min[1] != CORE_MIN || max[1] != CORE_MAX || !any) {
			boxes.add(new float[] {low[0], min[1], low[2], high[0], max[1], high[2]});
		}
		if (corner || !any) {
			boxes.add(new float[] {low[0], low[1], low[2], high[0], high[1], high[2]});
		}
		return boxes;
	}

	/**
	 * Whether a pipe's wire goes on into the neighbour pipe on one side: the neighbour carries the
	 * same wire, and either of the two is a structure pipe or each pipe is connected towards the
	 * other on the shared side.
	 */
	static boolean joins(boolean neighbourWired, boolean structureHere, boolean structureThere, boolean connectedHere,
			boolean connectedThere) {
		return neighbourWired && (structureHere || structureThere || connectedHere && connectedThere);
	}

	/** Stretches the bar of {@code axis} to the face of each side joined. */
	private static void reach(Set<MjSide> joined, MjSide lowSide, MjSide highSide, int axis, float[] min, float[] max, boolean[] found) {
		if (joined.contains(lowSide)) {
			min[axis] = 0.0F;
			found[axis] = true;
		}
		if (joined.contains(highSide)) {
			max[axis] = 1.0F;
			found[axis] = true;
		}
	}

	/**
	 * The gate's plates of a pipe connected on {@code connected}: one per other face, in the order
	 * west, east, down, up, north, south.
	 */
	static List<float[]> gate(Set<MjSide> connected) {
		List<float[]> boxes = new ArrayList<>(6);
		float in = CORE_MIN - GATE_DEPTH;
		float out = CORE_MAX + GATE_DEPTH;
		if (!connected.contains(MjSide.WEST)) {
			boxes.add(new float[] {in, GATE_MIN, GATE_MIN, CORE_MIN, GATE_MAX, GATE_MAX});
		}
		if (!connected.contains(MjSide.EAST)) {
			boxes.add(new float[] {CORE_MAX, GATE_MIN, GATE_MIN, out, GATE_MAX, GATE_MAX});
		}
		if (!connected.contains(MjSide.DOWN)) {
			boxes.add(new float[] {GATE_MIN, in, GATE_MIN, GATE_MAX, CORE_MIN, GATE_MAX});
		}
		if (!connected.contains(MjSide.UP)) {
			boxes.add(new float[] {GATE_MIN, CORE_MAX, GATE_MIN, GATE_MAX, out, GATE_MAX});
		}
		if (!connected.contains(MjSide.NORTH)) {
			boxes.add(new float[] {GATE_MIN, GATE_MIN, in, GATE_MAX, GATE_MAX, CORE_MIN});
		}
		if (!connected.contains(MjSide.SOUTH)) {
			boxes.add(new float[] {GATE_MIN, GATE_MIN, CORE_MAX, GATE_MAX, GATE_MAX, out});
		}
		return boxes;
	}
}
