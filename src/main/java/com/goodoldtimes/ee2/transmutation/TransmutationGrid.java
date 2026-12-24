package com.goodoldtimes.ee2.transmutation;

import java.util.HashSet;
import java.util.Set;

/**
 * What one player has on the transmutation tablet, as {@link TransmutationRule} reads and changes it. The 26
 * slots: 0 to 7 inputs, 8 target, 9 burn (holds nothing), 10 to 25 results. Nothing of the game is used here.
 */
public final class TransmutationGrid {
	public static final int INPUTS = 8;
	public static final int TARGET = 8;
	public static final int BURN = 9;
	public static final int FIRST_RESULT = 10;
	public static final int SLOTS = 26;

	/** The kind of item the tablet works with until its energy runs out. */
	public enum Lock {
		NONE, FUEL, MATTER
	}

	/**
	 * A stack put on the tablet. {@code value} is the EMC of one item (of a Klein star, as an object, not of
	 * what it holds); {@code star}: its id is a Klein star's, empty or not, with {@code points} of its {@code capacity}.
	 */
	public record Piece(String id, int count, int damage, int value, boolean fuel, boolean star, long points, long capacity, boolean tome) {
	}

	/** One item the tablet offers for {@code value}. {@code damage} is 0 unless it shows a worn target. */
	public record Result(String id, int damage, int value) {
	}

	private final Piece[] inputs = new Piece[INPUTS];
	private final Result[] results = new Result[SLOTS - FIRST_RESULT];
	private final Set<String> known = new HashSet<>();
	private Piece target;
	private long latent;
	private Lock lock = Lock.NONE;
	private boolean tomeRead;

	/** The piece in input {@code slot}, 0 to 7; null = empty. */
	public Piece input(int slot) {
		return inputs[slot];
	}

	public void setInput(int slot, Piece piece) {
		inputs[slot] = piece;
	}

	/** The piece in slot 8; null = empty. */
	public Piece target() {
		return target;
	}

	public void setTarget(Piece piece) {
		target = piece;
	}

	/** The result shown in {@code slot}, 10 to 25; null = empty. */
	public Result result(int slot) {
		return results[slot - FIRST_RESULT];
	}

	public void setResult(int slot, Result result) {
		results[slot - FIRST_RESULT] = result;
	}

	/** Energy that belongs to no item on the tablet; it stays with the player between sessions. */
	public long latent() {
		return latent;
	}

	public void setLatent(long latent) {
		this.latent = latent;
	}

	public Lock lock() {
		return lock;
	}

	public void setLock(Lock lock) {
		this.lock = lock;
	}

	/** The ids learned one by one, without what the tome teaches. */
	public Set<String> known() {
		return Set.copyOf(known);
	}

	public boolean knows(String id) {
		return tomeRead || known.contains(id);
	}

	/** Learns an id, whatever the damage of the item; returns whether it was new. An id is never forgotten. */
	public boolean learn(String id) {
		boolean isNew = !knows(id);
		known.add(id);
		return isNew;
	}

	/** With the tome read, every id is known. */
	public boolean tomeRead() {
		return tomeRead;
	}

	public void setTomeRead(boolean tomeRead) {
		this.tomeRead = tomeRead;
	}
}
