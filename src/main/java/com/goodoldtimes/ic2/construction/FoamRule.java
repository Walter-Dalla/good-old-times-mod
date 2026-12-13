package com.goodoldtimes.ic2.construction;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

/**
 * Where a spray of IndustrialCraft 2's construction foam goes, with no game class. The six
 * directions are numbered as the game's faces: 0 down, 1 up, 2 north (z - 1), 3 south (z + 1),
 * 4 west (x - 1), 5 east (x + 1). Spec: {@code docs/modpack/industrialcraft-2-espuma.md}.
 */
public final class FoamRule {
	/** Positions one spray takes at most. */
	public static final int SPRAY_MASS = 13;
	/** Random swaps that shuffle the order a position's neighbours are queued in. */
	static final int SHUFFLE_SWAPS = 16;

	private static final int[][] OFFSETS = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};

	private FoamRule() {
	}

	/**
	 * The directions the foam may spread to, from where the player looks: the horizontal side the
	 * player stands on is closed while the pitch is between -65 and 65 (yaw bands 300..60 north,
	 * 30..150 east, 120..240 south, 210..330 west; two bands overlap on the diagonals), up is closed
	 * from pitch 40 down and down from pitch -40 up. The yaw is taken as {@code yaw % 360}, which
	 * keeps the sign: a negative yaw falls in no band and closes no horizontal side.
	 */
	public static boolean[] directions(float yaw, float pitch) {
		float turn = yaw % 360.0F;
		boolean[] open = {true, true, true, true, true, true};
		if (pitch >= -65.0F && pitch <= 65.0F) {
			if (turn >= 300.0F && turn <= 360.0F || turn >= 0.0F && turn <= 60.0F) {
				open[2] = false;
			}
			if (turn >= 30.0F && turn <= 150.0F) {
				open[5] = false;
			}
			if (turn >= 120.0F && turn <= 240.0F) {
				open[3] = false;
			}
			if (turn >= 210.0F && turn <= 330.0F) {
				open[4] = false;
			}
		}
		if (pitch <= -40.0F) {
			open[0] = false;
		}
		if (pitch >= 40.0F) {
			open[1] = false;
		}
		return open;
	}

	/**
	 * The positions one spray fills, in the order taken. Breadth first from the start: each queued
	 * position that {@code fits} is taken and its six neighbours are queued (each position once) in
	 * an order shuffled by {@link #SHUFFLE_SWAPS} random swaps, only the open {@code directions}
	 * unless {@code onScaffold}; it stops after {@link #SPRAY_MASS} positions or when the queue
	 * runs out. A position that does not fit is skipped and spreads nothing.
	 */
	public static List<int[]> spread(int x, int y, int z, boolean[] directions, boolean onScaffold, Predicate<int[]> fits, Random random) {
		List<int[]> queue = new ArrayList<>();
		List<int[]> taken = new ArrayList<>();
		queue.add(new int[] {x, y, z});
		for (int i = 0; i < queue.size() && taken.size() < SPRAY_MASS; i++) {
			int[] position = queue.get(i);
			if (!fits.test(position)) {
				continue;
			}
			taken.add(position);
			for (int direction : shuffledDirections(random)) {
				if (onScaffold || directions[direction]) {
					int[] offset = OFFSETS[direction];
					addOnce(queue, new int[] {position[0] + offset[0], position[1] + offset[1], position[2] + offset[2]});
				}
			}
		}
		return taken;
	}

	/** The six directions after {@link #SHUFFLE_SWAPS} swaps of two random places (a place may swap with itself). */
	static int[] shuffledDirections(Random random) {
		int[] order = {0, 1, 2, 3, 4, 5};
		for (int i = 0; i < SHUFFLE_SWAPS; i++) {
			int first = random.nextInt(6);
			int second = random.nextInt(6);
			int kept = order[first];
			order[first] = order[second];
			order[second] = kept;
		}
		return order;
	}

	private static void addOnce(List<int[]> queue, int[] position) {
		for (int[] queued : queue) {
			if (queued[0] == position[0] && queued[1] == position[1] && queued[2] == position[2]) {
				return;
			}
		}
		queue.add(position);
	}
}
