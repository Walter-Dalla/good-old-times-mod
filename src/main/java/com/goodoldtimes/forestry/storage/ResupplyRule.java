package com.goodoldtimes.forestry.storage;

import com.goodoldtimes.forestry.storage.BackpackRule.Mode;
import com.goodoldtimes.forestry.storage.BackpackRule.Pack;
import com.goodoldtimes.forestry.storage.BackpackRule.Slots;
import com.goodoldtimes.forestry.storage.BackpackRule.Stack;

/**
 * How a backpack in {@link Mode#RESUPPLY} refills the stacks of the player, with no game class. Each
 * backpack counts by itself from {@link #START} to {@link #READY}; from then on every call refills, and
 * the counter stays there.
 */
public final class ResupplyRule {
	/** The counter of a backpack that has just been put in {@link Mode#RESUPPLY}. */
	public static final int START = 3;
	/** The counter from which each call refills. */
	public static final int READY = 40;

	private ResupplyRule() {
	}

	/**
	 * One tick of one backpack. The caller does not call it while the screen of a backpack is open, nor
	 * before the player first moves an item in a screen, nor ever for the apiarist bag.
	 *
	 * @param counter what the last call returned for this backpack, or {@link #START}
	 * @param playerInventory the 36 slots, then the 4 of armor
	 * @return the counter for the next call; {@link #START} when the backpack is in another mode
	 */
	public static int tick(int counter, Slots playerInventory, Pack pack) {
		if (pack.mode() != Mode.RESUPPLY) {
			return START;
		}
		if (counter < READY) {
			return counter + 1;
		}
		Slots contents = pack.contents();
		for (int slot = 0; slot < contents.size(); slot++) {
			Stack stack = contents.get(slot);
			if (stack != null && giveOne(stack, playerInventory)) {
				contents.set(slot, stack.count() == 1 ? null : stack.withCount(stack.count() - 1));
			}
		}
		return counter;
	}

	/** Puts one unit on the first equal stack with room; false when the player has none. */
	private static boolean giveOne(Stack stack, Slots playerInventory) {
		for (int slot = 0; slot < playerInventory.size(); slot++) {
			Stack there = playerInventory.get(slot);
			if (there != null && there.roomFor(stack) > 0) {
				playerInventory.set(slot, there.withCount(there.count() + 1));
				return true;
			}
		}
		return false;
	}
}
