package com.goodoldtimes.ee2.transmutation;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import com.goodoldtimes.ee2.EmcTable;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Lock;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Piece;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Result;

/**
 * The rules of the transmutation tablet: what its slots take, what the player learns, the energy it holds, the
 * results it offers and what taking one costs. After any change to the grid, {@link #update} brings the rest up
 * to date; also when the tablet opens, since the lock of a saved grid may be out of date.
 */
public final class TransmutationRule {
	private final EmcTable table;
	private final Predicate<String> fuel;

	/** A piece taken off the grid, to be thrown back to the player. */
	public record Rejected(int slot, Piece piece) {
	}

	/** {@code learned}: something new was learned. {@code rejected}: the pieces that left the inputs. */
	public record Reading(boolean learned, List<Rejected> rejected) {
	}

	/** {@code fuel} tells whether an id of the table is of the fuel kind. */
	public TransmutationRule(EmcTable table, Predicate<String> fuel) {
		this.table = table;
		this.fuel = fuel;
	}

	/** The energy shown and spent: the inputs' plus the latent one. Of a stack only one item counts, and of a star its points. */
	public long energy(TransmutationGrid grid) {
		long energy = grid.latent();
		for (int slot = 0; slot < TransmutationGrid.INPUTS; slot++) {
			Piece piece = grid.input(slot);
			if (piece != null) {
				energy += piece.star() ? piece.points() : piece.value();
			}
		}
		return energy;
	}

	/** Frees the lock of a tablet without energy, reads its inputs and fills the results. */
	public Reading update(TransmutationGrid grid) {
		if (energy(grid) == 0) {
			grid.setLock(Lock.NONE);
		}
		Reading reading = readInputs(grid);
		showResults(grid);
		return reading;
	}

	/** Slot by slot, in order: learns, sets the lock, fills the stars with latent energy and rejects what does not belong. */
	private Reading readInputs(TransmutationGrid grid) {
		boolean learned = false;
		List<Rejected> rejected = new ArrayList<>();
		for (int slot = 0; slot < TransmutationGrid.INPUTS; slot++) {
			Piece piece = grid.input(slot);
			if (piece == null) {
				continue;
			}
			if (piece.value() > 0) {
				learned |= grid.learn(piece.id());
			}
			if (piece.star()) {
				grid.setInput(slot, fill(grid, piece));
				continue;
			}
			// The tome is worth nothing, so it leaves here unread: only the burn slot teaches it.
			if (piece.value() > 0) {
				lockTo(grid, piece);
			}
			if (piece.value() == 0 || !fits(grid, piece.fuel())) {
				grid.setInput(slot, null);
				rejected.add(new Rejected(slot, piece));
			}
		}
		return new Reading(learned, List.copyOf(rejected));
	}

	private Piece fill(TransmutationGrid grid, Piece star) {
		long poured = Math.min(star.capacity() - star.points(), grid.latent());
		if (poured <= 0) {
			return star;
		}
		grid.setLatent(grid.latent() - poured);
		return withPoints(star, star.points() + poured);
	}

	private Piece withPoints(Piece star, long points) {
		int value = EmcTable.klein(table.base(star.id()), points, star.capacity());
		return new Piece(star.id(), star.count(), star.damage(), value, star.fuel(), true, points, star.capacity(), star.tome());
	}

	private static void lockTo(TransmutationGrid grid, Piece piece) {
		if (grid.lock() == Lock.NONE) {
			grid.setLock(piece.fuel() ? Lock.FUEL : Lock.MATTER);
		}
	}

	private static boolean fits(TransmutationGrid grid, boolean fuel) {
		return switch (grid.lock()) {
			case NONE -> true;
			case FUEL -> fuel;
			case MATTER -> !fuel;
		};
	}

	/** Whether an input or the target slot takes the piece. */
	public boolean accepts(TransmutationGrid grid, Piece piece) {
		return piece.star() || acceptsToBurn(grid, piece);
	}

	/** Whether the burn slot takes the piece. The tome is always taken, a star never. */
	public boolean acceptsToBurn(TransmutationGrid grid, Piece piece) {
		return !piece.star() && (piece.tome() || piece.value() > 0 && fits(grid, piece.fuel()));
	}

