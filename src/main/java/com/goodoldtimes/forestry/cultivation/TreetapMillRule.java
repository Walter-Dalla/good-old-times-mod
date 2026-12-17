package com.goodoldtimes.forestry.cultivation;

import java.util.Set;

/**
 * The treetap mill, with no game class: each firing empties one rubber wood around it and throws its
 * resin on the ground. Cells are offsets from the mill.
 */
public final class TreetapMillRule {
	/** The part of a turn one update makes. */
	public static final float SPEED = 0.025F;
	/** One firing gives 1 to this many resin. */
	public static final int MAX_RESIN = 3;

	private static final int SIZE_XZ = 21;
	private static final int SIZE_Y = 13;
	private static final int OFFSET_XZ = -10;
	private static final int OFFSET_Y = -2;
	/** Every state of the wood but the one with no resin. */
	private static final Set<String> TAPPABLE = Set.of("natural", "wet", "dry");

	/** The mill around the rule: its turn, the world and the draw. */
	public interface Host {
		/** The charge of the mill; 0 at rest. */
		int charge();

		/** Starts the mill. */
		void arm(float speed);

		/** The name of the resin state of the rubber wood in the cell, or null when it is another block. */
		String resinAt(int dx, int dy, int dz);

		/** Leaves the rubber wood in the cell with no resin. */
		void empty(int dx, int dy, int dz);

		/** Throws this many sticky resin, one by one, on the cell. */
		void throwResin(int dx, int dy, int dz, int count);

		/** A draw in {@code [0, bound)}. */
		int nextInt(int bound);
	}

	private final Host host;
	private final AreaCursor cursor = new AreaCursor(SIZE_XZ, SIZE_Y, SIZE_XZ);

	public TreetapMillRule(Host host) {
		this.host = host;
	}

	/**
	 * One work step: a mill at rest is armed.
	 *
	 * @return whether it uses its energy: only when it was at rest
	 */
	public boolean work() {
		if (host.charge() != 0) {
			return false;
		}
		host.arm(SPEED);
		return true;
	}

	/**
	 * The firing: goes on with the walk until it empties a rubber wood or the area ends. Only the end
	 * of the area takes the walk back to its start.
	 */
	public void fire() {
		while (!cursor.finished()) {
			cursor.advance();
			if (tap(cursor.x() + OFFSET_XZ, cursor.y() + OFFSET_Y, cursor.z() + OFFSET_XZ)) {
				break;
			}
		}
		if (cursor.finished()) {
			cursor.reset();
		}
	}

	private boolean tap(int dx, int dy, int dz) {
		String resin = host.resinAt(dx, dy, dz);
		if (resin == null || !TAPPABLE.contains(resin)) {
			return false;
		}
		host.empty(dx, dy, dz);
		host.throwResin(dx + 1, dy, dz, 1 + host.nextInt(MAX_RESIN));
		return true;
	}

	public AreaCursor.Saved save() {
		return cursor.save();
	}

	/** For loading: the walk goes on where it stopped. */
	public void load(AreaCursor.Saved saved) {
		cursor.load(saved.x(), saved.y(), saved.z(), saved.finished());
	}
}
