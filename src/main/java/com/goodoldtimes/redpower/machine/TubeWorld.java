package com.goodoldtimes.redpower.machine;

/**
 * The world as {@link TubeRouter} and {@link TubeFlow} see it: single facts about one cell, no Minecraft class. It never
 * says which sides are joined and never chooses between the port and the inventory of a cell that is both: the rule does.
 * A cell that is not loaded has neither.
 *
 * @param <P> a position, with equals and hashCode
 * @param <S> a stack that can shrink
 */
public interface TubeWorld<P, S> {
	/** The cell beside this one; sides 0-5 = down, up, north, south, west, east. */
	P beyond(P cell, int side);

	/**
	 * What is at a cell now, for the questions that a search asks of it one after the other while nothing changes. A world in
	 * which finding a cell is dear finds it once here. It is not to be kept: the next look at the same cell is another.
	 */
	default Look<S> look(P cell) {
		return new Look<>() {
			@Override
			public int sides() {
				return TubeWorld.this.sides(cell);
			}

			@Override
			public int tubeClass() {
				return TubeWorld.this.tubeClass(cell);
			}

			@Override
			public boolean routes() {
				return TubeWorld.this.routes(cell);
			}

			@Override
			public boolean canEnter(int side, int mode, TubeItem<S> item) {
				return TubeWorld.this.canEnter(cell, side, mode, item);
			}

			@Override
			public int weight(int side, int mode) {
				return TubeWorld.this.weight(cell, side, mode);
			}

			@Override
			public boolean showsSlot(int side) {
				return TubeWorld.this.showsSlot(cell, side);
			}

			@Override
			public boolean hasRoom(int side, S stack) {
				return TubeWorld.this.hasRoom(cell, side, stack);
			}
		};
	}

	/** The questions of {@link TubeWorld} with the same names, about the cell that was looked at. */
	interface Look<S> {
		int sides();

		int tubeClass();

		boolean routes();

		boolean canEnter(int side, int mode, TubeItem<S> item);

		int weight(int side, int mode);

		boolean showsSlot(int side);

		boolean hasRoom(int side, S stack);
	}

	// ---- the port at a cell: a tube or a machine ----

	/** The faces it leaves open, as a mask; 0 where there is no port. */
	int sides(P cell);

	/** Its class, for {@link TubeRouter#compatible}; not asked where {@link #sides} is 0. */
	int tubeClass(P cell);

	/** Whether it is a tube: a search goes on through it, and it takes with no test what another tube hands it. */
	boolean routes(P cell);

	/**
	 * Whether it would take the item; false where there is no port.
	 *
	 * @param side the face of this cell by which the item comes in
	 * @param mode the mode of the search, which may not be the item's
	 */
	boolean canEnter(P cell, int side, int mode, TubeItem<S> item);

	/** Gives it the item. False when it does not take it, also where there is no port; the stack may have shrunk. */
	boolean enter(P cell, int side, int mode, TubeItem<S> item);

	/** What a search in this mode pays to come in by this face. */
	int weight(P cell, int side, int mode);

	// ---- the inventory at a cell ----

	/** Whether there is an inventory, with at least one slot for this face; an inventory that knows no faces has. */
	boolean showsSlot(P cell, int side);

	/** Whether an inventory there takes at least one item of the stack through this face now; changes nothing. */
	boolean hasRoom(P cell, int side, S stack);

	/** Puts into the inventory what fits; the stack shrinks. True when nothing is left; false where there is no inventory. */
	boolean fill(P cell, int side, S stack);

	// ---- what the flow does to the world ----

	/** Adds the item to the {@link TubeFlow} of the tube at a cell, with no test. */
	void hand(P cell, TubeItem<S> item);

	/**
	 * Drops the stack at the middle of the cell above this one, moving straight up at 0.3 blocks a tick; nobody picks it up
	 * for 10 ticks.
	 */
	void throwUp(P cell, S stack);
}
