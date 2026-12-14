package com.goodoldtimes.buildcraft.gate;

import java.util.List;

/**
 * The wire signals of one pipe: a strength from 0 to 255 per colour. A pipe whose gate broadcasts
 * on a colour holds the full strength; every hop along a wire of that colour loses one. When the
 * broadcast stops, each pipe that finds no stronger neighbour drops to 0 and asks its neighbours
 * to look again on their next tick, so the line empties one pipe per tick.
 */
public final class WireSignal {
	/** Strength of a broadcasting pipe. */
	public static final int FULL = 255;

	/** The pipe around the signal: its wires and its neighbouring pipes, as the world sees them. */
	public interface Host {
		/** Whether this pipe carries the wire of {@code color}. */
		boolean wired(WireColor color);

		/** Neighbouring pipes that carry the wire of {@code color} and whose wire joins this one. */
		List<WireSignal> wiredNeighbours(WireColor color);

		/** Every neighbouring pipe, wired or not: they look again after this one drops a signal. */
		List<WireSignal> neighbours();

		/** A colour went from 0 to a strength or back to 0 (redraw, neighbour update). */
		default void signalChanged(WireColor color) {
		}
	}

	private final Host host;
	private final int[] strength = new int[WireColor.values().length];
	private final boolean[] broadcast = new boolean[WireColor.values().length];
	private boolean scheduled;

	public WireSignal(Host host) {
		this.host = host;
	}

	/** Current strength on {@code color}, 0 when the wire is dead. */
	public int strength(WireColor color) {
		return strength[color.ordinal()];
	}

	/** Whether the wire of {@code color} carries a signal (the signal triggers read this). */
	public boolean active(WireColor color) {
		return strength(color) > 0;
	}

	/** Whether this pipe's gate drives {@code color}. */
	public boolean broadcasting(WireColor color) {
		return broadcast[color.ordinal()];
	}

	/**
	 * Sets whether this pipe's gate drives {@code color}; returns whether that changed. The caller
	 * runs {@link #update()} once after setting every colour, as the gate does when an output moves.
	 */
	public boolean setBroadcast(WireColor color, boolean on) {
		boolean changed = broadcast[color.ordinal()] != on;
		broadcast[color.ordinal()] = on;
		return changed;
	}

	/** Whether a neighbour or this pipe asked for a new look on the next tick. */
	public boolean scheduled() {
		return scheduled;
	}

	/** Runs the update asked for by a neighbour, if any; called every tick. */
	public void tick() {
		if (scheduled) {
			update();
			scheduled = false;
		}
	}

	/** Recomputes every colour: on load, when a neighbour changes, when a broadcast changes. */
	public void update() {
		for (WireColor color : WireColor.values()) {
			update(color);
		}
	}

	private void update(WireColor color) {
		if (!host.wired(color)) {
			return;
		}
		if (broadcast[color.ordinal()]) {
			receive(FULL, color);
		} else {
			readNeighbours(color);
		}
		int own = strength[color.ordinal()];
		if (own > 1) {
			for (WireSignal neighbour : host.wiredNeighbours(color)) {
				neighbour.receive(own - 1, color);
			}
		}
	}

	private void readNeighbours(WireColor color) {
		boolean stronger = false;
		for (WireSignal neighbour : host.wiredNeighbours(color)) {
			stronger |= receive(neighbour.strength[color.ordinal()] - 1, color);
		}
		if (!stronger && strength[color.ordinal()] != 0) {
			strength[color.ordinal()] = 0;
			host.signalChanged(color);
			for (WireSignal neighbour : host.neighbours()) {
				neighbour.scheduled = true;
			}
		}
	}

	/** Takes {@code signal} when it is not 0 and not below the current strength; returns whether it did. */
	boolean receive(int signal, WireColor color) {
		int old = strength[color.ordinal()];
		if (signal == 0 || signal < old) {
			return false;
		}
		strength[color.ordinal()] = signal;
		scheduled = true;
		if (old == 0) {
			host.signalChanged(color);
		}
		return true;
	}
}
