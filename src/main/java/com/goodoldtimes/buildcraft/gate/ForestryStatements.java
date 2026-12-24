package com.goodoldtimes.buildcraft.gate;

import java.util.List;

/**
 * The gate triggers Forestry adds when BuildCraft is present: fuel, resource, soil and germlings
 * running low, a bee missing from the apiary, and a machine with work to do. None takes a parameter.
 * They are registered after the IndustrialCraft 2 ones by {@link #register()}; the ids are saved in
 * worlds.
 */
public final class ForestryStatements {
	/** The two limits of the "running low" triggers, as a part of what fits. */
	public static final float QUARTER = 0.25F;
	public static final float TENTH = 0.1F;

	public static final Statements.Trigger LOW_FUEL_25 = new Statements.Trigger("forestry_low_fuel_25", false);
	public static final Statements.Trigger LOW_FUEL_10 = new Statements.Trigger("forestry_low_fuel_10", false);
	public static final Statements.Trigger LOW_RESOURCE_25 = new Statements.Trigger("forestry_low_resource_25", false);
	public static final Statements.Trigger LOW_RESOURCE_10 = new Statements.Trigger("forestry_low_resource_10", false);
	public static final Statements.Trigger MISSING_QUEEN = new Statements.Trigger("forestry_missing_queen", false);
	public static final Statements.Trigger MISSING_DRONE = new Statements.Trigger("forestry_missing_drone", false);
	public static final Statements.Trigger HAS_WORK = new Statements.Trigger("forestry_has_work", false);
	public static final Statements.Trigger LOW_SOIL_25 = new Statements.Trigger("forestry_low_soil_25", false);
	public static final Statements.Trigger LOW_SOIL_10 = new Statements.Trigger("forestry_low_soil_10", false);
	public static final Statements.Trigger LOW_GERMLINGS_25 = new Statements.Trigger("forestry_low_germlings_25", false);
	public static final Statements.Trigger LOW_GERMLINGS_10 = new Statements.Trigger("forestry_low_germlings_10", false);

	/** Offered beside the peat-fired engine, which only has the higher limit. */
	public static final List<Statements.Trigger> PEAT_ENGINE = List.of(LOW_FUEL_25);
	/** Offered beside the bottler, the centrifuge and the rain tank. */
	public static final List<Statements.Trigger> RESOURCE_AND_WORK = List.of(LOW_RESOURCE_25, LOW_RESOURCE_10, HAS_WORK);
	/** Offered beside the squeezer, the still and the carpenter. */
	public static final List<Statements.Trigger> WORK = List.of(HAS_WORK);
	/** Offered beside the fermenter. */
	public static final List<Statements.Trigger> FERMENTER = List.of(LOW_FUEL_25, LOW_FUEL_10, LOW_RESOURCE_25, LOW_RESOURCE_10, HAS_WORK);
	/** Offered beside the moistener. */
	public static final List<Statements.Trigger> MOISTENER = List.of(LOW_FUEL_25, LOW_FUEL_10, LOW_RESOURCE_25, LOW_RESOURCE_10);
	/** Offered beside the peat bog. */
	public static final List<Statements.Trigger> PEAT_BOG = List.of(LOW_SOIL_25, LOW_SOIL_10);
	/** Offered beside every other planter. */
	public static final List<Statements.Trigger> PLANTER = List.of(LOW_SOIL_25, LOW_SOIL_10, LOW_GERMLINGS_25, LOW_GERMLINGS_10);
	/** Offered beside the apiary. */
	public static final List<Statements.Trigger> APIARY = List.of(MISSING_QUEEN, MISSING_DRONE);

	/** The eleven triggers, in the order they are registered: the original's numbering. */
	public static final List<Statements.Trigger> TRIGGERS = List.of(LOW_FUEL_25, LOW_FUEL_10, LOW_RESOURCE_25, LOW_RESOURCE_10,
			MISSING_QUEEN, MISSING_DRONE, HAS_WORK, LOW_SOIL_25, LOW_SOIL_10, LOW_GERMLINGS_25, LOW_GERMLINGS_10);

	private static boolean registered;

	private ForestryStatements() {
	}

	/** Adds the eleven triggers to {@link Statements#TRIGGERS}; a second call does nothing. */
	public static synchronized void register() {
		if (registered) {
			return;
		}
		registered = true;
		for (Statements.Trigger trigger : TRIGGERS) {
			Statements.TRIGGERS.register(trigger);
		}
	}

	/**
	 * Whether {@code have} out of {@code capacity} is not more than {@code limit}: exactly the limit is
	 * already low, and so is a store where nothing fits.
	 */
	public static boolean low(int have, int capacity, float limit) {
		return !((float) have / capacity > limit);
	}
}
