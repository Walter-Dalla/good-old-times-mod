package com.goodoldtimes.buildcraft.gate;

import java.util.List;

/**
 * The gate triggers IndustrialCraft 2 adds when BuildCraft is present: the energy buffer, charge
 * and discharge slots, work, fuel and energy flow of the IC2 blocks beside a pipe. None takes a
 * parameter. They are registered after the BuildCraft statements by {@link #register()}; the ids
 * are saved in worlds.
 */
public final class Ic2Statements {
	public static final Statements.Trigger CAPACITOR_EMPTY = new Statements.Trigger("ic2_capacitor_empty", false);
	public static final Statements.Trigger CAPACITOR_HAS_ENERGY = new Statements.Trigger("ic2_capacitor_has_energy", false);
	public static final Statements.Trigger CAPACITOR_HAS_ROOM = new Statements.Trigger("ic2_capacitor_has_room", false);
	public static final Statements.Trigger CAPACITOR_FULL = new Statements.Trigger("ic2_capacitor_full", false);
	public static final Statements.Trigger CHARGE_EMPTY = new Statements.Trigger("ic2_charge_empty", false);
	public static final Statements.Trigger CHARGE_PARTIAL = new Statements.Trigger("ic2_charge_partial", false);
	public static final Statements.Trigger CHARGE_FULL = new Statements.Trigger("ic2_charge_full", false);
	public static final Statements.Trigger DISCHARGE_EMPTY = new Statements.Trigger("ic2_discharge_empty", false);
	public static final Statements.Trigger DISCHARGE_PARTIAL = new Statements.Trigger("ic2_discharge_partial", false);
	public static final Statements.Trigger DISCHARGE_FULL = new Statements.Trigger("ic2_discharge_full", false);
	public static final Statements.Trigger WORKING = new Statements.Trigger("ic2_working", false);
	public static final Statements.Trigger NOT_WORKING = new Statements.Trigger("ic2_not_working", false);
	public static final Statements.Trigger ENERGY_FLOWING = new Statements.Trigger("ic2_energy_flowing", false);
	public static final Statements.Trigger ENERGY_NOT_FLOWING = new Statements.Trigger("ic2_energy_not_flowing", false);
	public static final Statements.Trigger HAS_FUEL = new Statements.Trigger("ic2_has_fuel", false);
	public static final Statements.Trigger NO_FUEL = new Statements.Trigger("ic2_no_fuel", false);

	/** The energy buffer triggers, offered beside an electric machine, a generator or a storage block. */
	public static final List<Statements.Trigger> CAPACITOR = List.of(CAPACITOR_EMPTY, CAPACITOR_HAS_ENERGY, CAPACITOR_HAS_ROOM, CAPACITOR_FULL);
	/** The charge slot triggers, offered beside a generator or a storage block. */
	public static final List<Statements.Trigger> CHARGE = List.of(CHARGE_EMPTY, CHARGE_PARTIAL, CHARGE_FULL);
	/** The discharge slot triggers, offered beside an electric machine or a storage block. */
	public static final List<Statements.Trigger> DISCHARGE = List.of(DISCHARGE_EMPTY, DISCHARGE_PARTIAL, DISCHARGE_FULL);
	/** Working and not working, offered beside an electric machine or a generator. */
	public static final List<Statements.Trigger> WORK = List.of(WORKING, NOT_WORKING);
	/** Energy flowing and not flowing, offered beside the detector cable. */
	public static final List<Statements.Trigger> FLOW = List.of(ENERGY_FLOWING, ENERGY_NOT_FLOWING);
	/** Has fuel and no fuel, offered beside a generator. */
	public static final List<Statements.Trigger> FUEL = List.of(HAS_FUEL, NO_FUEL);

	/** The sixteen triggers, in the order they are registered. */
	public static final List<Statements.Trigger> TRIGGERS = List.of(CAPACITOR_EMPTY, CAPACITOR_HAS_ENERGY, CAPACITOR_HAS_ROOM, CAPACITOR_FULL,
			CHARGE_EMPTY, CHARGE_PARTIAL, CHARGE_FULL, DISCHARGE_EMPTY, DISCHARGE_PARTIAL, DISCHARGE_FULL, WORKING, NOT_WORKING,
			ENERGY_FLOWING, ENERGY_NOT_FLOWING, HAS_FUEL, NO_FUEL);

	private static boolean registered;

	private Ic2Statements() {
	}

	/**
	 * Adds the sixteen triggers to {@link Statements#TRIGGERS}, after the BuildCraft ones (the
	 * reference to {@link Statements} initialises them first); a second call does nothing.
	 */
	public static synchronized void register() {
		if (registered) {
			return;
		}
		registered = true;
		for (Statements.Trigger trigger : TRIGGERS) {
			Statements.TRIGGERS.register(trigger);
		}
	}
}
