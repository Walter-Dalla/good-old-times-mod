package com.goodoldtimes.buildcraft.factory;

import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * The automatic crafting table, free of any game class: nine slots hold the pattern as real
 * items. Pipes top up the slots that already hold an item and pull whole crafts while every slot
 * keeps one item (a slot down to its last item takes one from a neighbour inventory); a player
 * taking the result uses one item of every slot.
 *
 * @param <I> the caller's item kind; two items are the same when {@link Object#equals} says so
 * @param <R> the caller's craft result
 */
public final class AutoWorkbenchRule<I, R> {
	/** Slots of the pattern grid, row by row. */
	public static final int SLOTS = 9;
	/** Most items a slot holds, whatever the item allows. */
	public static final int SLOT_LIMIT = 64;
	/** The order neighbours are asked for a missing item. */
	public static final List<MjSide> NEIGHBOUR_ORDER =
			List.of(MjSide.WEST, MjSide.EAST, MjSide.DOWN, MjSide.UP, MjSide.NORTH, MjSide.SOUTH);

	/** Facts about items the rule needs. */
	public interface Items<I> {
		/** How many of {@code item} stack together. */
		int maxStack(I item);

		/** What {@code item} leaves behind when used in a craft (one of it), or {@code null}. */
		I remainder(I item);
	}

	/** The crafting recipes. */
	public interface Recipes<I, R> {
		/**
		 * The result of a 3x3 grid, one item per slot.
		 *
		 * @param grid {@link #SLOTS} entries, row by row; {@code null} for an empty slot
		 * @return the result, or {@code null} when no recipe matches
		 */
		R result(List<I> grid);
	}

	/** An inventory beside the table, asked for an item a slot cannot spare. */
	public interface Inventory<I> {
		int size();

		/** The item in the slot, or {@code null} when it is empty. */
		I item(int slot);

		int count(int slot);

		/** Puts {@code count} of {@code item} in the slot; {@code null} or 0 empties it. */
		void set(int slot, I item, int count);
	}

	/**
	 * A craft that happened.
	 *
	 * @param result    what the recipe makes
	 * @param leftovers remainders (bucket of a milk bucket) with no empty slot to go back to;
	 *                  the caller drops them
	 */
	public record Craft<I, R>(R result, List<I> leftovers) {
	}

	/** One item taken for a craft: where from, so it can be put back or replaced by its remainder. */
	private record Taken<I>(Inventory<I> inventory, int slot, I item) {
	}

	private final Items<I> items;
	private final Recipes<I, R> recipes;
	@SuppressWarnings("unchecked")
	private final I[] slotItems = (I[]) new Object[SLOTS];
	private final int[] slotCounts = new int[SLOTS];
	private final Inventory<I> grid = new Inventory<>() {
		@Override
		public int size() {
			return SLOTS;
		}

		@Override
		public I item(int slot) {
			return AutoWorkbenchRule.this.item(slot);
		}

		@Override
		public int count(int slot) {
			return AutoWorkbenchRule.this.count(slot);
		}

		@Override
		public void set(int slot, I item, int count) {
			AutoWorkbenchRule.this.set(slot, item, count);
		}
	};

	public AutoWorkbenchRule(Items<I> items, Recipes<I, R> recipes) {
		this.items = items;
		this.recipes = recipes;
	}

	/** The item in a grid slot, or {@code null} when it is empty. */
	public I item(int slot) {
		return slotCounts[slot] > 0 ? slotItems[slot] : null;
	}

	public int count(int slot) {
		return slotCounts[slot];
	}

	/** Puts {@code count} of {@code item} in a grid slot; {@code null} or 0 empties it. */
	public void set(int slot, I item, int count) {
		boolean empty = item == null || count <= 0;
		slotItems[slot] = empty ? null : item;
		slotCounts[slot] = empty ? 0 : count;
	}

	/** What the grid crafts as it stands, shown in the result slot; {@code null} for nothing. */
	public R preview() {
		List<I> pattern = new ArrayList<>(SLOTS);
		for (int i = 0; i < SLOTS; i++) {
			pattern.add(item(i));
		}
		return recipes.result(pattern);
	}

