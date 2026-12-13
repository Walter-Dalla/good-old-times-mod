package com.goodoldtimes.buildcraft.gate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.goodoldtimes.buildcraft.transport.PipeTransport;

/**
 * What a gate decides from its slots, and what its screen offers. The pipe runs
 * {@link #resolve} every {@link #PERIOD} ticks and applies the result: redstone out, wire
 * broadcasts, and the other actions handed to the neighbouring machines.
 */
public final class GateLogic {
	/** Ticks between two resolutions of a gate. */
	public static final int PERIOD = 10;

	/** Reads one trigger for the slot it sits in (the slot gives the caller its parameter). */
	@FunctionalInterface
	public interface TriggerValue {
		boolean active(int slot, Statements.Trigger trigger);
	}

	/**
	 * Outcome of one resolution: whether the pipe emits redstone, which wire colours it
	 * broadcasts on, and the other actions that came out true (in registration order).
	 */
	public record Result(boolean redstone, Set<WireColor> signals, List<Statements.Action> actions) {
		/** A gate with nothing true: no output at all. */
		public static final Result NONE = new Result(false, Set.of(), List.of());

		public Result {
			EnumSet<WireColor> copy = EnumSet.noneOf(WireColor.class);
			copy.addAll(signals);
			signals = Collections.unmodifiableSet(copy);
			actions = List.copyOf(actions);
		}

		/** Whether the pipe broadcasts on {@code color}. */
		public boolean broadcasts(WireColor color) {
			return signals.contains(color);
		}
	}

	private GateLogic() {
	}

	/**
	 * Resolves the gate: each slot holding both a trigger and an action gives the trigger's value
	 * to its action; a later slot of the same action combines with the value so far by AND on the
	 * AND kinds and by OR on the others. A slot missing either half is skipped. A trigger is not
	 * read when the combination is already decided.
	 */
	public static Result resolve(GateKind kind, Statements.Trigger[] triggers, Statements.Action[] actions,
			TriggerValue value) {
		if (kind == GateKind.NONE) {
			return Result.NONE;
		}
		Map<Statements.Action, Boolean> byAction = new LinkedHashMap<>();
		int slots = Math.min(triggers.length, actions.length);
		for (int slot = 0; slot < slots; slot++) {
			Statements.Trigger trigger = triggers[slot];
			Statements.Action action = actions[slot];
			if (trigger == null || action == null) {
				continue;
			}
			Boolean sofar = byAction.get(action);
			boolean result;
			if (sofar == null) {
				result = value.active(slot, trigger);
			} else if (kind.and()) {
				result = sofar && value.active(slot, trigger);
			} else {
				result = sofar || value.active(slot, trigger);
			}
			byAction.put(action, result);
		}
		boolean redstone = false;
		Set<WireColor> signals = EnumSet.noneOf(WireColor.class);
		List<Statements.Action> others = new ArrayList<>();
		for (Map.Entry<Statements.Action, Boolean> entry : byAction.entrySet()) {
			if (!entry.getValue()) {
				continue;
			}
			Statements.Action action = entry.getKey();
			WireColor color = Statements.signalColor(action);
			if (action.equals(Statements.REDSTONE)) {
				redstone = true;
			} else if (color != null) {
				signals.add(color);
			} else {
				others.add(action);
			}
		}
		others.sort(Comparator.comparingInt(Statements.ACTIONS::indexOf));
		return new Result(redstone, signals, others);
	}

	/**
	 * Actions the gate screen lists: the wire actions of the wires the pipe has and the gate
	 * unlocks, then the redstone output, then on, off and loop when a neighbouring machine
	 * accepts actions. A pipe without a gate offers nothing.
	 */
	public static List<Statements.Action> offeredActions(GateKind kind, Set<WireColor> wires,
			boolean machineAcceptsActions) {
		if (kind == GateKind.NONE) {
			return List.of();
		}
		List<Statements.Action> offered = new ArrayList<>();
		for (WireColor color : WireColor.values()) {
			if (wires.contains(color) && kind.unlocks(color)) {
				offered.add(Statements.signal(color));
			}
		}
		offered.add(Statements.REDSTONE);
		if (machineAcceptsActions) {
			offered.add(Statements.ON);
			offered.add(Statements.OFF);
			offered.add(Statements.LOOP);
		}
		return List.copyOf(offered);
	}

	/**
	 * Triggers the gate's own pipe offers: active and inactive of each wire the pipe has and the
	 * gate unlocks, then empty plus the content trigger of its transport (none for a structure
	 * pipe), then the two redstone triggers. A pipe without a gate offers nothing. The triggers of
	 * the neighbouring blocks come after these, from the block entities.
	 */
	public static List<Statements.Trigger> pipeTriggers(GateKind kind, Set<WireColor> wires, PipeTransport transport) {
		if (kind == GateKind.NONE) {
			return List.of();
		}
		List<Statements.Trigger> offered = new ArrayList<>();
		for (WireColor color : WireColor.values()) {
			if (wires.contains(color) && kind.unlocks(color)) {
				offered.add(Statements.signalActive(color));
				offered.add(Statements.signalInactive(color));
			}
		}
		Statements.Trigger contents = switch (transport) {
			case ITEMS -> Statements.PIPE_ITEMS;
			case FLUIDS -> Statements.PIPE_LIQUIDS;
			case POWER -> Statements.PIPE_ENERGY;
			case STRUCTURE -> null;
		};
		if (contents != null) {
			offered.add(Statements.PIPE_EMPTY);
			offered.add(contents);
		}
		offered.add(Statements.REDSTONE_ACTIVE);
		offered.add(Statements.REDSTONE_INACTIVE);
		return List.copyOf(offered);
	}
}
