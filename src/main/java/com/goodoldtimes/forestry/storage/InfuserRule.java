package com.goodoldtimes.forestry.storage;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

/**
 * How the infuser turns a short mead into a curative one, with no game class: at once, while the result slot is
 * empty, using up one of each curative ingredient it finds. Items are ids, an empty slot is the empty text.
 */
public final class InfuserRule {
	public static final int DRINK_SLOT = 0;
	public static final int RESULT_SLOT = 1;
	/** The first of the ingredient slots, which go to the last slot. */
	public static final int FIRST_INGREDIENT = 2;
	public static final int SLOTS = 6;

	/** The only drink that can be infused. */
	public static final String DRINK = "good-old-times:short_mead";

	private static final float PERCENT = 100.0F;

	/** An ingredient that cures. */
	public enum Curative {
		STRONG("good-old-times:pollen", 100),
		WEAK("good-old-times:crystalline_pollen", 50);

		private final String item;
		private final int antidote;

		Curative(String item, int antidote) {
			this.item = item;
			this.antidote = antidote;
		}

		/** What the item is as an ingredient; null for any that does nothing. */
		public static @Nullable Curative of(String item) {
			for (Curative curative : values()) {
				if (curative.item.equals(item)) {
					return curative;
				}
			}
			return null;
		}
	}

	/**
	 * What one infusion does.
	 *
	 * @param antidote the strength of the mead made, in percent; above 100 it always works
	 * @param used the ingredient slots that lose one item
	 */
	public record Infusion(int antidote, List<Integer> used) {
	}

	private InfuserRule() {
	}

	/** The infusion these {@link #SLOTS} slots allow, or null. A kind of ingredient counts once, from its first slot. */
	public static @Nullable Infusion infuse(List<String> slots) {
		if (!slots.get(DRINK_SLOT).equals(DRINK) || !slots.get(RESULT_SLOT).isEmpty()) {
			return null;
		}
		int antidote = 0;
		List<Integer> used = new ArrayList<>();
		Set<Curative> found = EnumSet.noneOf(Curative.class);
		for (int slot = FIRST_INGREDIENT; slot < SLOTS; slot++) {
			Curative curative = Curative.of(slots.get(slot));
			if (curative != null && found.add(curative)) {
				antidote += curative.antidote;
				used.add(slot);
			}
		}
		return used.isEmpty() ? null : new Infusion(antidote, used);
	}

	/** Whether an antidote of that strength works, for a {@code roll} from 0 to 1 (never 1). */
	public static boolean cures(int antidote, float roll) {
		return roll * PERCENT < antidote;
	}
}
