package com.goodoldtimes.forestry.energy;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.energy.MjSide;

/**
 * The rule every Forestry engine shares, free of any game class: energy, heat (which sets the
 * stage and the piston speed), the piston stroke that delivers MJ to the receiver in front, and
 * the engine's own MJ store. Each kind gives its numbers and its update, heat and burn steps. The
 * engine never explodes.
 */
public abstract class ForestryEngineRule {
	/** Stroke part: no stroke running. */
	public static final int IDLE = 0;
	/** Stroke part: going out; delivers when the progress passes the middle. */
	public static final int GOING = 1;
	/** Stroke part: coming back. */
	public static final int RETURNING = 2;

	/** The most the engine's own store passes to the engine per tick, for every kind. */
	public static final int MAX_RECEIVED = 200;
	/** Share of what the store passes that becomes energy (the rest is lost). */
	public static final float RECEIVE_FACTOR = 0.95F;

	// An engine never asks a power pipe for energy.
	private final MjBuffer buffer = new MjBuffer(10, MAX_RECEIVED, 10, 100000).withRequest(0);
	protected int energy;
	protected int heat;
	private float progress;
	private int part = IDLE;
	private MjSide facing = MjSide.WEST;

	/** The most energy the engine holds. */
	public abstract int maxEnergy();

	/** The most energy one stroke delivers. */
	public abstract int maxExtracted();

	/** The heat the stage is measured against. */
	public abstract int maxHeat();

	/** Whether the engine burns (looks lit). */
	public abstract boolean burning();

	/** The kind's update step, right after the store. */
	protected abstract void update(boolean powered);

	/** The kind's heat loss, after the stroke. */
	protected abstract void dissipateHeat(boolean powered);

	/** The kind's heat gain, after the loss. */
	protected abstract void generateHeat(boolean powered);

	/** The kind's burn step, last in the tick. */
	protected abstract void burn(boolean powered);

	/**
	 * One server tick: the store passes what it received to the engine, the kind updates, the
	 * stroke moves (or starts), the kind loses heat, gains heat and burns.
	 *
	 * @param powered whether the block has a redstone signal
	 * @param front   the receiver in front of the engine, or null
	 * @return whether a stroke started this tick (the client needs a sync)
	 */
	public final boolean tick(boolean powered, long worldTime, MjReceiver front) {
		buffer.tick(worldTime, () -> addEnergy((int) (buffer.use(1, MAX_RECEIVED, true) * RECEIVE_FACTOR)));
		update(powered);
		float speed = pistonSpeed();
		boolean started = false;
		if (part != IDLE) {
			progress += speed;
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
		} else if (powered && front != null && extract(front.minReceived(), front.maxReceived(), false) > 0) {
			part = GOING;
			started = true;
		}
		dissipateHeat(powered);
		generateHeat(powered);
		burn(powered);
		return started;
	}

	/** Adds energy, capped at the kind's maximum. */
	public void addEnergy(int addition) {
		energy += addition;
		if (energy > maxEnergy()) {
			energy = maxEnergy();
		}
	}

	/** Adds heat, capped at the kind's maximum heat. */
	protected void addHeat(int addition) {
		heat += addition;
		if (heat > maxHeat()) {
			heat = maxHeat();
		}
	}

	/**
	 * Takes energy to deliver: 0 below {@code min}, else the smallest of {@code max}, the kind's
	 * limit per stroke and the energy held.
	 *
	 * @param doExtract false only asks: the energy does not change
	 */
	public int extract(int min, int max, boolean doExtract) {
		if (energy < min) {
			return 0;
		}
		int ceiling = Math.min(max, maxExtracted());
		int extracted;
		if (energy >= ceiling) {
			extracted = ceiling;
			if (doExtract) {
				energy -= ceiling;
			}
		} else {
			extracted = energy;
			if (doExtract) {
				energy = 0;
			}
		}
		return extracted;
	}

	/** From the heat against the maximum heat. */
	public HeatStage stage() {
		return HeatStage.of(heat, maxHeat());
	}

	/** The piston speed at the current stage (what the client animates with). */
	public float pistonSpeed() {
		return stage().pistonSpeed();
	}

	/** The engine's own MJ store: what the lookup exposes to whoever feeds the engine. */
	public MjBuffer buffer() {
		return buffer;
	}

	public int energy() {
		return energy;
	}

	/** For loading: the saved value, as is. */
	public void setEnergy(int energy) {
		this.energy = energy;
	}

	public int heat() {
		return heat;
	}

	/** For loading: the saved value, as is. */
	public void setHeat(int heat) {
		this.heat = heat;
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

	/** The face the engine points to, where the receiver sits; a new engine points west. */
	public MjSide facing() {
		return facing;
	}

	public void setFacing(MjSide facing) {
		this.facing = facing;
	}
}
