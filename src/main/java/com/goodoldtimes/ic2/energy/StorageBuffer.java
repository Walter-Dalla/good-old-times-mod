package com.goodoldtimes.ic2.energy;

import java.util.function.IntUnaryOperator;

/**
 * The energy of a storage block (BatBox, MFE, MFSU) and the rules around it, free of any game
 * class. A packet above the tier's output blows the block up; a full block still takes packets
 * until it holds capacity + output - 1.
 */
public final class StorageBuffer {
	private final StorageTier tier;
	private final Runnable explode;
	private int energy;
	private RedstoneMode mode = RedstoneMode.NOTHING;

	/**
	 * @param explode run when a packet above the tier's output arrives; the world side removes
	 *                the block and makes the explosion
	 */
	public StorageBuffer(StorageTier tier, Runnable explode) {
		this.tier = tier;
		this.explode = explode;
	}

	public StorageTier tier() {
		return tier;
	}

	public int energy() {
		return energy;
	}

	/** Clamped to 0 … capacity + output - 1, the most the block can ever hold. */
	public void setEnergy(int energy) {
		this.energy = Math.max(0, Math.min(energy, ceiling()));
	}

	public RedstoneMode mode() {
		return mode;
	}

	public void setMode(RedstoneMode mode) {
		this.mode = mode;
	}

	/** Wants energy while below capacity. */
	public boolean demands() {
		return energy < tier.capacity();
	}

	/** Reached the capacity. */
	public boolean full() {
		return energy >= tier.capacity();
	}

	/**
	 * A packet from the network.
	 *
	 * @return the part that did not fit; 0 when the packet was too big and the block exploded
	 */
	public int inject(int amount) {
		if (amount > tier.output()) {
			explode.run();
			return 0;
		}
		int accepted = Math.min(amount, ceiling() - energy);
		energy += accepted;
		return amount - accepted;
	}

	/**
	 * Energy from the lower slot (a redstone dust gives 500), taken only whole.
	 *
	 * @return whether {@code eu} was added
	 */
	public boolean feed(int eu) {
		if (!demands() || eu > tier.capacity() - energy) {
			return false;
		}
		energy += eu;
		return true;
	}

	/**
	 * One game tick: when at least one packet is stored and the redstone mode does not hold the
	 * output, sends one packet of the tier's output.
	 *
	 * @param stronglyPowered whether the block receives strong redstone power
	 * @param emit            sends a packet into the network and returns the part nobody used
	 */
	public void tick(boolean stronglyPowered, IntUnaryOperator emit) {
		if (energy < tier.output()) {
			return;
		}
		if (mode == RedstoneMode.HOLD_WHEN_POWERED && stronglyPowered) {
			return;
		}
		if (mode == RedstoneMode.HOLD_WHEN_POWERED_UNLESS_FULL && stronglyPowered && !full()) {
			return;
		}
		int unused = emit.applyAsInt(tier.output());
		energy -= tier.output() - unused;
	}

	/** Whether the block gives a redstone signal, by its mode and energy. */
	public boolean emitsRedstone() {
		return switch (mode) {
			case SIGNAL_WHEN_FULL -> full();
			case SIGNAL_WHEN_PARTLY_FILLED -> energy > tier.output() && energy < tier.capacity();
			case SIGNAL_WHEN_EMPTY -> energy < tier.output();
			default -> false;
		};
	}

	private int ceiling() {
		return tier.capacity() + tier.output() - 1;
	}
}
