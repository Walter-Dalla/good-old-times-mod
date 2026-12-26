package com.goodoldtimes.redpower.machine;

/**
 * What an output asks about the cell in front of a machine. Every question names the machine's own
 * cell and the face of it, 0-5, that the stack leaves by; the face of the cell in front is
 * {@code side ^ 1}. Never loads a chunk.
 *
 * @param <P> a cell
 * @param <S> a stack
 */
public interface MachineWorld<P, S> {
	boolean isEmpty(S stack);

	/** An empty stack. */
	S nothing();

	/**
	 * Offers the stack to a tube in front that has a route for it; no tube, or no route, takes nothing.
	 *
	 * @param colour 0 for none, 1-16 for painted
	 * @return what the tube did not take, an empty stack when it took all
	 */
	S enterTube(P cell, int side, S stack, int colour);

	/**
	 * Puts what fits into an inventory in front; no inventory takes nothing. Whether two stacks may
	 * merge is decided here: one with data never merges into one without it.
	 *
	 * @return what did not fit, an empty stack when all did
	 */
	S insert(P cell, int side, S stack);

	/** Whether what is in front is a tube, a machine or an inventory, even one that takes nothing by this face. */
	boolean holdsItems(P cell, int side);

	/** Whether the face in front is solid. A cell that is not loaded is: the stack stays, and is not thrown there. */
	boolean isSolid(P cell, int side);

	/** Drops the stack in the middle of the cell in front, moving away from the machine at {@code speed} blocks a tick. */
	void throwOut(P cell, int side, S stack, double speed, int pickupDelay);
}
