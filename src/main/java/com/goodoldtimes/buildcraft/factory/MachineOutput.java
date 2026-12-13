package com.goodoldtimes.buildcraft.factory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.function.ToIntFunction;

/**
 * Where a stack a mining machine took out of the ground goes, free of any game class: first into
 * the inventories around the machine, a random one at a time, while one of them still takes some;
 * what is left, whole, into one item pipe around it picked at random; with neither, thrown out of
 * the machine.
 *
 * <p>The original went on from the inventory it had just filled, looking at that inventory's
 * neighbours; here every further try starts again from the machine's own six faces.
 *
 * @param <S> the stack, opaque to the rule but for its count
 */
public final class MachineOutput<S> {
	/** The faces of a block. */
	public static final int SIDES = 6;

	/**
	 * The world around the machine, as the rule sees it. A side is a face of the machine,
	 * {@code 0 … }{@link #SIDES}{@code  - 1}.
	 */
	public interface Site<S> {
		/** Whether the neighbour on {@code side} is an inventory with room for at least one item of {@code stack}. */
		boolean inventoryAccepts(int side, S stack);

		/**
		 * Puts what fits of {@code stack} into the inventory on {@code side}.
		 *
		 * @return what did not fit
		 */
		S insertIntoInventory(int side, S stack);

		/** Whether the neighbour on {@code side} is an item pipe that takes {@code stack}. */
		boolean pipeAccepts(int side, S stack);

		/** Sends the whole of {@code stack} into the pipe on {@code side}. */
		void sendIntoPipe(int side, S stack);

		/** Throws {@code stack} out of the machine as an item in the world. */
		void toss(S stack);
	}

	private final ToIntFunction<S> count;
	private final IntUnaryOperator random;

	/**
	 * @param count  the number of items in a stack
	 * @param random given {@code n > 0}, a random index {@code 0 … n - 1}
	 */
	public MachineOutput(ToIntFunction<S> count, IntUnaryOperator random) {
		this.count = count;
		this.random = random;
	}

	/** Sends {@code stack} out of the machine through {@code site}. An empty stack goes nowhere. */
	public void deliver(Site<S> site, S stack) {
		S rest = intoInventories(site, stack);
		if (count.applyAsInt(rest) <= 0) {
			return;
		}
		List<Integer> pipes = new ArrayList<>();
		for (int side = 0; side < SIDES; side++) {
			if (site.pipeAccepts(side, rest)) {
				pipes.add(side);
			}
		}
		if (pipes.isEmpty()) {
			site.toss(rest);
		} else {
			site.sendIntoPipe(pipes.get(random.applyAsInt(pipes.size())), rest);
		}
	}

	/**
	 * Fills random inventories with room until the stack is gone or none takes any more. An
	 * inventory that said it had room but took nothing is not asked again.
	 *
	 * @return what is left
	 */
	private S intoInventories(Site<S> site, S stack) {
		S rest = stack;
		boolean[] refused = new boolean[SIDES];
		while (count.applyAsInt(rest) > 0) {
			List<Integer> inventories = new ArrayList<>();
			for (int side = 0; side < SIDES; side++) {
				if (!refused[side] && site.inventoryAccepts(side, rest)) {
					inventories.add(side);
				}
			}
			if (inventories.isEmpty()) {
				break;
			}
			int side = inventories.get(random.applyAsInt(inventories.size()));
			int before = count.applyAsInt(rest);
			rest = site.insertIntoInventory(side, rest);
			if (count.applyAsInt(rest) >= before) {
				refused[side] = true;
			}
		}
		return rest;
	}
}
