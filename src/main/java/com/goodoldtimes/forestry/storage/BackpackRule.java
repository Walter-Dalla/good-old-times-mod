package com.goodoldtimes.forestry.storage;

import java.util.List;
import java.util.function.Predicate;

/**
 * How a backpack takes what the player picks up and trades with a chest, with no game class. No method
 * creates or loses an item: what does not fit stays where it was.
 */
public final class BackpackRule {
	/**
	 * A stack that is never empty.
	 *
	 * @param item equal only for stacks that may merge
	 * @param max the most of this item one slot holds
	 */
	public record Stack(String item, int count, int max) {
		Stack withCount(int newCount) {
			return new Stack(item, newCount, max);
		}

		/** How many of the other stack fit on top of this one. */
		int roomFor(Stack other) {
			return item.equals(other.item) ? Math.max(0, max - count) : 0;
		}
	}

	/** An inventory; an empty slot is null. */
	public interface Slots {
		int size();

		Stack get(int slot);

		void set(int slot, Stack stackOrNull);
	}

	/** What a backpack does on its own; sneaking and using it in the air goes to the next one. */
	public enum Mode {
		NORMAL,
		/** Collects nothing. It still empties into a chest. */
		LOCKED,
		/** Pulls from a chest instead of emptying into it. */
		RECEIVE,
		/** Refills the stacks of the player: {@link ResupplyRule}. */
		RESUPPLY;

		public Mode next() {
			return values()[(ordinal() + 1) % values().length];
		}
	}

	/** A backpack the player carries. */
	public record Pack(Mode mode, Predicate<String> accepts, Slots contents) {
	}

	private BackpackRule() {
	}

	/**
	 * The player picks a stack up. When a backpack is for this item, the stacks the player already has
	 * are filled first, even if that backpack is locked or full; then each backpack that is not locked
	 * stores what it can.
	 *
	 * @param playerInventory the 36 slots, then the 4 of armor
	 * @param packs the backpacks in the 36 slots, by kind (miner, digger, forester, hunter, adventurer,
	 *     builder) and, in a kind, by slot
	 * @param backpackScreenOpen whether the open screen is of a backpack; for a bee, which only the
	 *     apiarist bag takes, whether it is of that bag or of the apiarist chest
	 * @return the count left for the game to pick up as usual
	 */
	public static int pickUp(Stack picked, Slots playerInventory, List<Pack> packs, boolean backpackScreenOpen) {
		if (backpackScreenOpen || packs.stream().noneMatch(pack -> pack.accepts.test(picked.item))) {
			return picked.count;
		}
		int left = topOff(picked, playerInventory);
		for (Pack pack : packs) {
			if (left == 0) {
				break;
			}
			if (pack.mode != Mode.LOCKED && pack.accepts.test(picked.item)) {
				left = store(picked.withCount(left), pack.contents);
			}
		}
		return left;
	}

	/**
	 * Stores a stack in one backpack: on top of every equal stack first, then the rest in the first empty
	 * slot.
	 *
	 * @return the count that did not fit
	 */
	public static int store(Stack stack, Slots contents) {
		int left = topOff(stack, contents);
		if (left == 0) {
			return 0;
		}
		for (int slot = 0; slot < contents.size(); slot++) {
			if (contents.get(slot) == null) {
				contents.set(slot, stack.withCount(left));
				return 0;
			}
		}
		return left;
	}

	/** Fills the equal stacks already there, in slot order; returns the count left. */
	private static int topOff(Stack stack, Slots slots) {
		int left = stack.count;
		for (int slot = 0; slot < slots.size() && left > 0; slot++) {
			Stack there = slots.get(slot);
			int moved = there == null ? 0 : Math.min(there.roomFor(stack), left);
			if (moved > 0) {
				slots.set(slot, there.withCount(there.count + moved));
				left -= moved;
			}
		}
		return left;
	}
}
