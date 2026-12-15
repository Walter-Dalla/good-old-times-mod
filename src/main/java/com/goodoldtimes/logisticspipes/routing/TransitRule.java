package com.goodoldtimes.logisticspipes.routing;

import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.IntUnaryOperator;
import org.jspecify.annotations.Nullable;

/** How an item moves through a logistics pipe: its speed, its wait without a route, the face it is delivered to. */
public final class TransitRule {
	/** Blocks per tick of an item at normal speed. */
	public static final float NORMAL_SPEED = 0.01F;
	/** How long a stack without a route waits in the pipe before it tries again. */
	public static final int BUFFER_TICKS = 40;
	private static final float DROP_SPEED_CAP = NORMAL_SPEED * 5.0F;

	private TransitRule() {
	}

	/** The speed of an item in a logistics pipe: the least of its mode, or its own when it is faster. */
	public static float speed(float current, TransportMode mode) {
		return Math.max(current, NORMAL_SPEED * mode.boost());
	}

	/** The speed an item is dropped at, capped so that it does not fly away. */
	public static float dropSpeed(float speed) {
		return Math.min(speed, DROP_SPEED_CAP);
	}

	/**
	 * The face an item is handed out by in the pipe it was sent to.
	 *
	 * @param inventories the connected faces with something that is not a pipe
	 * @param otherArms   the other connected faces that lead to no logistics pipe
	 * @param random      given a bound, a number from 0 to the bound, exclusive
	 * @return null when there is no such face: the item drops
	 */
	public static @Nullable MjSide arrivalFace(List<MjSide> inventories, List<MjSide> otherArms,
			IntUnaryOperator random) {
		List<MjSide> faces = inventories.isEmpty() ? otherArms : inventories;
		return faces.isEmpty() ? null : faces.get(random.applyAsInt(faces.size()));
	}

	/**
	 * The stacks waiting in a pipe because they had no route.
	 *
	 * @param <T> the stack
	 */
	public static final class Buffer<T> {
		private final List<Waiting<T>> waiting = new ArrayList<>();

		/** A stack starts its wait. */
		public void add(T stack) {
			waiting.add(new Waiting<>(stack));
		}

		/** Puts back a saved stack; how long it had waited is not saved, so it waits in full again. */
		public void load(T stack) {
			add(stack);
		}

		/**
		 * One tick, run after the pipe has moved its items: a stack added in a tick also counts that
		 * tick, and is released {@link #BUFFER_TICKS} ticks later.
		 *
		 * @return the stacks whose wait ended, in the order they came; they are no longer in the buffer
		 */
		public List<T> tick() {
			List<T> released = new ArrayList<>();
			for (Iterator<Waiting<T>> all = waiting.iterator(); all.hasNext();) {
				Waiting<T> next = all.next();
				if (next.ticksLeft > 0) {
					next.ticksLeft--;
				} else {
					released.add(next.stack);
					all.remove();
				}
			}
			return released;
		}

		/** The stacks still waiting, in the order they came. */
		public List<T> contents() {
			return waiting.stream().map(entry -> entry.stack).toList();
		}
	}

	private static final class Waiting<T> {
		private final T stack;
		private int ticksLeft = BUFFER_TICKS;

		private Waiting(T stack) {
			this.stack = stack;
		}
	}
}
