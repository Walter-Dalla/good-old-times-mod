package com.goodoldtimes.client.buildcraft;

import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.transport.FluidPipeRule;
import com.goodoldtimes.buildcraft.transport.PowerPipeRule;
import com.goodoldtimes.buildcraft.transport.TravelingItem;

/**
 * The sizes and places the three pipe renderers draw, free of any game class so plain tests can
 * check them. Every box is {x0, y0, z0, x1, y1, z1} in block units. The values are those of the
 * 1.2.5 pipe renderer.
 */
final class PipeRenderGeometry {
	/** Fill steps of a liquid box; a full section is drawn at step 39. */
	static final int LIQUID_STAGES = 40;
	/** Inner bounds of the liquid in the pipe's core, just inside the pipe walls. */
	static final float CORE_MIN = 0.26F;
	static final float CORE_MAX = 0.74F;
	/** Half width of a vertical arm's liquid box, and of the centre's when it grows in width, when full. */
	static final float ARM_HALF_WIDTH = 0.24F;
	static final float CENTRE_HALF_WIDTH = 0.23F;
	/** Side of the power bar at stage 0, in blocks. */
	static final float POWER_MIN_SIZE = 0.005F;
	/** Half-side added to the power bar per stage: the core's half-side over the stages. */
	static final float POWER_UNIT = (0.5F - POWER_MIN_SIZE) / 2.0F / PowerPipeRule.DISPLAY_STAGES;

	private PipeRenderGeometry() {
	}

	/** How many copies of an item in a pipe a stack of {@code count} items shows. */
	static int copies(int count) {
		if (count > 20) {
			return 4;
		}
		if (count > 5) {
			return 3;
		}
		return count > 1 ? 2 : 1;
	}

	/**
	 * The item as it is {@code partialTicks} after the last tick: moved on by its speed, never past
	 * the centre or the exit face, the same limits the client's tick keeps.
	 */
	static <T> TravelingItem<T> between(TravelingItem<T> item, float partialTicks) {
		if (item.entry() == null) {
			return item;
		}
		double limit = item.toCentre() ? TravelingItem.toCentre(item.entry()) : TravelingItem.pathLength(item.entry(), item.exit());
		double progress = Math.min(item.progress() + (double) partialTicks * item.speed(), limit);
		return new TravelingItem<>(item.stack(), item.entry(), item.exit(), Math.max(progress, item.progress()), item.speed());
	}

	/** The fill step of a liquid section holding {@code units}: 0 to {@link #LIQUID_STAGES} - 1. */
	static int liquidStage(int units) {
		int clamped = Math.min(Math.max(units, 0), FluidPipeRule.SECTION_UNITS);
		return (int) ((float) clamped / FluidPipeRule.SECTION_UNITS * (LIQUID_STAGES - 1));
	}

	/**
	 * The liquid's box in the arm of {@code face} at {@code stage}: a horizontal arm fills from the
	 * bottom up, a vertical one grows in width. The down arm sits at y 0 to 0.26, mirroring the up
	 * arm inside the block.
	 */
	static float[] liquidArm(MjSide face, int stage) {
		float ratio = (float) stage / LIQUID_STAGES;
		switch (face) {
			case UP, DOWN -> {
				float half = ARM_HALF_WIDTH * ratio;
				float y0 = face == MjSide.UP ? CORE_MAX : 0.0F;
				float y1 = face == MjSide.UP ? 1.0F : CORE_MIN;
				return new float[] {0.5F - half, y0, 0.5F - half, 0.5F + half, y1, 0.5F + half};
			}
			default -> {
				float top = CORE_MIN + (CORE_MAX - CORE_MIN) * ratio;
				boolean positive = face == MjSide.EAST || face == MjSide.SOUTH;
				float near = positive ? CORE_MAX : 0.0F;
				float far = positive ? 1.0F : CORE_MIN;
				if (face == MjSide.WEST || face == MjSide.EAST) {
					return new float[] {near, CORE_MIN, CORE_MIN, far, top, CORE_MAX};
				}
				return new float[] {CORE_MIN, CORE_MIN, near, CORE_MAX, top, far};
			}
		}
	}

	/** The centre's liquid box filling from the bottom up. */
	static float[] liquidCentreLevel(int stage) {
		float top = CORE_MIN + (CORE_MAX - CORE_MIN) * stage / LIQUID_STAGES;
		return new float[] {CORE_MIN, CORE_MIN, CORE_MIN, CORE_MAX, top, CORE_MAX};
	}

	/** The centre's liquid box growing in width, for liquid standing above it. */
	static float[] liquidCentreColumn(int stage) {
		float half = CENTRE_HALF_WIDTH * stage / LIQUID_STAGES;
		return new float[] {0.5F - half, CORE_MIN, 0.5F - half, 0.5F + half, CORE_MAX, 0.5F + half};
	}

	/** The power bar of {@code face} at display {@code stage}: from the face to the centre plus its half-side. */
	static float[] powerBar(MjSide face, int stage) {
		float half = POWER_MIN_SIZE / 2.0F + POWER_UNIT * stage;
		float[] min = {0.5F - half, 0.5F - half, 0.5F - half};
		float[] max = {0.5F + half, 0.5F + half, 0.5F + half};
		switch (face) {
			case WEST -> min[0] = 0.0F;
			case EAST -> max[0] = 1.0F;
			case DOWN -> min[1] = 0.0F;
			case UP -> max[1] = 1.0F;
			case NORTH -> min[2] = 0.0F;
			case SOUTH -> max[2] = 1.0F;
		}
		return new float[] {min[0], min[1], min[2], max[0], max[1], max[2]};
	}
}
