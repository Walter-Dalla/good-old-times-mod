package com.goodoldtimes.ic2.energy;

import java.util.function.IntUnaryOperator;

/**
 * The energy of a transformer and the rules around it, free of any game class. Unpowered it
 * steps down: takes high packets, sends up to four low ones a tick. Powered it steps up: takes
 * low packets, sends one high packet a tick.
 */
public final class TransformerBuffer {
	/** Packets of the low size sent per tick when stepping down. */
	private static final int LOW_PACKETS_PER_TICK = 4;

	private final TransformerTier tier;
	private final Runnable explode;
	private int energy;
	private boolean steppingUp;

	/**
	 * @param explode run when a packet above the current limit arrives; the world side removes
	 *                the block and makes the explosion
	 */
	public TransformerBuffer(TransformerTier tier, Runnable explode) {
		this.tier = tier;
		this.explode = explode;
	}

	public TransformerTier tier() {
		return tier;
	}

	public int energy() {
		return energy;
	}

	/** Clamped to 0 … buffer + high - 1, the most the transformer can ever hold. */
	public void setEnergy(int energy) {
		this.energy = Math.max(0, Math.min(energy, ceiling()));
	}

	/** True while powered by redstone. */
	public boolean steppingUp() {
		return steppingUp;
	}

	public void setSteppingUp(boolean steppingUp) {
		this.steppingUp = steppingUp;
	}

	/** The packet size sent in the current mode. */
	public int maxOutput() {
		return steppingUp ? tier.high() : tier.low();
	}

	/** Wants energy while below its buffer. */
	public boolean demands() {
		return energy < tier.buffer();
	}

	/**
	 * A packet from the network. Stepping up, anything above the low size blows the transformer
	 * up; stepping down, anything above the high size does, except on the HV tier, which takes
	 * any size.
	 *
	 * @return the part that did not fit; 0 when the packet was too big and the block exploded
	 */
	public int inject(int amount) {
		boolean tooBig = steppingUp
				? amount > tier.low()
				: amount > tier.high() && tier != TransformerTier.HV;
		if (tooBig) {
			explode.run();
			return 0;
		}
		int accepted = Math.min(amount, ceiling() - energy);
		energy += accepted;
		return amount - accepted;
	}

	/**
	 * One game tick of output.
	 *
	 * @param emit sends a packet into the network and returns the part nobody used
	 */
	public void tick(IntUnaryOperator emit) {
		if (steppingUp) {
			if (energy >= tier.high()) {
				energy -= tier.high() - emit.applyAsInt(tier.high());
			}
			return;
		}
		for (int i = 0; i < LOW_PACKETS_PER_TICK && energy >= tier.low(); i++) {
			energy -= tier.low() - emit.applyAsInt(tier.low());
		}
	}

	private int ceiling() {
		return tier.buffer() + tier.high() - 1;
	}
}
