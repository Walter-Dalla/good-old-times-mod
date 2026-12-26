package com.goodoldtimes.redpower.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * What the regulator lets in, when it sends and when it gives redstone. It has 27 slots: nine of the pattern of what
 * comes in, nine of stock and nine of the pattern of what the inventory in front is to hold. No method changes the
 * lists it is given.
 *
 * @param <S> a stack; one with count 0 is an empty slot, never {@code null}
 */
public final class RegulatorRule<S> {
	/** The slots of each of the three grids. */
	public static final int GRID = 9;
	/** The first slot of the stock. */
	public static final int STOCK = GRID;
	/** The first slot of the pattern of what the inventory in front is to hold. */
	public static final int OUTPUT = 2 * GRID;

	/** Their order is the order of the states of the button and the number that is saved. */
	public enum Mode {
		/** Sends the whole stock, and only once it is complete. */
		WHOLE,
		/** Sends what the inventory in front lacks, as far as the stock has it. */
		MISSING
	}

	/** What the rule reads of a stack besides what {@link ItemMatch} does. */
	public interface View<S> extends ItemMatch.View<S> {
		/** Whether two stacks are one when they lie in one slot: every data counts. */
		boolean merges(S one, S other);

		/** The most of this stack that a slot holds. */
		int most(S stack);

		/** The same with another count; with 0, an empty slot. */
		S counting(S stack, int count);
	}

	/**
	 * What became of a stack that came to the work face.
	 *
	 * @param stock     the nine slots of the stock now
	 * @param left      what goes on with the tube, empty when all of it came in
	 * @param checkSoon whether all that was missing of it came in, which asks for a check in two ticks
	 */
	public record Entry<S>(List<S> stock, S left, boolean checkSoon) {
	}

	/**
	 * What a check decided.
	 *
	 * @param lit   whether it gives redstone now
	 * @param stock the nine slots of the stock now
	 * @param sent  what leaves, in this order; the machine works when it is not empty
	 */
	public record Check<S>(boolean lit, List<S> stock, List<S> sent) {
	}

	private final View<S> view;
	private final ItemMatch<S> match;

	public RegulatorRule(View<S> view) {
		this.view = view;
		this.match = new ItemMatch<>(view);
	}

	private static <S> List<S> grid(List<S> slots, int first) {
		return slots.subList(first, first + GRID);
	}

	private boolean isEmpty(S stack) {
		return view.count(stack) == 0;
	}

	/** How many of this stack the stock still lacks; none when there is no pattern of what comes in. */
	private int wanted(List<S> slots, S stack) {
		return match.pattern(grid(slots, 0)).wanted(stack, grid(slots, STOCK));
	}

	/** Whether the stock lacks some of this stack and has room for one of it. */
	public boolean takes(List<S> slots, S stack) {
		return wanted(slots, stack) > 0 && grid(slots, STOCK).stream().anyMatch(held -> isEmpty(held) || room(held, stack) > 0);
	}

	/** How many of a stack go on top of one that is there. */
	private int room(S held, S stack) {
		return view.merges(held, stack) ? view.most(held) - view.count(held) : 0;
	}

	/**
	 * Takes of a stack what the stock lacks, as far as there is room, and leaves the rest. The original lost what was
	 * lacking and had no room when the stack was larger than what was lacking.
	 */
	public Entry<S> enter(List<S> slots, S stack) {
		List<S> stock = new ArrayList<>(grid(slots, STOCK));
		int wanted = wanted(slots, stack);
		int missing = wanted;
		for (int slot = 0; slot < GRID && missing > 0; slot++) {
			S held = stock.get(slot);
			int moved = isEmpty(held) ? 0 : Math.min(missing, room(held, stack));
			if (moved > 0) {
				stock.set(slot, view.counting(held, view.count(held) + moved));
				missing -= moved;
			}
		}
		for (int slot = 0; slot < GRID && missing > 0; slot++) {
			if (isEmpty(stock.get(slot))) {
				int moved = Math.min(missing, view.most(stack));
				stock.set(slot, view.counting(stack, moved));
				missing -= moved;
			}
		}
		return new Entry<>(stock, view.counting(stack, view.count(stack) - wanted + missing), wanted > 0 && missing == 0);
	}

	/**
	 * Looks at the stock and at the inventory in front, once nothing waits to leave.
	 *
	 * @param lit    whether it gives redstone until now
	 * @param target the stacks of the inventory in front, or nothing when there is no inventory
	 */
	public Check<S> check(Mode mode, boolean lit, List<S> slots, Optional<List<S>> target) {
		List<S> stock = List.copyOf(grid(slots, STOCK));
		ItemMatch<S>.Pattern input = match.pattern(grid(slots, 0));
		ItemMatch<S>.Pattern output = match.pattern(grid(slots, OUTPUT));
		boolean compares = target.isPresent() && !output.isEmpty();
		int[] lacking = compares ? output.missing(target.get()) : new int[GRID];
		if (compares && ItemMatch.isComplete(lacking)) {
			return new Check<>(true, stock, List.of());
		}
		boolean ready = !input.isEmpty() && ItemMatch.isComplete(input.missing(stock));
		// A signal that was on with nothing to compare goes off first, and the stock leaves with the next check.
		boolean sends = lit ? compares && ready : ready || compares && mode == Mode.MISSING;
		if (!sends) {
			return new Check<>(false, stock, List.of());
		}
		Check<S> sent = compares && mode == Mode.MISSING ? sendLacking(stock, grid(slots, OUTPUT), lacking) : sendAll(stock);
		return sent.sent.isEmpty() ? new Check<>(lit, stock, List.of()) : sent;
	}

	private Check<S> sendAll(List<S> stock) {
		return new Check<>(true, stock.stream().map(stack -> view.counting(stack, 0)).toList(), stock.stream().filter(stack -> !isEmpty(stack)).toList());
	}

	/** Slot by slot of the pattern, no more at a time than the slot asks for. */
	private Check<S> sendLacking(List<S> before, List<S> output, int[] lacking) {
		List<S> stock = new ArrayList<>(before);
		List<S> sent = new ArrayList<>();
		for (int slot = 0; slot < GRID; slot++) {
			for (int left = lacking[slot]; left > 0; left -= view.count(output.get(slot))) {
				sent.addAll(collect(stock, output.get(slot), Math.min(left, view.count(output.get(slot)))));
			}
		}
		return new Check<>(true, stock, sent);
	}

	/** Takes up to {@code count} of an item out of the stock: one stack, and one more for each that has other data. */
	private List<S> collect(List<S> stock, S wanted, int count) {
		int[] taken = match.gather(wanted, count, stock);
		List<S> stacks = new ArrayList<>();
		for (int slot = 0; slot < GRID; slot++) {
			if (taken[slot] > 0) {
				S held = stock.get(slot);
				stock.set(slot, view.counting(held, view.count(held) - taken[slot]));
				add(stacks, view.counting(held, taken[slot]));
			}
		}
		return stacks;
	}

	private void add(List<S> stacks, S more) {
		for (int index = 0; index < stacks.size(); index++) {
			S stack = stacks.get(index);
			if (view.count(more) <= room(stack, more)) {
				stacks.set(index, view.counting(stack, view.count(stack) + view.count(more)));
				return;
			}
		}
		stacks.add(more);
	}
}