	/**
	 * Turns a whole stack into latent energy; a tome teaches every id instead. Returns whether something new
	 * was learned. A piece the burn slot does not take is an {@link IllegalArgumentException}: ask first.
	 */
	public boolean burn(TransmutationGrid grid, Piece piece) {
		if (!acceptsToBurn(grid, piece)) {
			throw new IllegalArgumentException("the burn slot does not take " + piece);
		}
		lockTo(grid, piece);
		boolean learned = grid.learn(piece.id());
		if (piece.tome()) {
			grid.setTomeRead(true);
		}
		grid.setLatent(grid.latent() + (long) piece.value() * piece.count());
		return learned;
	}

	/**
	 * One loop over the results, as in the original: the order the player sees depends on it. A slot is emptied
	 * and filled again before the next one is looked at, so what a later slot still shows cannot enter this one.
	 */
	private void showResults(TransmutationGrid grid) {
		long energy = energy(grid);
		Piece target = grid.target();
		int limit = target == null ? Integer.MAX_VALUE : target.value();
		for (int slot = TransmutationGrid.FIRST_RESULT; slot < TransmutationGrid.SLOTS; slot++) {
			Result shown = grid.result(slot);
			if (shown != null && (energy < shown.value() || shown.value() > limit || !fits(grid, fuel.test(shown.id()))
					|| isShown(grid, shown, slot))) {
				grid.setResult(slot, null);
			}
			if (slot == TransmutationGrid.FIRST_RESULT && target != null && target.value() > 0 && energy >= target.value()
					&& fits(grid, target.fuel())) {
				// Known or not. A star is offered without its points, at the price of the one in the target slot.
				grid.setResult(slot, new Result(target.id(), target.star() ? 0 : target.damage(), target.value()));
			}
			fillWithTheBest(grid, slot, Math.min(energy, limit));
		}
	}

	/** Walks the table in the original's order; only a higher value takes the place, so of two equal ones the first stays. */
	private void fillWithTheBest(TransmutationGrid grid, int slot, long limit) {
		Result shown = grid.result(slot);
		int best = shown == null ? 0 : shown.value();
		for (EmcTable.Entry entry : table.listed()) {
			if (entry.emc() <= best || entry.emc() > limit || !grid.knows(entry.id()) || !fits(grid, fuel.test(entry.id()))) {
				continue;
			}
			Result candidate = new Result(entry.id(), 0, entry.emc());
			if (!isShown(grid, candidate, slot)) {
				grid.setResult(slot, candidate);
				best = entry.emc();
			}
		}
	}

	/** Whether a slot other than {@code but} shows the same result. */
	private static boolean isShown(TransmutationGrid grid, Result result, int but) {
		for (int slot = TransmutationGrid.FIRST_RESULT; slot < TransmutationGrid.SLOTS; slot++) {
			if (slot != but && result.equals(grid.result(slot))) {
				return true;
			}
		}
		return false;
	}

	/** Whether the result in {@code slot} can be paid for; false for an empty slot. */
	public boolean canTake(TransmutationGrid grid, int slot) {
		Result result = grid.result(slot);
		return result != null && energy(grid) >= result.value();
	}

	/**
	 * Pays for one item of the result in {@code slot}: every input that is not a star loses one item, what is
	 * over stays as latent energy, and the stars cover what is missing. Then the inputs are read again. Empty =
	 * refused, with nothing changed. The results are only brought up to date by the next {@link #update}.
	 */
	public Optional<Reading> take(TransmutationGrid grid, int slot) {
		if (!canTake(grid, slot)) {
			return Optional.empty();
		}
		long balance = grid.latent() - grid.result(slot).value();
		for (int input = 0; input < TransmutationGrid.INPUTS; input++) {
			Piece piece = grid.input(input);
			if (piece != null && !piece.star()) {
				balance += piece.value();
				grid.setInput(input, withoutOne(piece));
			}
		}
		for (int input = 0; input < TransmutationGrid.INPUTS && balance < 0; input++) {
			Piece piece = grid.input(input);
			if (piece != null && piece.star()) {
				long given = Math.min(piece.points(), -balance);
				balance += given;
				grid.setInput(input, withPoints(piece, piece.points() - given));
			}
		}
		grid.setLatent(balance);
		return Optional.of(readInputs(grid));
	}

	private static Piece withoutOne(Piece piece) {
		return piece.count() <= 1 ? null
				: new Piece(piece.id(), piece.count() - 1, piece.damage(), piece.value(), piece.fuel(), false, 0, 0, piece.tome());
	}
}
