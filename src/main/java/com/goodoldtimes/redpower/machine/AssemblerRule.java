package com.goodoldtimes.redpower.machine;

import java.util.List;
import java.util.function.Predicate;

/**
 * What an assembler uses: the sixteen places of its pattern say which item, and the item comes out of its stock. It goes
 * from place to place, one for each pulse, or a channel of a bundled cable picks the place.
 *
 * @param <S> a stack, as {@link ItemMatch} sees it
 */
public final class AssemblerRule<S> {
	public static final int PLACES = 16;
	/** The marks of a new machine, one bit for each place: all are skipped but the first. */
	public static final int SKIPPED_AT_FIRST = 0xFFFE;
	/** No stack of the stock, or no place. */
	public static final int NONE = -1;

	/**
	 * @param stock which stack of the stock is used, {@link #NONE} for none
	 * @param next  the place of the next pulse
	 */
	public record Step(int stock, int next) {
	}

	private final ItemMatch<S> match;
	private final Predicate<S> isEmpty;

	public AssemblerRule(ItemMatch<S> match, Predicate<S> isEmpty) {
		this.match = match;
		this.isEmpty = isEmpty;
	}

	/** A pulse at the place {@code current}. The first place is never skipped, whatever its mark. */
	public Step pulse(List<S> pattern, List<S> stock, int current, int skipped) {
		int next = current;
		do {
			next = (next + 1) % PLACES;
		} while (next != 0 && isSkipped(next, skipped));
		return new Step(find(pattern.get(current), stock), next);
	}

	/** The place the lit channels pick, the lowest; {@link #NONE} when none is lit. */
	public static int picked(int lit) {
		return lit == 0 ? NONE : Integer.numberOfTrailingZeros(lit);
	}

	/** The first stack of the stock that is the wanted item, however worn; {@link #NONE} when the place is empty or no stack is. */
	public int find(S wanted, List<S> stock) {
		if (isEmpty.test(wanted)) {
			return NONE;
		}
		for (int slot = 0; slot < stock.size(); slot++) {
			if (!isEmpty.test(stock.get(slot)) && match.sameKind(wanted, stock.get(slot))) {
				return slot;
			}
		}
		return NONE;
	}

	public static boolean isSkipped(int place, int skipped) {
		return (skipped >> place & 1) != 0;
	}

	/** The marks once the places that hold something lost theirs. */
	public int marks(List<S> pattern, int skipped) {
		int left = skipped;
		for (int place = 0; place < PLACES; place++) {
			if (!isEmpty.test(pattern.get(place))) {
				left &= ~(1 << place);
			}
		}
		return left;
	}
}
