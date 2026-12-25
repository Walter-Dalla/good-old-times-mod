package com.goodoldtimes.ee2.energy;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * The time pedestals that were switched on, each at a numbered place. Every walk goes from 0 to the number of
 * entries, as in the original, so once an entry goes and leaves a gap, the ones past that number do not count until
 * a new one fills it. Kept on purpose. Pure: no game class.
 */
public final class PedestalSlots {
	private static final float LOWEST = 0.1F;

	/** Where a pedestal is. */
	public record Place(int x, int y, int z) {
	}

	private final Map<Integer, Place> places = new HashMap<>();

	/** A pedestal was switched on: it takes the first free number, and everything is validated. */
	public void add(int x, int y, int z, Predicate<Place> active) {
		int index = 0;
		while (places.containsKey(index)) {
			index++;
		}
		places.put(index, new Place(x, y, z));
		validate(active);
	}

	/** Removes, among the entries the walk reaches, those not {@code active} and the repeated ones. */
	public void validate(Predicate<Place> active) {
		// The size shrinks during the walk, which then ends sooner.
		for (int index = 0; index < places.size(); index++) {
			Place place = places.get(index);
			if (place == null) {
				continue;
			}
			if (!active.test(place)) {
				places.remove(index);
				continue;
			}
			for (int other = 0; other < places.size(); other++) {
				if (other != index && place.equals(places.get(other))) {
					places.remove(other);
				}
			}
		}
	}

	/** Validates, then gives 0.9 for each entry the walk reaches, never below 0.1. */
	public float factor(Predicate<Place> active) {
		validate(active);
		float factor = 1.0F;
		for (int index = 0; index < places.size(); index++) {
			if (places.containsKey(index)) {
				factor = TimeFactorRule.step(factor);
			}
		}
		return Math.max(LOWEST, factor);
	}
}
