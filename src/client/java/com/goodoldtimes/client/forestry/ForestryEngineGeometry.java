package com.goodoldtimes.client.forestry;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.forestry.energy.HeatStage;

/**
 * Shapes of the Forestry engines as the 1.2.5 renderer lays them out, in sixteenths of a block:
 * the boiler (16 x 6 x 16), the trunk (8 x 12 x 8), the piston (12 x 4 x 12) pushed along the
 * facing by the stroke, and the bellows, a 10 x 2 x 10 slice stacked every two sixteenths between
 * the boiler and the piston.
 * <p>
 * Each box is written pointing up, {x0, y0, z0, x1, y1, z1}; {@link #box} turns it to a facing.
 * Every box is square across the facing and centred on the block, so turning it only swaps its
 * range along the facing with the vertical one.
 */
public final class ForestryEngineGeometry {
	/** Furthest the piston goes from rest, in sixteenths. */
	static final float MAX_STEP = 5.99F;
	/** Distance between two bellows slices, in sixteenths. */
	static final int SLICE_PITCH = 2;
	/** Progress of the stroke the item shows, pointing up and cool. */
	public static final float ITEM_PROGRESS = 0.25F;
	/** Size of a block, in sixteenths. */
	static final float BLOCK = 16.0F;

	static final float[] BOILER = {0, 0, 0, 16, 6, 16};
	static final float[] TRUNK = {4, 4, 4, 12, 16, 12};
	/** The piston at rest; the stroke moves it up. */
	static final float[] PISTON = {2, 6, 2, 14, 10, 14};
	/** The lowest bellows slice; the others stand above it. */
	static final float[] SLICE = {3, 5, 3, 13, 7, 13};

	/** The parts of an engine, each with its box at rest. */
	public enum Part {
		BOILER(ForestryEngineGeometry.BOILER), PISTON(ForestryEngineGeometry.PISTON), SLICE(ForestryEngineGeometry.SLICE),
		TRUNK(ForestryEngineGeometry.TRUNK);

		private final float[] atRest;

		Part(float[] atRest) {
			this.atRest = atRest;
		}
	}

	/** One part drawn, {@code offset} sixteenths up from rest. */
	public record Box(Part part, float offset) {
		/** Where the part is, {x0, y0, z0, x1, y1, z1}, pointing up. */
		public float[] corners() {
			return raised(part.atRest, offset);
		}
	}

	/** The six facings of an engine, in the order of the game's directions. */
	enum Facing {
		DOWN(1, -1), UP(1, 1), NORTH(2, -1), SOUTH(2, 1), WEST(0, -1), EAST(0, 1);

		/** 0 for x, 1 for y, 2 for z. */
		final int axis;
		/** 1 toward the positive end of the axis, -1 toward the negative one. */
		final int sign;

		Facing(int axis, int sign) {
			this.axis = axis;
			this.sign = sign;
		}
	}

	private ForestryEngineGeometry() {
	}

	/**
	 * How far the piston is from rest, in sixteenths: out in the first half of the stroke, back in
	 * the second. Outside the stroke (the client ran past its end and waits for the next sync) the
	 * piston is at rest.
	 */
	static float step(float progress) {
		if (progress <= 0.0F || progress >= 1.0F) {
			return 0.0F;
		}
		return progress > 0.5F ? MAX_STEP - (progress - 0.5F) * 2.0F * MAX_STEP : progress * 2.0F * MAX_STEP;
	}

	/** How many bellows slices stand under the piston: one every two sixteenths while their offset is at most {@code step + 2}. */
	static int slices(float step) {
		int count = 0;
		for (int i = 0; i <= step + SLICE_PITCH; i += SLICE_PITCH) {
			count++;
		}
		return count;
	}

	/** {@code box} moved {@code offset} sixteenths up. */
	static float[] raised(float[] box, float offset) {
		return new float[] {box[0], box[1] + offset, box[2], box[3], box[4] + offset, box[5]};
	}

	/** The piston at {@code progress}, pointing up. */
	static float[] piston(float progress) {
		return raised(PISTON, step(progress));
	}

	/** The whole engine at {@code progress}, in the order drawn: boiler, piston, bellows from the lowest slice up, trunk. */
	public static List<Box> boxes(float progress) {
		List<Box> boxes = new ArrayList<>();
		float step = step(progress);
		boxes.add(new Box(Part.BOILER, 0.0F));
		boxes.add(new Box(Part.PISTON, step));
		int slices = slices(step);
		for (int i = 0; i < slices; i++) {
			boxes.add(new Box(Part.SLICE, i * SLICE_PITCH));
		}
		boxes.add(new Box(Part.TRUNK, 0.0F));
		return boxes;
	}

	/**
	 * The up-pointing {@code box} turned to {@code facing}: its vertical range goes along the
	 * facing (mirrored when the facing points to the negative end) and its horizontal range to the
	 * two other axes.
	 */
	static float[] box(float[] box, Facing facing) {
		float along0 = facing.sign > 0 ? box[1] : BLOCK - box[4];
		float along1 = facing.sign > 0 ? box[4] : BLOCK - box[1];
		float[] out = {box[0], box[0], box[0], box[3], box[3], box[3]};
		out[facing.axis] = along0;
		out[facing.axis + 3] = along1;
		return out;
	}

	/** The piston at {@code progress}, turned to {@code facing}. */
	static float[] pistonBox(Facing facing, float progress) {
		return box(piston(progress), facing);
	}

	/** Rows of a screen's flame that follow the burn time; two more are always drawn under them. */
	static final int FLAME_ROWS = 12;
	/** Height of a biogas engine gauge, in pixels. */
	static final int GAUGE_HEIGHT = 58;

	/** {@code size} x value / full, rounded down; 0 with no full mark. */
	static int scaled(int value, int full, int size) {
		if (full == 0) {
			return 0;
		}
		return (int) ((long) value * size / full);
	}

	/** Rows of the flame's burn-time part, 0 to 12: the burn time left scaled to 12. */
	static int flameRows(int burnTime, int totalBurnTime) {
		return scaled(burnTime, totalBurnTime, FLAME_ROWS);
	}

	/** The trunk's sheet by stage: low when cool (and past the maximum heat), medium, high, highest. */
	static String trunkSheet(HeatStage stage) {
		return switch (stage) {
			case WARMED_UP -> "forestry_engine_trunk_medium";
			case OPERATING -> "forestry_engine_trunk_high";
			case OVERHEATING -> "forestry_engine_trunk_highest";
			case COOL, EXPLODING -> "forestry_engine_trunk_low";
		};
	}
}
