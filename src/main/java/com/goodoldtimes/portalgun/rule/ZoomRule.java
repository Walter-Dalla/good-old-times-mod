package com.goodoldtimes.portalgun.rule;

/**
 * The gun's zoom, with no game class: a magnification from {@link #MIN} to {@link #MAX} that moves
 * {@link #STEP} per tick toward the side the toggle picked, and its value between two ticks. The
 * spec is the section "Zoom" of {@code docs/modpack/portal-gun.md}.
 *
 * <p>One state per client. {@link #value(float)} is read every frame and, as in the original, it
 * also writes the state: the stored magnification is left at the frame's value, and the way out
 * ends there.
 */
public final class ZoomRule {
	/** Magnification with no zoom. */
	public static final double MIN = 1.0;
	/** Magnification of a full zoom. */
	public static final double MAX = 5.0;
	/** Change of the magnification per tick. */
	public static final double STEP = 0.4;
	/** Ticks the clock runs after a toggle or a forced way out. */
	public static final int CLOCK = 11;
	/** Below this, a frame on the way out snaps to {@link #MIN}. */
	public static final double OUT_SNAP = 1.4;

	private double value = MIN;
	private boolean zoom;
	private boolean unzoom;
	private int clock;

	/** The zoom key: turns the zoom on or off and starts the clock. */
	public void toggle() {
		zoom = !zoom;
		clock = CLOCK;
	}

	/**
	 * A tick in which the selected item is no gun: a zoom that was on starts its way out (when the
	 * item held before was a gun), the zoom goes off, and the way-out flag ends once the clock has
	 * run out.
	 *
	 * @param hadGun whether the item held before was a gun
	 */
	public void leftHand(boolean hadGun) {
		if (hadGun && !unzoom && zoom) {
			unzoom = true;
			clock = CLOCK;
		}
		if (clock == 0) {
			unzoom = false;
		}
		zoom = false;
	}

	/**
	 * The view jumps to the magnification {@code from}, which may be above {@link #MAX}, and its way out
	 * starts. A zoom that is on stays on: below {@link #MAX} it pulls the view back there.
	 *
	 * @param ticks what the clock is set to
	 */
	public void forceOut(double from, int ticks) {
		value = from;
		unzoom = true;
		clock = ticks;
	}

	/** One game tick: the magnification moves one step and the clock counts down. */
	public void tick() {
		if (zoom && value < MAX) {
			value = Math.min(MAX, value + STEP);
		} else if (!zoom && value > MIN || unzoom && value > MIN) {
			value = Math.max(MIN, value - STEP);
		}
		if (clock > 0) {
			clock--;
		}
	}

	/**
	 * The magnification of a frame. While the clock runs or the zoom is on, the stored value is put
	 * back on its last whole step and moved by {@link #STEP} times the partial tick toward its side;
	 * on the way out, a value under {@link #OUT_SNAP} becomes {@link #MIN} and the way out ends.
	 *
	 * @param partialTick the frame's part of the current tick, 0 to 1
	 */
	public double value(float partialTick) {
		if (clock > 0 || zoom) {
			if (zoom && value < MAX) {
				value -= offStep();
				value += STEP * partialTick;
				if (value > MAX) {
					value = MAX;
				}
			} else if (!zoom && value > MIN || unzoom && value > MIN) {
				value += STEP - offStep();
				value -= STEP * partialTick;
				if (value < OUT_SNAP) {
					value = MIN;
					unzoom = false;
				}
			}
		}
		return value;
	}

	/** How far the stored value is above its last whole step, in [0, {@link #STEP}]: 0 only at {@link #MIN}. */
	private double offStep() {
		double off = value - MIN;
		while (off > STEP) {
			off -= STEP;
		}
		return off;
	}

	/** A new world: the zoom is off and the magnification back at {@link #MIN}. */
	public void reset() {
		zoom = false;
		unzoom = false;
		value = MIN;
	}

	/** Whether the zoom is on. */
	public boolean zooming() {
		return zoom;
	}

	/** Whether a forced way out is running. */
	public boolean unzooming() {
		return unzoom;
	}

	/** Ticks left on the clock. */
	public int clock() {
		return clock;
	}

	/** The stored magnification, as the last tick or frame left it. */
	public double stored() {
		return value;
	}

	/**
	 * The field of view that shows the world {@code zoom} times larger: the original scaled the
	 * projection by the magnification, which is the same as narrowing the view to
	 * {@code 2 atan(tan(degrees / 2) / zoom)}.
	 */
	public static float fov(float degrees, double zoom) {
		return (float) Math.toDegrees(2.0 * Math.atan(Math.tan(Math.toRadians(degrees) / 2.0) / zoom));
	}
}
