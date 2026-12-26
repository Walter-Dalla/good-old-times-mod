package com.goodoldtimes.redpower.machine;

import java.util.List;

/**
 * Whether two stacks are the same thing for a machine that compares items: the same item, the same
 * distinction and wear in the same band. A stack is seen only through its {@link View}.
 *
 * @param <S> a stack; one with count 0 is an empty slot, never {@code null}
 */
public final class ItemMatch<S> {
	/** Up to this wear an item is as good as new. */
	private static final int NEW = 1;

	/** What the comparison reads of a stack. */
	public interface View<S> {
		/** The item, compared with {@code equals}. */
		Object item(S stack);

		/** What today tells apart items that had an id or a subtype of their own in 1.2.5, compared with {@code equals}. */
		Object distinction(S stack);

		/** The wear, 0 for an item that does not wear. */
		int wear(S stack);

		/** The wear at which the item breaks, 0 for an item that does not wear. */
		int largestWear(S stack);

		int count(S stack);
	}

	private enum Band {
		NEW, USED, LAST
	}

	private final View<S> view;

	public ItemMatch(View<S> view) {
		this.view = view;
	}

	/** The same item, whatever its wear. */
	public boolean sameKind(S one, S other) {
		return view.item(one).equals(view.item(other)) && view.distinction(one).equals(view.distinction(other));
	}

	/** The same item, with wear in the same band. Counts do not matter. */
	public boolean matches(S one, S other) {
		return sameKind(one, other) && (view.wear(one) == view.wear(other) || band(one) == band(other));
	}

	private Band band(S stack) {
		int wear = view.wear(stack);
		if (wear <= NEW) {
			return Band.NEW;
		}
		return wear == view.largestWear(stack) - 1 ? Band.LAST : Band.USED;
	}

	private boolean isEmpty(S stack) {
		return view.count(stack) == 0;
	}

	/**
	 * How many to take from each slot to gather {@code count} that match {@code wanted}, first slot
	 * first; fewer than {@code count} when there are not enough. Stacks with different data stay
	 * different stacks: what is taken from two slots is not one stack until the caller finds them equal.
	 */
	public int[] gather(S wanted, int count, List<S> slots) {
		int[] taken = new int[slots.size()];
		int missing = count;
		for (int slot = 0; slot < taken.length && missing > 0; slot++) {
			S stack = slots.get(slot);
			if (!isEmpty(stack) && matches(wanted, stack)) {
				taken[slot] = Math.min(view.count(stack), missing);
				missing -= taken[slot];
			}
		}
		return taken;
	}

	/** The pattern these slots hold now; it reads them at every question. */
	public Pattern pattern(List<S> slots) {
		return new Pattern(slots);
	}

	/** Whether nothing of what {@link Pattern#missing(List)} answered is missing. */
	public static boolean isComplete(int[] missing) {
		for (int count : missing) {
			if (count > 0) {
				return false;
			}
		}
		return true;
	}

	/** A grid of slots, each asking for a number of one item. */
	public final class Pattern {
		private final List<S> slots;

		private Pattern(List<S> slots) {
			this.slots = slots;
		}

		public boolean isEmpty() {
			return slots.stream().allMatch(ItemMatch.this::isEmpty);
		}

		/** The first slot that asks for this item, -1 for none. */
		public int firstMatch(S stack) {
			for (int slot = 0; slot < slots.size(); slot++) {
				if (asks(slot, stack)) {
					return slot;
				}
			}
			return -1;
		}

		private boolean asks(int slot, S stack) {
			return !ItemMatch.this.isEmpty(slots.get(slot)) && matches(slots.get(slot), stack);
		}

		/** Whether a filter with this pattern lets the item pass, in any number; an empty pattern lets everything pass. */
		public boolean accepts(S stack) {
			return isEmpty() || firstMatch(stack) >= 0;
		}

		/**
		 * What each slot still asks for with {@code stock} in hand. As in the original, slots that ask
		 * for the same item all ask for the number of the first of them, and the stock counts only for
		 * that first one: a pattern with an item twice is never complete.
		 */
		public int[] missing(List<S> stock) {
			int[] missing = new int[slots.size()];
			for (int slot = 0; slot < missing.length; slot++) {
				S asked = slots.get(slot);
				missing[slot] = ItemMatch.this.isEmpty(asked) ? 0 : view.count(slots.get(firstMatch(asked)));
			}
			for (S stack : stock) {
				int slot = ItemMatch.this.isEmpty(stack) ? -1 : firstMatch(stack);
				if (slot >= 0) {
					missing[slot] -= Math.min(missing[slot], view.count(stack));
				}
			}
			return missing;
		}

		/** How many of {@code stack} are still asked for with {@code stock} in hand. */
		public int wanted(S stack, List<S> stock) {
			int slot = firstMatch(stack);
			return slot < 0 ? 0 : Math.min(missing(stock)[slot], view.count(stack));
		}

		/**
		 * The slot whose number is reached first when the stacks of {@code stock} are counted in their
		 * order, -1 for none. The order of the stock decides, not the order of the pattern.
		 */
		public int firstComplete(List<S> stock) {
			int[] found = new int[slots.size()];
			for (S stack : stock) {
				if (ItemMatch.this.isEmpty(stack)) {
					continue;
				}
				for (int slot = 0; slot < found.length; slot++) {
					if (asks(slot, stack)) {
						found[slot] += view.count(stack);
						if (found[slot] >= view.count(slots.get(slot))) {
							return slot;
						}
					}
				}
			}
			return -1;
		}
	}
}
