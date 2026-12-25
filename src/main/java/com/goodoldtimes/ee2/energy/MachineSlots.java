package com.goodoldtimes.ee2.energy;

/** The slots of a machine, read and written in place by its rule. */
public interface MachineSlots {
	/** The stack in {@code slot}, or null when it is empty. */
	MachineStack get(int slot);

	/** Puts a stack in {@code slot}; null empties it. */
	void set(int slot, MachineStack stack);
}
