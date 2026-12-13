package com.goodoldtimes.ic2.brew;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * What drinking a mug of booze does. The spec is the "Efeitos" section of
 * {@code docs/modpack/industrialcraft-2-bebidas.md}.
 */
public final class BoozeRule {
	/** Beer duration in ticks by solid ratio. */
	public static final int[] BASE_DURATION = {300, 600, 900, 1200, 1600, 2000, 2400};
	/** Beer intensity by time ratio. */
	public static final float[] BASE_INTENSITY = {0.4f, 0.75f, 1.0f, 1.5f, 2.0f};
	/** Intensity and duration of a finished rum. */
	public static final float RUM_INTENSITY = 2.0f;
	public static final int RUM_DURATION = 600;

	/**
	 * The outcome of a drink.
	 *
	 * @param food hunger points restored
	 * @param saturationModifier the saturation modifier of that food, as a food item gives it
	 * @param effects effects to add, in order, through the game's usual merge of an effect already
	 *     there (a higher amplifier wins; at the same amplifier the longer duration)
	 */
	public record Drink(int food, float saturationModifier, List<Effect> effects) {
	}

	private BoozeRule() {
	}

	/**
	 * Drinks a mug.
	 *
	 * @param current the effects the drinker has now
	 */
	public static Drink drink(Booze booze, List<Effect> current, Random random) {
		if (booze.type() == BarrelRule.BEER) {
			if (booze.isBlackStuff()) {
				return new Drink(0, 0.0f, blackStuff(random));
			}
			return beer(booze, current, random);
		}
		if (booze.type() == BarrelRule.RUM) {
			if (booze.rumProgress() < 100) {
				return new Drink(0, 0.0f, blackStuff(random));
			}
			return new Drink(0, 0.0f, rum(current));
		}
		return new Drink(0, 0.0f, List.of());
	}

	private static Drink beer(Booze booze, List<Effect> current, Random random) {
		int solid = booze.solidRatio();
		int alc = booze.hopsRatio();
		int duration = BASE_DURATION[solid];
		float intensity = BASE_INTENSITY[booze.timeRatio()];
		int max = (int) (intensity * (alc * 0.5f));
		Effect fatigue = find(current, Effect.MINING_FATIGUE);
		int level = fatigue == null ? -1 : fatigue.amplifier();

		List<Effect> effects = new ArrayList<>();
		effects.add(amplify(fatigue, Effect.MINING_FATIGUE, max, intensity, duration));
		if (level > -1) {
			effects.add(amplify(find(current, Effect.STRENGTH), Effect.STRENGTH, max, intensity, duration));
			if (level > 0) {
				effects.add(amplify(find(current, Effect.SLOWNESS), Effect.SLOWNESS, max / 2, intensity, duration));
				if (level > 1) {
					effects.add(amplify(find(current, Effect.RESISTANCE), Effect.RESISTANCE, max - 1, intensity,
							duration));
					if (level > 2) {
						effects.add(amplify(find(current, Effect.NAUSEA), Effect.NAUSEA, 0, intensity, duration));
						if (level > 3) {
							effects.add(new Effect(Effect.INSTANT_DAMAGE, 1, random.nextInt(3)));
						}
					}
				}
			}
		}
		return new Drink(6 - alc, solid * 0.15f, List.copyOf(effects));
	}

	private static List<Effect> rum(List<Effect> current) {
		Effect resistance = find(current, Effect.RESISTANCE);
		int level = resistance == null ? -1 : resistance.amplifier();
		List<Effect> effects = new ArrayList<>();
		effects.add(amplify(find(current, Effect.FIRE_RESISTANCE), Effect.FIRE_RESISTANCE, 0, RUM_INTENSITY,
				RUM_DURATION));
		effects.add(amplify(resistance, Effect.RESISTANCE, 2, RUM_INTENSITY, RUM_DURATION));
		if (level >= 0) {
			effects.add(amplify(find(current, Effect.BLINDNESS), Effect.BLINDNESS, 0, RUM_INTENSITY, RUM_DURATION));
		}
		if (level >= 1) {
			effects.add(amplify(find(current, Effect.NAUSEA), Effect.NAUSEA, 0, RUM_INTENSITY, RUM_DURATION));
		}
		return List.copyOf(effects);
	}

	/** One of six outcomes of the black stuff, nothing among them. */
	static List<Effect> blackStuff(Random random) {
		return switch (random.nextInt(6)) {
			case 1 -> List.of(new Effect(Effect.NAUSEA, 1200, 0));
			case 2 -> List.of(new Effect(Effect.BLINDNESS, 2400, 0));
			case 3 -> List.of(new Effect(Effect.POISON, 2400, 0));
			case 4 -> List.of(new Effect(Effect.POISON, 200, 2));
			case 5 -> List.of(new Effect(Effect.INSTANT_DAMAGE, 1, random.nextInt(4)));
			default -> List.of();
		};
	}

	/**
	 * Strengthens an effect: a new one starts at amplifier 0 for the full duration; one already
	 * there gains at most (duration × (1 + 2 × intensity) − its duration) / 2 ticks, never more than
	 * the duration, and one amplifier up to {@code max}.
	 *
	 * @param existing the effect the drinker has, or {@code null}
	 */
	public static Effect amplify(Effect existing, String name, int max, float intensity, int duration) {
		if (existing == null) {
			return new Effect(name, duration, 0);
		}
		int newDuration = existing.duration();
		int maxGain = (int) (duration * (1.0f + intensity * 2.0f) - newDuration) / 2;
		if (maxGain < 0) {
			maxGain = 0;
		}
		int gain = Math.min(duration, maxGain);
		newDuration += gain;
		int amplifier = existing.amplifier();
		if (amplifier < max) {
			amplifier++;
		}
		return new Effect(name, newDuration, amplifier);
	}

	static Effect find(List<Effect> effects, String name) {
		for (Effect effect : effects) {
			if (effect.name().equals(name)) {
				return effect;
			}
		}
		return null;
	}
}
