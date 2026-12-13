package com.goodoldtimes.ic2.machine;

/**
 * The mass fabricator: turns 1 000 000 EU into one UU-matter; scrap amplifies the packets it
 * receives. A redstone signal stops it.
 */
public final class MassFabricatorRule {
	/** The most it holds. */
	public static final int CEILING = 1_100_000;
	public static final int MAX_INPUT = 512;
	/** EU of one UU-matter. */
	public static final int UU_MATTER_ENERGY = 1_000_000;
	/** Amplifier given by one scrap. */
	public static final int SCRAP_AMPLIFIER = 5000;
	/** A scrap is taken while the amplifier is below this. */
	public static final int AMPLIFIER_REFILL_BELOW = 1000;
	/** Extra EU per amplified EU of a packet. */
	public static final int AMPLIFIER_BONUS = 5;
	/** Power of the explosion when a packet above the max input arrives. */
	public static final float EXPLOSION_POWER = 15.0F;
	/** Chance that a block that explosion destroys drops its items. */
	public static final float EXPLOSION_DROP_RATE = 0.01F;

	/** Look and sound of the block. */
	public enum State {
		IDLE,
		RUNNING,
		RUNNING_WITH_SCRAP
	}

	/** The fabricator's two slots. */
	public interface Slots {
		/** Takes one scrap from the scrap slot; false when there is none. */
		boolean takeScrap();

		/** Puts one UU-matter in the output; false when there is no room. */
		boolean makeMatter();
	}

	private final Runnable explode;
	private int energy;
	private int amplifier;

	/**
	 * @param explode run when a packet above 512 arrives; the world side removes the block and makes
	 *                an explosion of {@link #EXPLOSION_POWER}
	 */
	public MassFabricatorRule(Runnable explode) {
		this.explode = explode;
	}

	public int energy() {
		return energy;
	}

	public void setEnergy(int energy) {
		this.energy = Math.clamp(energy, 0, CEILING);
	}

	/** Amplifier left from the scrap. */
	public int amplifier() {
		return amplifier;
	}

	public void setAmplifier(int amplifier) {
		this.amplifier = Math.max(0, amplifier);
	}

	/** Wants energy while not redstone-powered and below the ceiling. */
	public boolean demands(boolean redstonePowered) {
		return !redstonePowered && energy < CEILING;
	}

	/**
	 * A packet from the network: amplified by up to its own size from the amplifier.
	 *
	 * @return the part that did not fit; 0 when the packet was too big and the block exploded
	 */
	public int inject(int amount) {
		if (amount > MAX_INPUT) {
			explode.run();
			return 0;
		}
		int bonus = Math.min(amount, amplifier);
		amplifier -= bonus;
		long total = (long) energy + amount + (long) AMPLIFIER_BONUS * bonus;
		energy = (int) Math.min(total, CEILING);
		return (int) Math.max(0, total - CEILING);
	}

	/**
	 * One game tick.
	 *
	 * @param redstonePowered whether the block receives a redstone signal
	 * @return the look of the block after this tick
	 */
	public State tick(boolean redstonePowered, Slots slots) {
		if (redstonePowered || energy <= 0) {
			return State.IDLE;
		}
		State state = amplifier > 0 ? State.RUNNING_WITH_SCRAP : State.RUNNING;
		if (amplifier < AMPLIFIER_REFILL_BELOW && slots.takeScrap()) {
			amplifier += SCRAP_AMPLIFIER;
		}
		if (energy >= UU_MATTER_ENERGY && slots.makeMatter()) {
			energy -= UU_MATTER_ENERGY;
		}
		return state;
	}
}
