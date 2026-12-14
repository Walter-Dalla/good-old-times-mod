package com.goodoldtimes.buildcraft.silicon;

import java.util.List;
import java.util.function.IntUnaryOperator;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;

/**
 * The laser of BuildCraft Silicon 3.1.5 ({@code docs/modpack/buildcraft-silicio.md}), free of any
 * game class: an MJ store that never loses energy and has no work of its own, a periodic search for
 * an assembly table with a current recipe in the half-cube in front of it, and up to
 * {@link #MAX_POWER} MJ a tick handed to the table it aims at. The world and its random are passed
 * in on each tick.
 *
 * @param <T> how the world names a table (its position, in the game)
 */
public final class LaserRule<T> {
	public static final int MIN_RECEIVED = 25;
	public static final int MAX_RECEIVED = 25;
	public static final int MIN_ACTIVATION = 25;
	public static final int CAPACITY = 1000;
	/** The most MJ handed to the table in one tick. */
	public static final float MAX_POWER = 4.0F;
	/** What the laser asks power pipes for. */
	public static final int REQUEST = 25;
	/** Holding at least this much with no target, the laser asks pipes for nothing. */
	public static final int FULL = 200;
	/** Blocks the search reaches on each side of the laser. */
	public static final int REACH = 5;
	/** World ticks, counted from the tracker's mark (0 at first), before the first search. */
	public static final int FIRST_SEARCH_DELAY = 200;
	/** The ticks between two later searches: this plus a draw below {@link #SEARCH_SPREAD}. */
	public static final int SEARCH_DELAY = 190;
	public static final int SEARCH_SPREAD = 20;
	/** World ticks before the beam's end first moves. */
	public static final int FIRST_BEAM_DELAY = 10;
	/** The ticks between two later moves of the beam's end: this plus a draw below {@link #BEAM_SPREAD}. */
	public static final int BEAM_DELAY = 5;
	public static final int BEAM_SPREAD = 10;

	/** What the laser sees and touches around it. */
	public interface Surroundings<T> {
		/** The tables in the search volume that have a current recipe, in a fixed order. */
		List<T> tablesWithRecipe();

		/** Whether {@code table} is still there and has a current recipe. */
		boolean hasRecipe(T table);

		/** Moves the beam's end to a fresh spot on {@code table}. */
		void pointBeam(T table);

		/** Hands {@code mj} to {@code table}. */
		void give(T table, float mj);
	}

	/** A box of block positions, both corners included. */
	public record Volume(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
	}

	private final MjBuffer store = new MjBuffer(MIN_RECEIVED, MAX_RECEIVED, MIN_ACTIVATION, CAPACITY, 0, 1);
	private final Tracker search = new Tracker();
	private final Tracker beam = new Tracker();
	private int searchDelay = FIRST_SEARCH_DELAY;
	private int beamDelay = FIRST_BEAM_DELAY;
	private @Nullable T target;
	private float power;

	/**
	 * The search volume of a laser at {@code x, y, z} pointing along the step {@code stepX, stepY,
	 * stepZ} (one of them 1 or -1): {@link #REACH} blocks each way, cut to the half in front, the
	 * laser's own layer included.
	 */
	public static Volume searchVolume(int x, int y, int z, int stepX, int stepY, int stepZ) {
		int minX = stepX > 0 ? x : x - REACH;
		int maxX = stepX < 0 ? x : x + REACH;
		int minY = stepY > 0 ? y : y - REACH;
		int maxY = stepY < 0 ? y : y + REACH;
		int minZ = stepZ > 0 ? z : z - REACH;
		int maxZ = stepZ < 0 ? z : z + REACH;
		return new Volume(minX, minY, minZ, maxX, maxY, maxZ);
	}

	/** The MJ store, what engines and pipes fill (never ticked: it loses nothing). */
	public MjBuffer store() {
		return store;
	}

	/** {@link #REQUEST}, or 0 while holding {@link #FULL} or more with no target. */
	public int powerRequest() {
		return store.stored() < FULL || target != null ? REQUEST : 0;
	}

	/** The table the beam aims at, or {@code null} with the beam off. */
	public @Nullable T target() {
		return target;
	}

	/** The MJ handed to the table on the last tick. */
	public float power() {
		return power;
	}

	/**
	 * One game tick.
	 *
	 * @param time   the world time
	 * @param random a draw from 0 to below its argument
	 * @return the MJ handed to the table this tick
	 */
	public float tick(long time, IntUnaryOperator random, Surroundings<T> world) {
		power = 0;
		if (store.stored() == 0) {
			target = null;
			return power;
		}
		if (search.due(time, searchDelay)) {
			aim(random, world);
			searchDelay = SEARCH_DELAY + random.applyAsInt(SEARCH_SPREAD);
		}
		if (target != null && !world.hasRecipe(target)) {
			target = null;
		}
		if (target != null && beam.due(time, beamDelay)) {
			world.pointBeam(target);
			beamDelay = BEAM_DELAY + random.applyAsInt(BEAM_SPREAD);
		}
		if (target != null) {
			power = store.use(0, MAX_POWER, true);
			world.give(target, power);
		}
		return power;
	}

	/** One table with a current recipe, at random; with none found, the aim stays. */
	private void aim(IntUnaryOperator random, Surroundings<T> world) {
		List<T> found = world.tablesWithRecipe();
		if (!found.isEmpty()) {
			target = found.get(random.applyAsInt(found.size()));
			world.pointBeam(target);
		}
	}

	/** Due when {@code delay} ticks passed since the mark; a time before the mark moves it back. */
	private static final class Tracker {
		private long mark;

		boolean due(long time, long delay) {
			if (time < mark) {
				mark = time;
				return false;
			}
			if (mark + delay <= time) {
				mark = time;
				return true;
			}
			return false;
		}
	}
}
