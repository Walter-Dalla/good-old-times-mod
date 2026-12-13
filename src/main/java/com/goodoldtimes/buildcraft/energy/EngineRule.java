package com.goodoldtimes.buildcraft.energy;

import java.util.function.IntConsumer;

/**
 * The rule every engine shares, free of any game class: energy, the piston stroke that delivers
 * to the receiver in front, and the engine's own MJ store. Each kind gives its numbers and its
 * update and burn steps.
 */
public abstract class EngineRule {
	/** Stroke part: no stroke running. */
	public static final int IDLE = 0;
	/** Stroke part: going out; delivers when the progress passes the middle. */
	public static final int GOING = 1;
	/** Stroke part: coming back. */
	public static final int RETURNING = 2;

	private final IntConsumer explode;
	private final MjBuffer buffer;
	protected int energy;
	private float progress;
	private int part = IDLE;
	private MjSide facing = MjSide.UP;
	private boolean powered;

	/**
	 * @param explode blows the engine up, given the kind's explosion range; the engine goes on
	 *                with its rule after the call (the caller removes the block)
	 */
	protected EngineRule(IntConsumer explode) {
		this.explode = explode;
		// An engine never asks a power pipe for energy.
		this.buffer = new MjBuffer(1, maxReceived(), 1, maxEnergy()).withRequest(0);
	}

	/** The most energy the engine holds. Returns a constant: read in the constructor. */
	public abstract int maxEnergy();

	/** The most energy one stroke delivers. */
	public abstract int maxExtracted();

	/** The most the engine's store takes in per tick. Returns a constant: read in the constructor. */
	public abstract int maxReceived();

	public abstract int explosionRange();

	/** Progress added per tick in a stroke, at {@code stage}. */
	protected abstract float pistonSpeed(EnergyStage stage);

	/** Whether the engine looks lit. */
	public abstract boolean burning();

	/** Whether a new stroke may start. */
	public boolean active() {
		return true;
	}

	/** The kind's burn step, last in the tick. */
	protected abstract void burn(boolean powered);

	/** The kind's update step, after the store: by default, unpowered and above 1 loses 1. */
	protected void update(boolean powered, long worldTime) {
		if (!powered && energy > 1) {
			energy--;
		}
	}

	/**
	 * One server tick: the store passes what it received to the engine, the kind updates, the
	 * stroke moves (or starts), the kind burns.
	 *
	 * @param front the receiver in front of the engine, or null
	 * @return whether a stroke started this tick (the client needs a sync)
	 */
	public final boolean tick(boolean powered, long worldTime, MjReceiver front) {
		this.powered = powered;
		buffer.tick(worldTime, () -> addEnergy((int) (buffer.use(1, maxReceived(), true) * 0.95F)));
		update(powered, worldTime);
		boolean started = false;
		if (part != IDLE) {
			progress += pistonSpeed();
			if (progress > 0.5 && part == GOING) {
				part = RETURNING;
				if (front != null) {
					int amount = extract(front.minReceived(), front.maxReceived(), true);
					if (amount > 0) {
						front.receive(amount, facing.opposite());
					}
				}
			} else if (progress >= 1.0F) {
				progress = 0;
				part = IDLE;
			}
		} else if (powered && active() && front != null
				&& extract(front.minReceived(), front.maxReceived(), false) > 0) {
			part = GOING;
			started = true;
		}
		burn(powered);
		return started;
	}

	/** Adds energy; explodes when the stage became {@link EnergyStage#EXPLOSION}, then caps. */
	public void addEnergy(int addition) {
		energy += addition;
		if (stage() == EnergyStage.EXPLOSION) {
			explode.accept(explosionRange());
		}
		if (energy > maxEnergy()) {
			energy = maxEnergy();
		}
	}

	/**
	 * Takes energy to deliver: 0 below {@code min}, else the smallest of {@code max}, the kind's
	 * limit and the energy held.
	 *
	 * @param doExtract false only asks: the energy does not change
	 */
	public int extract(int min, int max, boolean doExtract) {
		if (energy < min) {
			return 0;
		}
		int actualMax = Math.min(max, maxExtracted());
		int extracted;
		if (energy >= actualMax) {
			extracted = actualMax;
			if (doExtract) {
				energy -= actualMax;
			}
		} else {
			extracted = energy;
			if (doExtract) {
				energy = 0;
			}
		}
		return extracted;
	}

	/** From the energy against the maximum, in percent: 25, 50, 75, 100, upper bounds included. */
	public EnergyStage stage() {
		double percent = (double) energy / maxEnergy() * 100.0;
		if (percent <= 25.0) {
			return EnergyStage.BLUE;
		} else if (percent <= 50.0) {
			return EnergyStage.GREEN;
		} else if (percent <= 75.0) {
			return EnergyStage.YELLOW;
		} else if (percent <= 100.0) {
			return EnergyStage.RED;
		}
		return EnergyStage.EXPLOSION;
	}

	/** The piston speed at the current stage (what the client animates with). */
	public float pistonSpeed() {
		return pistonSpeed(stage());
	}

	/** The engine's own MJ store: what the lookup exposes to whoever feeds the engine. */
	public MjBuffer buffer() {
		return buffer;
	}

	/** The power seen at the last tick. */
	protected boolean powered() {
		return powered;
	}

	public int energy() {
		return energy;
	}

	/** For loading: the saved value, as is. */
	public void setEnergy(int energy) {
		this.energy = energy;
	}

	public float progress() {
		return progress;
	}

	public void setProgress(float progress) {
		this.progress = progress;
	}

	/** {@link #IDLE}, {@link #GOING} or {@link #RETURNING}. */
	public int strokePart() {
		return part;
	}

	public void setStrokePart(int part) {
		this.part = part;
	}

	/** The face the engine points to, where the receiver sits. */
	public MjSide facing() {
		return facing;
	}

	public void setFacing(MjSide facing) {
		this.facing = facing;
	}
}
