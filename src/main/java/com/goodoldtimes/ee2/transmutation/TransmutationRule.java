package com.goodoldtimes.ee2.transmutation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.goodoldtimes.ee2.EmcTable;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Lock;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Piece;

/** The rules of the transmutation tablet: what its slots take, what the player learns and the energy it holds. */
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

	/** Frees the lock of a tablet without energy, then reads its inputs. */
	public Reading update(TransmutationGrid grid) {
		if (energy(grid) == 0) {
			grid.setLock(Lock.NONE);
		}
		return readInputs(grid);
	}

	/** Slot by slot, in order: learns, sets the lock, fills the stars with latent energy and rejects what does not belong. */
	Reading readInputs(TransmutationGrid grid) {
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
}
