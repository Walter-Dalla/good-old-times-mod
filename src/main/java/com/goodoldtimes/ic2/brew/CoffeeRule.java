package com.goodoldtimes.ic2.brew;

import java.util.ArrayList;
import java.util.List;

/**
 * What drinking a mug of coffee does. The spec is the "Café" section of
 * {@code docs/modpack/industrialcraft-2-bebidas.md}.
 */
public final class CoffeeRule {
	/** The three coffees. */
	public static final int COLD = 0;
	public static final int DARK = 1;
	public static final int COFFEE = 2;

	/** Ticks of a speed or haste the drinker did not have yet. */
	public static final int FIRST_DURATION = 300;

	private CoffeeRule() {
	}

	/** Highest amplifier a coffee brings speed and haste to. */
	public static int maxAmplifier(int kind) {
		return switch (kind) {
			case DARK -> 5;
			case COFFEE -> 6;
			default -> 1;
		};
	}

	/** Ticks a coffee adds to a speed or haste already there. */
	public static int addedDuration(int kind) {
		return kind == COLD ? 600 : 1200;
	}

	/**
	 * Drinks a coffee.
	 *
	 * @param kind {@link #COLD}, {@link #DARK} or {@link #COFFEE}
	 * @param speed the drinker's speed, or {@code null}
	 * @param haste the drinker's haste, or {@code null}
	 * @return the effects to set, in order: speed, haste, then nausea and instant damage when the
	 *     coffee is too much
	 */
	public static List<Effect> drink(int kind, Effect speed, Effect haste) {
		List<Effect> effects = new ArrayList<>();
		int highest = 0;
		Effect newSpeed = boost(kind, speed, Effect.SPEED);
		effects.add(newSpeed);
		highest = Math.max(highest, level(newSpeed, speed));
		Effect newHaste = boost(kind, haste, Effect.HASTE);
		effects.add(newHaste);
		highest = Math.max(highest, level(newHaste, haste));
		if (kind == COFFEE) {
			highest -= 2;
		}
		if (highest >= 3) {
			effects.add(new Effect(Effect.NAUSEA, (highest - 2) * 200, 0));
			if (highest >= 4) {
				effects.add(new Effect(Effect.INSTANT_DAMAGE, 1, highest - 3));
			}
		}
		return List.copyOf(effects);
	}

	private static Effect boost(int kind, Effect existing, String name) {
		if (existing == null) {
			return new Effect(name, FIRST_DURATION, 0);
		}
		int amplifier = existing.amplifier();
		if (amplifier < maxAmplifier(kind)) {
			amplifier++;
		}
		return new Effect(name, existing.duration() + addedDuration(kind), amplifier);
	}

	/** A new effect counts 1 toward the overdose; a boosted one its new amplifier. */
	private static int level(Effect boosted, Effect existing) {
		return existing == null ? 1 : boosted.amplifier();
	}
}
