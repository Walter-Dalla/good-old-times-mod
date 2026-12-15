package com.goodoldtimes.redpower.base;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * How an alloy recipe reads and takes the furnace's input slots. The place of an item does not
 * matter: each need is covered by the sum of every slot it accepts. A list of slots keeps one entry
 * per slot, {@code null} for an empty one.
 */
public final class AlloyMatch {
	/** One ingredient of a recipe: what it accepts and how many items it takes. */
	public record Need<N>(N kind, int count) {
	}

	/** What a filled slot holds. */
	public record Slot<S>(S kind, int count) {
	}

	private AlloyMatch() {
	}

	/**
	 * Whether the slots cover every need. Each need is counted on its own: two needs that accept the
	 * same item do not add up.
	 */
	public static <N, S> boolean matches(List<Need<N>> needs, List<Slot<S>> slots, BiPredicate<N, S> accepts) {
		for (Need<N> need : needs) {
			int missing = need.count();
			for (Slot<S> slot : slots) {
				if (slot != null && accepts.test(need.kind(), slot.kind())) {
					missing -= slot.count();
				}
			}
			if (missing > 0) {
				return false;
			}
		}
		return true;
	}

	/**
	 * The slots after one operation of a recipe that {@link #matches}: each need takes from the slots
	 * it accepts, first slot first, until its count is met.
	 *
	 * @param container what a used up slot keeps (the empty bucket of a filled one), {@code null} for
	 *                  nothing; it replaces the whole slot, and a slot with items left keeps none
	 */
	public static <N, S> List<Slot<S>> consume(List<Need<N>> needs, List<Slot<S>> slots, BiPredicate<N, S> accepts,
			Function<S, Slot<S>> container) {
		List<Slot<S>> left = new ArrayList<>(slots);
		for (Need<N> need : needs) {
			int missing = need.count();
			for (int i = 0; i < left.size() && missing > 0; i++) {
				Slot<S> slot = left.get(i);
				if (slot == null || !accepts.test(need.kind(), slot.kind())) {
					continue;
				}
				if (slot.count() > missing) {
					left.set(i, new Slot<>(slot.kind(), slot.count() - missing));
				} else {
					left.set(i, container.apply(slot.kind()));
				}
				missing -= slot.count();
			}
		}
		return left;
	}

	/** The recipe the furnace makes when several match: the lowest id in natural string order. */
	public static <R> Optional<R> choose(Collection<R> recipes, Function<R, String> id, Predicate<R> matches) {
		return recipes.stream().filter(matches).min(Comparator.comparing(id));
	}
}
