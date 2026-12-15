package com.goodoldtimes.forestry.energy;

import java.util.Map;

/**
 * What the Forestry engines burn, keyed by plain registry ids ({@code "good-old-times:peat"},
 * {@code "minecraft:water"}) so the tables stay free of any game class. Both tables are
 * immutable. Apple juice is no fuel: the original's entry for it was stored under honey's key, so
 * the engine never burnt juice.
 */
public final class EngineFuels {
	/** An item the peat-fired engine burns: MJ per burn tick and burn ticks of one item. */
	public record ItemFuel(int mjPerTick, int burnTicks) {
	}

	/**
	 * A fluid the biogas engine burns: MJ per burn tick, burn ticks of one cycle (one cycle takes
	 * {@link #UNITS_PER_CYCLE} units) and the multiplier of the heat the engine loses per tick.
	 */
	public record FluidFuel(int mjPerTick, int burnTicks, int dissipationMultiplier) {
	}

	/** Fluid units one biogas cycle takes from the fuel tank (one bucket). */
	public static final int UNITS_PER_CYCLE = 1000;

	/** The fluid that heats a shut-down biogas engine. */
	public static final String HEATING_FLUID = "minecraft:lava";

	/** Heat one unit of the heating fluid gives. */
	public static final int HEAT_PER_HEATING_UNIT = 8;

	/** Item fuels of the peat-fired engine. */
	public static final Map<String, ItemFuel> ITEMS = Map.of(
			"good-old-times:peat", new ItemFuel(1, 5000),
			"good-old-times:bituminous_peat", new ItemFuel(2, 6000));

	/** Fluid fuels of the biogas engine. */
	public static final Map<String, FluidFuel> FLUIDS = Map.of(
			"minecraft:water", new FluidFuel(1, 1000, 2),
			"good-old-times:biomass", new FluidFuel(5, 10000, 1),
			"good-old-times:milk", new FluidFuel(2, 40000, 1),
			"good-old-times:seed_oil", new FluidFuel(3, 10000, 1),
			"good-old-times:honey", new FluidFuel(1, 10000, 1));

	private EngineFuels() {
	}

	/** The item fuel of {@code id}, or null when the peat-fired engine does not burn it. */
	public static ItemFuel item(String id) {
		return id == null ? null : ITEMS.get(id);
	}

	/** The fluid fuel of {@code id}, or null when the biogas engine does not burn it. */
	public static FluidFuel fluid(String id) {
		return id == null ? null : FLUIDS.get(id);
	}

	/** Whether {@code id} is the heating fluid. */
	public static boolean isHeating(String id) {
		return HEATING_FLUID.equals(id);
	}
}
