package com.goodoldtimes.forestry.cultivation;

/**
 * The turning of a mill, with no game class. An armed mill raises its charge once per turn and fires
 * at the end of the turn that finds it at {@link #FULL_CHARGE}. The block entity calls
 * {@link #update} twice per game tick.
 */
public final class MillRule {
	/** The charge at which the end of a turn fires. */
	public static final int FULL_CHARGE = 7;

	/** Where in a turn the charge rises. */
	private static final double HALF_TURN = 0.5;

	/** What the rainmaker burns. */
	public enum RainCharge {
		IODINE(0.01F, 10000, false),
		DISSIPATION(0.02F, 0, true);

		private final float speed;
		private final int duration;
		private final boolean reverse;

		RainCharge(float speed, int duration, boolean reverse) {
			this.speed = speed;
			this.duration = duration;
			this.reverse = reverse;
		}

		/** The part of a turn one update makes. */
		public float speed() {
			return speed;
		}

		/** Ticks of rain; 0 for the one that stops it. */
		public int duration() {
			return duration;
		}

		/** Whether it stops the rain instead of starting it. */
		public boolean reverse() {
			return reverse;
		}
	}

	/** The turn as it is saved. */
	public record Saved(int charge, float progress, int stage, float speed) {
	}

	private int charge;
	/** The part of the turn made, from 0 to 1. */
	private float progress;
	/** 0 at rest, 1 in the first half of a turn, 2 in the second. */
	private int stage;
	private float speed;

	/** Starts the mill, at the first charge. */
	public void arm(float speed) {
		this.charge = 1;
		this.speed = speed;
	}

	/**
	 * One update; at charge 0 only a turn already under way goes on, to its end.
	 *
	 * @return whether the mill fires now; its charge is then 0 again
	 */
	public boolean update() {
		boolean armed = charge > 0;
		if (armed || stage > 0) {
			progress += speed;
		}
		if (armed && stage <= 0) {
			stage = 1;
		}
		if (progress > HALF_TURN && stage == 1) {
			stage = 2;
			if (armed && charge < FULL_CHARGE) {
				charge++;
			}
		}
		if (progress <= 1) {
			return false;
		}
		progress = 0;
		stage = 0;
		if (charge < FULL_CHARGE) {
			return false;
		}
		charge = 0;
		return true;
	}

	/** 0 at rest; from 1 to {@link #FULL_CHARGE} once armed. */
	public int charge() {
		return charge;
	}

	public float progress() {
		return progress;
	}

	public int stage() {
		return stage;
	}

	/** The part of a turn one update makes. */
	public float speed() {
		return speed;
	}

	public Saved save() {
		return new Saved(charge, progress, stage, speed);
	}

	/** For loading, and for the client: the values, as they are. */
	public void load(Saved saved) {
		charge = saved.charge();
		progress = saved.progress();
		stage = saved.stage();
		speed = saved.speed();
	}
}
