package com.goodoldtimes.ic2.generator;

import java.util.function.IntUnaryOperator;

/**
 * The energy of a generator and the tick every generator shares, free of any game class. Each
 * generator supplies its fuel side as a {@link Fuel}; this class turns fuel into stored EU and
 * stored EU into packets.
 */
public final class GeneratorBuffer {
	/** The fuel side of one generator. */
	public interface Fuel {
		/** Fuel units left: one unit is burnt per producing tick. */
		int fuel();

		/** EU added per producing tick, and the largest packet sent. */
		int packet();

		/** Asked after the converting decision; by default when the fuel is out and a packet fits. */
		default boolean needsFuel(int stored, int packet, int capacity) {
			return fuel() <= 0 && stored + packet <= capacity;
		}

		/**
		 * Tries to gain fuel (from the slot, the sun, the water, the wind).
		 *
		 * @return whether the inventory changed
		 */
		boolean gain();

		/** Decided at the start of the tick; by default when fuel is left and a packet fits. */
		default boolean converting(int stored, int packet, int capacity) {
			return fuel() > 0 && stored + packet <= capacity;
		}

		/** One unit of fuel burnt. */
		void burn();
	}

	private final int capacity;
	private int stored;
	private int packet;

	/** An empty buffer of {@code capacity} EU; {@link #maxOutput()} is 0 until the first tick. */
	public GeneratorBuffer(int capacity) {
		this.capacity = capacity;
	}

	/** An empty buffer of the kind's size, whose {@link #maxOutput()} starts at the kind's packet. */
	public GeneratorBuffer(GeneratorKind kind) {
		this(kind.buffer());
		this.packet = kind.packet();
	}

	public int capacity() {
		return capacity;
	}

	public int stored() {
		return stored;
	}

	/** Clamped to 0 … capacity. */
	public void setStored(int stored) {
		this.stored = Math.max(0, Math.min(stored, capacity));
	}

	/** The packet of the last tick: what {@code EuSource.maxOutput} answers. */
	public int maxOutput() {
		return packet;
	}

	/**
	 * One game tick. The converting decision is taken from the state at the start of the tick,
	 * before any fuel is gained, so fuel gained in a tick burns from the next tick on.
	 *
	 * @param charge given the stored EU, charges the item in the charge slot and returns the EU
	 *               used (0 with no electric item)
	 * @param emit   sends a packet into the network and returns the part nobody used
	 * @return whether this tick produced (converted fuel into EU)
	 */
	public boolean tick(Fuel fuel, IntUnaryOperator charge, IntUnaryOperator emit) {
		boolean converting = fuel.converting(stored, fuel.packet(), capacity);
		if (fuel.needsFuel(stored, fuel.packet(), capacity)) {
			fuel.gain();
		}
		packet = fuel.packet();
		if (converting) {
			stored += packet;
			fuel.burn();
		}
		if (stored > 0) {
			stored -= charge.applyAsInt(stored);
			int output = Math.min(packet, stored);
			if (output > 0) {
				stored += emit.applyAsInt(output) - output;
			}
		}
		if (stored > capacity) {
			stored = capacity;
		}
		return converting;
	}
}
