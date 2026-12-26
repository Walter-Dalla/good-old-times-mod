package com.goodoldtimes.redpower.machine;

/** Where a machine's output goes: a tube, an inventory or the open air, in this order. */
public final class MachineOutput {
	/** Blocks a tick. */
	private static final double THROW_SPEED = 0.3;
	private static final int PICKUP_DELAY = 10;

	private MachineOutput() {
	}

	/**
	 * Sends a stack out by a face of the machine.
	 *
	 * @param side   the output face, 0-5
	 * @param colour 0 for none, 1-16 for painted
	 * @return what is left: an empty stack when it was sent; otherwise it was refused, and what is left waits in the machine
	 */
	public static <P, S> S send(MachineWorld<P, S> world, P cell, int side, S stack, int colour) {
		S left = stack;
		if (world.isEmpty(left)) {
			return left;
		}
		left = world.enterTube(cell, side, left, colour);
		if (world.isEmpty(left)) {
			return left;
		}
		left = world.insert(cell, side, left);
		if (world.isEmpty(left) || world.holdsItems(cell, side) || world.isSolid(cell, side)) {
			return left;
		}
		world.throwOut(cell, side, left, THROW_SPEED, PICKUP_DELAY);
		return world.nothing();
	}
}
