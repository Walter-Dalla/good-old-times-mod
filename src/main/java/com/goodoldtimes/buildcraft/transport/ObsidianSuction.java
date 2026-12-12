package com.goodoldtimes.buildcraft.transport;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Predicate;

/**
 * The pure part of the obsidian pipe, free of any game class: which face sucks, the box it
 * sucks from at each distance, what a catch costs in MJ and how much of a stack it takes, and
 * the memory of the items the pipe dropped. The store is
 * {@code PipeKind.OBSIDIAN_TRANSPORT_PIPE.newBuffer()}.
 *
 * <p>A work tries the boxes at distance 1, 2, 3 and 4 in turn and stops at the first catch;
 * with no catch it uses 1 MJ ({@link #idle}). A sucked item enters the pipe at its centre, by
 * the open face.
 */
public final class ObsidianSuction {
	/** The farthest box. */
	public static final int MAX_DISTANCE = 4;
	/** How many dropped items the pipe remembers and will not take back. */
	public static final int MEMORY = 32;

	private ObsidianSuction() {
	}

	/**
	 * The face that sucks: the one opposite the pipe's only connection; null when the pipe has
	 * no connection or more than one.
	 */
	public static MjSide openFace(Predicate<MjSide> connected) {
		MjSide only = null;
		for (MjSide side : MjSide.values()) {
			if (connected.test(side)) {
				if (only != null) {
					return null;
				}
				only = side;
			}
		}
		return only == null ? null : only.opposite();
	}

	/**
	 * The box sucked at {@code distance} in front of {@code open}, in blocks from the pipe's
	 * lowest corner: one block deep, starting {@code distance} blocks out, and reaching
	 * {@code distance} blocks to each side.
	 */
	public static Box box(MjSide open, int distance) {
		int near = distance;
		int far = distance + 1;
		int sideMin = -distance;
		int sideMax = distance + 1;
		return switch (open) {
			case EAST -> new Box(near, sideMin, sideMin, far, sideMax, sideMax);
			case WEST -> new Box(1 - far, sideMin, sideMin, 1 - near, sideMax, sideMax);
			case UP -> new Box(sideMin, near, sideMin, sideMax, far, sideMax);
			case DOWN -> new Box(sideMin, 1 - far, sideMin, sideMax, 1 - near, sideMax);
			case SOUTH -> new Box(sideMin, sideMin, near, sideMax, sideMax, far);
			case NORTH -> new Box(sideMin, sideMin, 1 - far, sideMax, sideMax, 1 - near);
		};
	}

	/**
	 * Whether the pipe can catch something at {@code distance}: the store must hold at least the
	 * distance in MJ (at least 1); an entity touching the pipe (distance 0) is always caught.
	 */
	public static boolean canSuck(MjBuffer store, int distance) {
		return store.use(1, distance, false) >= distance;
	}

	/**
	 * Catches an item stack of {@code count} at {@code distance}: each item costs the distance in
	 * MJ. When the store does not pay for the whole stack, it pays all it holds and takes as many
	 * whole items as that pays (the fraction is used too). At distance 0 the stack is free.
	 *
	 * @return the items taken, 0 when the pipe cannot catch at that distance
	 */
	public static int suck(MjBuffer store, int count, int distance) {
		if (!canSuck(store, distance)) {
			return 0;
		}
		float used = store.use(distance, count * distance, true);
		if (distance != 0 && used / distance != count) {
			return (int) (used / distance);
		}
		return count;
	}

	/**
	 * Catches an arrow at {@code distance}: one arrow item for the distance in MJ.
	 *
	 * @return whether it was caught
	 */
	public static boolean suckArrow(MjBuffer store, int distance) {
		if (!canSuck(store, distance)) {
			return false;
		}
		store.use(distance, distance, true);
		return true;
	}

	/** A work that caught nothing at any distance uses 1 MJ. */
	public static void idle(MjBuffer store) {
		store.use(1, 1, true);
	}

	/**
	 * The speed of a sucked item stack as it enters the pipe: half the speed it flew at, less
	 * 0.05, never below normal. An arrow enters at normal speed.
	 */
	public static float entrySpeed(double velocityX, double velocityY, double velocityZ) {
		double speed = Math.sqrt(velocityX * velocityX + velocityY * velocityY + velocityZ * velocityZ);
		speed = speed / 2.0 - 0.05;
		// Compared in double, as the normal speed written out, then narrowed.
		if (speed < 0.01) {
			speed = 0.01;
		}
		return (float) speed;
	}

	/** A box in blocks from the pipe's lowest corner. */
	public record Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
	}

	/**
	 * The last {@link #MEMORY} items the pipe dropped (by any id the caller gives them); a new
	 * one pushes the oldest out.
	 */
	public static final class Memory<K> {
		private final Deque<K> dropped = new ArrayDeque<>();

		public void remember(K id) {
			dropped.addLast(id);
			if (dropped.size() > MEMORY) {
				dropped.removeFirst();
			}
		}

		public boolean remembers(K id) {
			return dropped.contains(id);
		}
	}
}
