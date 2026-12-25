package com.goodoldtimes.ee2.machine;

/**
 * The energy condenser: turns energy, and one item of its content per tick, into copies of the target. Pure rule over
 * the caller's stacks; spec: docs/modpack/equivalent-exchange-2-maquinas.md, section "Condensador".
 */
public final class CondenserRule<S> {
	public static final int SLOTS = 92;
	public static final int TARGET = 0;
	/** The slots the condenser makes, eats, gives out and takes in: this one and all after it. */
	public static final int FIRST = 1;
	/** Energy it holds at most, in units of 1/80 EMC. */
	public static final int CAPACITY = 800_000_000;
	/** Units of energy in one EMC. */
	public static final int SCALE = 80;

	/** What the condenser asks of the block entity. */
	public interface Condenser<S> extends MachineSlots<S> {
		/** EMC of one item of the stack, less for a worn one; 0 = none. */
		int value(S stack);

		/** Whether the item has lost any durability. */
		boolean isWorn(S stack);

		boolean isKleinStar(S stack);

		/** What the target makes: one item of it, with the item's default components, and a new stack at every call. */
		S product(S target);

		/** Whether the stack is the item of the target with the same wear; a name or anything else on it does not count. */
		boolean isTarget(S stack, S target);
	}

	private final Condenser<S> condenser;
	private int energy;

	public CondenserRule(Condenser<S> condenser) {
		this.condenser = condenser;
	}

	/** Puts back what was saved. */
	public void load(int energy) {
		this.energy = energy;
	}

	/** Units of energy stored. */
	public int energy() {
		return energy;
	}

	/** The whole EMC stored, as the screen shows it. */
	public int emc() {
		return energy / SCALE;
	}

	/** Length of the bar of the screen, out of {@code full}. */
	public int progress(int full) {
		int value = targetValue();
		if (value == 0) {
			return 0;
		}
		return emc() > value ? full : (int) ((long) emc() * full / value);
	}

	/**
	 * One tick: makes the target while there is energy and room, then eats one item. The gem, the ring and the band
	 * lying in the condenser act after it, whether it works or not; that is the caller's.
	 *
	 * @return whether the content changed
	 */
	public boolean tick() {
		if (!canCondense()) {
			return false;
		}
		boolean changed = false;
		S target = condenser.get(TARGET);
		long cost = (long) targetValue() * SCALE;
		while (energy >= cost && store(condenser.product(target))) {
			energy -= (int) cost;
			changed = true;
		}
		return eat(target) || changed;
	}

	/** Energy from a relay or a collector: all of it or nothing, and only while the target can be made. */
	public boolean receive(int scaled, boolean simulate) {
		if (!canCondense() || (long) energy + scaled > CAPACITY) {
			return false;
		}
		if (!simulate) {
			energy += scaled;
		}
		return true;
	}

	/** Whether a pipe may take from the slot: only what equals the target, or anything while there is none. */
	public boolean givesOut(int slot) {
		S stack = slot < FIRST ? null : condenser.get(slot);
		S target = condenser.get(TARGET);
		return stack != null && (target == null || condenser.isTarget(stack, target));
	}

	/** Whether there is a target with a value, and an empty slot or room for the whole stack of the target. */
	public boolean canCondense() {
		if (targetValue() == 0) {
			return false;
		}
		return !isFull() || slotFor(condenser.get(TARGET)) >= 0;
	}

	/** EMC of the target; a worn one is worth nothing here, however little it lost. */
	private int targetValue() {
		S target = condenser.get(TARGET);
		return target == null || condenser.isWorn(target) ? 0 : condenser.value(target);
	}

	/** Every slot is taken, the target's among them. */
	private boolean isFull() {
		for (int slot = 0; slot < SLOTS; slot++) {
			if (condenser.get(slot) == null) {
				return false;
			}
		}
		return true;
	}

	/** Eats one item of the first stack that has a value, is not the target nor a Klein star, and fits in the store. */
	private boolean eat(S target) {
		for (int slot = FIRST; slot < SLOTS; slot++) {
			S stack = condenser.get(slot);
			if (stack == null || condenser.isTarget(stack, target) || condenser.isKleinStar(stack)) {
				continue;
			}
			long gain = (long) condenser.value(stack) * SCALE;
			if (gain != 0 && energy + gain <= CAPACITY) {
				energy += (int) gain;
				condenser.take(slot, 1);
				return true;
			}
		}
		return false;
	}

	private boolean store(S product) {
		int slot = slotFor(product);
		if (slot < 0) {
			return false;
		}
		S held = condenser.get(slot);
		condenser.set(slot, held == null ? product : condenser.withCount(held, condenser.count(held) + condenser.count(product)));
		return true;
	}

	/** The first slot that is empty or takes the whole stack over the equal one it holds; -1 without any. */
	private int slotFor(S stack) {
		for (int slot = FIRST; slot < SLOTS; slot++) {
			S held = condenser.get(slot);
			if (held == null || condenser.same(held, stack) && condenser.count(held) <= condenser.maxCount(stack) - condenser.count(stack)) {
				return slot;
			}
		}
		return -1;
	}
}