	/**
	 * Inserts from a pipe: one item at a time into the slot holding the same item with the fewest
	 * (the first such slot on a tie), until the items are spent or no such slot has room. An
	 * item no slot holds is refused.
	 *
	 * @param doInsert false only asks: the grid does not change
	 * @return how many were taken (or would be)
	 */
	public int insert(I item, int count, boolean doInsert) {
		Objects.requireNonNull(item, "item");
		int[] counts = doInsert ? slotCounts : slotCounts.clone();
		int limit = Math.min(items.maxStack(item), SLOT_LIMIT);
		int taken = 0;
		while (taken < count) {
			int target = -1;
			for (int i = 0; i < SLOTS; i++) {
				if (counts[i] > 0 && item.equals(slotItems[i]) && (target == -1 || counts[i] < counts[target])) {
					target = i;
				}
			}
			if (target == -1 || counts[target] + 1 > limit) {
				break;
			}
			counts[target]++;
			taken++;
		}
		return taken;
	}

	/**
	 * Crafts for a pipe, keeping the pattern: each non-empty slot gives one item, and a slot
	 * holding exactly one keeps it and takes an equal item from a neighbour instead, neighbours in
	 * {@link #NEIGHBOUR_ORDER}, first matching slot. If a slot cannot be served, or no recipe
	 * matches, everything taken goes back.
	 *
	 * @param neighbours the inventory beside each face, or {@code null} for none
	 * @param doCraft    false only asks: nothing changes
	 * @return the craft, or {@code null} when nothing is crafted
	 */
	public Craft<I, R> craftForPipe(Function<MjSide, Inventory<I>> neighbours, boolean doCraft) {
		return craft(1, neighbours, doCraft);
	}

	/**
	 * Crafts when a player takes the result: each non-empty slot gives one item, a slot holding
	 * one is left empty, and no neighbour is asked.
	 *
	 * @return the craft, or {@code null} when nothing is crafted
	 */
	public Craft<I, R> craftByHand() {
		return craft(0, side -> null, true);
	}

	private Craft<I, R> craft(int itemsToLeave, Function<MjSide, Inventory<I>> neighbours, boolean doCraft) {
		List<Taken<I>> taken = new ArrayList<>();
		List<I> pattern = new ArrayList<>(Collections.nCopies(SLOTS, null));
		for (int i = 0; i < SLOTS; i++) {
			I item = item(i);
			if (item == null) {
				continue;
			}
			Taken<I> one = slotCounts[i] <= itemsToLeave ? fromNeighbour(item, neighbours) : takeOne(grid, i);
			if (one == null) {
				putBack(taken);
				return null;
			}
			taken.add(one);
			pattern.set(i, item);
		}
		R result = recipes.result(pattern);
		if (result == null || !doCraft) {
			putBack(taken);
			return result == null ? null : new Craft<>(result, List.of());
		}
		List<I> leftovers = new ArrayList<>();
		for (Taken<I> one : taken) {
			I remainder = items.remainder(one.item);
			if (remainder == null) {
				continue;
			}
			if (one.inventory.item(one.slot) == null) {
				one.inventory.set(one.slot, remainder, 1);
			} else {
				leftovers.add(remainder);
			}
		}
		return new Craft<>(result, List.copyOf(leftovers));
	}

	private Taken<I> fromNeighbour(I item, Function<MjSide, Inventory<I>> neighbours) {
		for (MjSide side : NEIGHBOUR_ORDER) {
			Inventory<I> inventory = neighbours.apply(side);
			if (inventory == null) {
				continue;
			}
			for (int j = 0; j < inventory.size(); j++) {
				if (inventory.count(j) > 0 && item.equals(inventory.item(j))) {
					return takeOne(inventory, j);
				}
			}
		}
		return null;
	}

	private static <I> Taken<I> takeOne(Inventory<I> inventory, int slot) {
		I item = inventory.item(slot);
		inventory.set(slot, item, inventory.count(slot) - 1);
		return new Taken<>(inventory, slot, item);
	}

	private static <I> void putBack(List<Taken<I>> taken) {
		for (Taken<I> one : taken) {
			I there = one.inventory.item(one.slot);
			if (there == null) {
				one.inventory.set(one.slot, one.item, 1);
			} else {
				one.inventory.set(one.slot, there, one.inventory.count(one.slot) + 1);
			}
		}
	}
}
