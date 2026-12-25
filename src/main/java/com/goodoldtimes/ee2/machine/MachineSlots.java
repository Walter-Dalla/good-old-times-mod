package com.goodoldtimes.ee2.machine;

/**
 * The slots of a machine, as its rule reads and changes them. {@code S} is the caller's own stack type, which the
 * rule never looks into; an empty slot is null, never a stack of zero.
 */
public interface MachineSlots<S> {
	S get(int slot);

	/** {@code null} empties the slot. */
	void set(int slot, S stack);

	int count(S stack);

	/** Size of a full stack of it. */
	int maxCount(S stack);

	/** An equal stack with another count, always above zero; the one given is left as it is. */
	S withCount(S stack, int count);

	/** Whether the two may lie in one slot. */
	boolean same(S one, S other);

	/** Takes {@code taken} items out of a slot that holds at least as many. */
	default void take(int slot, int taken) {
		S stack = get(slot);
		int left = count(stack) - taken;
		set(slot, left == 0 ? null : withCount(stack, left));
	}
}
