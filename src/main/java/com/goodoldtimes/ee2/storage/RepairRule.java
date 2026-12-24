package com.goodoldtimes.ee2.storage;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.ee2.storage.StorageEffects.Slot;

/**
 * The repair of a storage with a Talisman of Repair: 1 point of damage off each damaged item, every 20 ticks.
 * One instance per storage. Its counter is not saved: it starts again when the storage loads.
 */
public final class RepairRule {
	private static final int INTERVAL = 20;

	private int timer;

	/**
	 * One tick. True when the storage repairs in this one: the 21st tick with the effect on (the counter is
	 * read before it rises), then every 20. With the effect off the counter stands still and keeps its value.
	 */
	public boolean tick(boolean on) {
		if (!on) {
			return false;
		}
		boolean due = timer >= INTERVAL;
		if (due) {
			timer = 0;
		}
		timer++;
		return due;
	}

	/**
	 * The slots that lose 1 point of damage in a tick that repairs. {@code excluded} marks the chargeable items
	 * of the mod, whose damage was a charge bar in the original.
	 */
	public static List<Integer> repaired(List<Slot> slots, int visible) {
		List<Integer> repaired = new ArrayList<>();
		for (int i = 0; i < Math.min(visible, slots.size()); i++) {
			Slot slot = slots.get(i);
			if (!slot.isEmpty() && !slot.excluded() && slot.maxDamage() > 0 && slot.damage() >= 1) {
				repaired.add(i);
			}
		}
		return repaired;
	}
}
