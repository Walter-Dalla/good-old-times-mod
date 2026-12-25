package com.goodoldtimes.ee2.power;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

/**
 * How the drops of one action are piled up ({@code docs/modpack/equivalent-exchange-2-poder.md} § Trouxa), which gives
 * the order in which a loot ball hands them out. Pure: no game class.
 */
public final class DropListRule {
	/**
	 * A stack of drops.
	 *
	 * @param kind equal in two stacks that may be joined
	 * @param max  the most of this kind in one stack
	 */
	public record Pile(int kind, int count, int max) {
		private Pile withCount(int count) {
			return new Pile(kind, count, max);
		}
	}

	private DropListRule() {
	}

	/**
	 * The list with {@code drop} in it. First the piles already there are joined; then the drop looks at the first one
	 * only: it fills that one when it is of its kind, and otherwise goes to the end, even when a pile of its kind is
	 * further on, which the next addition joins. What is over after filling goes on to the next place.
	 */
	public static List<Pile> add(List<Pile> piles, Pile drop) {
		List<@Nullable Pile> places = join(piles);
		Pile left = drop;
		for (int i = 0; i < places.size() && left != null; i++) {
			Pile pile = places.get(i);
			if (pile == null) {
				places.set(i, left);
				left = null;
			} else if (pile.kind == left.kind && pile.count < pile.max) {
				int moved = Math.min(left.count, pile.max - pile.count);
				places.set(i, pile.withCount(pile.count + moved));
				left = moved == left.count ? null : left.withCount(left.count - moved);
			} else {
				places.add(left);
				left = null;
			}
		}
		if (left != null) {
			// The original loses this rest.
			places.add(left);
		}
		List<Pile> after = new ArrayList<>();
		for (Pile pile : places) {
			if (pile != null) {
				after.add(pile);
			}
		}
		return after;
	}

	/** Fills each pile from the others of its kind, in order; a pile used up leaves an empty place, null. */
	private static List<@Nullable Pile> join(List<Pile> piles) {
		List<@Nullable Pile> places = new ArrayList<>(piles);
		for (int i = 0; i < places.size(); i++) {
			for (int j = 0; j < places.size(); j++) {
				Pile to = places.get(i);
				Pile from = places.get(j);
				if (i == j || to == null || from == null || to.kind != from.kind || to.count >= to.max) {
					continue;
				}
				int moved = Math.min(from.count, to.max - to.count);
				places.set(i, to.withCount(to.count + moved));
				places.set(j, moved == from.count ? null : from.withCount(from.count - moved));
			}
		}
		return places;
	}
}
