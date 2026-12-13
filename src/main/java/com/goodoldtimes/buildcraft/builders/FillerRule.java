package com.goodoldtimes.buildcraft.builders;

import com.goodoldtimes.buildcraft.builders.FillerPattern.Bounds;
import com.goodoldtimes.buildcraft.energy.MjBuffer;

/**
 * The work of the BuildCraft 3.1.5 filler, free of any game class: when it is done, which pattern
 * runs, what a working call costs and which material slot feeds it, and the mode a gate sets.
 */
public final class FillerRule {
	/** The values of the filler's MJ store. */
	public static final int MIN_RECEIVED = 25;
	public static final int MAX_RECEIVED = 100;
	public static final int ACTIVATION = 25;
	public static final int CAPACITY = 100;
	/** MJ lost at each loss mark, and the world ticks between two marks. */
	public static final int LOSS = 25;
	public static final int LOSS_PERIOD = 40;
	/**
	 * Ticks between two works started by the store itself, once it holds {@link #ACTIVATION}
	 * (the first value the original configured its store with; not a store value).
	 */
	public static final int LATENCY = 10;
	/** MJ one working call costs, taken whole or not at all. */
	public static final int WORK_COST = 25;
	/** Slots 0 to 8 are the pattern grid; the material slots are 9 to 35. */
	public static final int FIRST_MATERIAL_SLOT = 9;
	public static final int SLOTS = 36;

	/** The mode a gate action sets; the order is the one the original saved. */
	public enum Mode {
		UNKNOWN, ON, OFF, LOOP
	}

	/** The MJ store as the rule uses it. */
	public interface Store {
		float stored();

		/** Takes energy: nothing below {@code min}, everything when the store holds at most {@code max}, else {@code max}. */
		float use(float min, float max);
	}

	/** What the rule needs of the filler's slots. */
	public interface Materials {
		/** Whether {@code slot} holds at least one item. */
		boolean hasItems(int slot);

		/** The material slot the next place takes from; -1 when there is none. */
		void hold(int slot);
	}

	private boolean done = true;
	private boolean forceDone;
	private Mode mode = Mode.UNKNOWN;
	private FillerPattern pattern;

	/** A store with the filler's values, losing {@link #LOSS} MJ every {@link #LOSS_PERIOD} ticks. */
	public static MjBuffer newBuffer() {
		return new MjBuffer(MIN_RECEIVED, MAX_RECEIVED, ACTIVATION, CAPACITY, LOSS, LOSS_PERIOD);
	}

	/** The rule's view of an {@link MjBuffer}. */
	public static Store store(MjBuffer buffer) {
		return new Store() {
			@Override
			public float stored() {
				return buffer.stored();
			}

			@Override
			public float use(float min, float max) {
				return buffer.use(min, max, true);
			}
		};
	}

	/**
	 * Takes the pattern the grid now selects (none: {@code null}). Nothing changes when it is the
	 * same. A new pattern starts work, unless the filler was loaded done; losing the pattern, or
	 * that first recompute after a load, leaves it done except in {@link Mode#LOOP}.
	 */
	public void recompute(FillerPattern selected) {
		if (selected == pattern) {
			return;
		}
		pattern = selected;
		if (pattern != null && !forceDone) {
			done = false;
		} else {
			done = mode != Mode.LOOP;
			forceDone = false;
		}
	}

	/**
	 * The part of a game tick the filler runs itself, after its store's own update: a done filler
	 * stops here unless in {@link Mode#LOOP}, where it starts over; then, with more than
	 * {@link #WORK_COST} MJ stored, it works.
	 */
	public void tick(Store store, Bounds box, FillerCells cells, Materials materials) {
		if (done) {
			if (mode != Mode.LOOP) {
				return;
			}
			done = false;
		}
		if (store.stored() > WORK_COST) {
			work(store, box, cells, materials);
		}
	}

	/**
	 * Working calls, repeated while more than {@link #WORK_COST} MJ stays stored. Nothing in
	 * {@link Mode#OFF}. Each call takes {@link #WORK_COST} MJ or nothing (and then stops); with a box
	 * and a pattern and not done, it holds the first material slot with items and runs one step of
	 * the pattern. The MJ is taken even when there is nothing to do.
	 *
	 * @param box the area; {@code null} while the filler has none
	 */
	public void work(Store store, Bounds box, FillerCells cells, Materials materials) {
		do {
			if (mode == Mode.OFF || store.use(WORK_COST, WORK_COST) < WORK_COST) {
				return;
			}
			if (box != null && pattern != null && !done) {
				int slot = materialSlot(materials);
				materials.hold(slot);
				done = pattern.iterate(cells, box, slot >= 0);
			}
		} while (store.stored() > WORK_COST);
	}

	/** The first material slot holding items, or -1. */
	static int materialSlot(Materials materials) {
		for (int slot = FIRST_MATERIAL_SLOT; slot < SLOTS; slot++) {
			if (materials.hasItems(slot)) {
				return slot;
			}
		}
		return -1;
	}

	/** Working and not switched off by a gate. */
	public boolean isActive() {
		return !done && mode != Mode.OFF;
	}

	/** The MJ the filler asks of power pipes: its maximum while active, else none. */
	public int powerRequest() {
		return isActive() ? MAX_RECEIVED : 0;
	}

	/** A gate action reached the filler. */
	public void setMode(Mode mode) {
		this.mode = mode;
	}

	public Mode mode() {
		return mode;
	}

	/** Saved. */
	public boolean done() {
		return done;
	}

	public FillerPattern pattern() {
		return pattern;
	}

	/** The pattern number to synchronise: 0 for none. */
	public int patternId() {
		return pattern == null ? 0 : pattern.id();
	}

	/**
	 * Restores what was saved. A filler saved done stays done through the first
	 * {@link #recompute} after the load, which only finds its pattern again.
	 */
	public void load(boolean done, Mode mode) {
		this.done = done;
		this.mode = mode;
		this.forceDone = done;
	}
}
