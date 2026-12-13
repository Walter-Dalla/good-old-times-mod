package com.goodoldtimes.ic2.reactor;

import java.util.EnumSet;
import java.util.Random;
import java.util.Set;

/** The hull-heat sums of a reactor: outside cooling, the heat limit and what heat does around. */
public final class ReactorHeat {
	/** Hull heat below which nothing happens around the reactor. */
	public static final int EFFECTS_FROM = 4000;
	/** Cap of the explosion power (the pack's explosionPowerReactorMax). */
	public static final float EXPLOSION_CAP = 45.0F;
	/** Radius, in blocks, of the radiation damage. */
	public static final int RADIATION_RADIUS = 3;
	/** Radius, in blocks, of the random block burn, evaporation and fire pick. */
	public static final int EFFECT_RADIUS = 2;

	/** What a hot hull does around the reactor, on one reactor tick. */
	public enum Effect {
		/** A random block within 2 that is wood, leaves or wool catches fire. */
		BURN,
		/** A random water block within 2 disappears. */
		EVAPORATE,
		/** Every living thing within 3 takes 1 radiation damage. */
		RADIATION,
		/** A random block within 2 turns into fire, or into lava when it is stone-like. */
		FIRE,
		/** The reactor is removed and explodes. */
		EXPLODE
	}

	private ReactorHeat() {
	}

	/**
	 * Heat the hull loses per reactor tick, from the blocks of the 3 x 3 x 3 around the reactor
	 * (the reactor's own place included).
	 */
	public static int outsideCooling(int chambers, int water, int air, int fire, int lava) {
		int cooling = 1 + 2 * chambers + water - 3 * lava + (air - 2 * fire) / 4;
		return Math.max(0, cooling);
	}

	/** Hull heat at which the reactor explodes. */
	public static int maxHeat(int size, int platings) {
		return 10000 + 1000 * (size - ReactorRule.MIN_SIZE) + 100 * platings;
	}

	public static float explosionPower(int uraniumCells, int platings, float cap) {
		return Math.min(cap, 10.0F + 3.0F * uraniumCells - platings);
	}

	/**
	 * The effects of one reactor tick. At or above the maximum only {@link Effect#EXPLODE};
	 * below it, the fire roll is drawn before the burn roll.
	 */
	public static Set<Effect> effects(int heat, int maxHeat, Random random) {
		Set<Effect> effects = EnumSet.noneOf(Effect.class);
		if (heat < EFFECTS_FROM) {
			return effects;
		}
		float ratio = (float) heat / maxHeat;
		if (ratio >= 1.0F) {
			effects.add(Effect.EXPLODE);
			return effects;
		}
		if (ratio >= 0.85F && random.nextFloat() <= 4.0F * (ratio - 0.7F)) {
			effects.add(Effect.FIRE);
		}
		if (ratio >= 0.7F) {
			effects.add(Effect.RADIATION);
		}
		if (ratio >= 0.5F) {
			effects.add(Effect.EVAPORATE);
		}
		if (ratio >= 0.4F && random.nextFloat() <= 1.5F * (ratio - 0.4F)) {
			effects.add(Effect.BURN);
		}
		return effects;
	}
}
