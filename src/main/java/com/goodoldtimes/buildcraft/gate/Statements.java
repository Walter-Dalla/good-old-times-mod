package com.goodoldtimes.buildcraft.gate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The gate vocabulary: triggers (conditions a gate reads) and actions (what a gate does when its
 * conditions hold). A pipe saves each slot as the statement's id, so the ids are kept forever.
 * Both registries are open: another mod part adds its own statements after these.
 */
public final class Statements {
	/** A trigger or an action, known by its saved id. */
	public sealed interface Statement permits Trigger, Action {
		String id();
	}

	/** A condition; {@code parameter} is true when the gate screen lets the player give it an item. */
	public record Trigger(String id, boolean parameter) implements Statement {
	}

	/** Something a gate does while its triggers hold. */
	public record Action(String id) implements Statement {
	}

	/** Statements by id, in the order they were registered. */
	public static final class Registry<T extends Statement> {
		private final Map<String, T> byId = new LinkedHashMap<>();

		/** Adds {@code statement}; an id already present is an error. */
		public synchronized T register(T statement) {
			if (byId.putIfAbsent(statement.id(), statement) != null) {
				throw new IllegalArgumentException("statement id already registered: " + statement.id());
			}
			return statement;
		}

		/** The statement saved as {@code id}, or null when no statement has it (an unknown id loads as an empty slot). */
		public synchronized T get(String id) {
			return byId.get(id);
		}

		/** Every statement, in registration order. */
		public synchronized List<T> values() {
			return List.copyOf(byId.values());
		}

		/** Position of {@code statement} in registration order, or -1 when absent. */
		public synchronized int indexOf(T statement) {
			return new ArrayList<>(byId.values()).indexOf(statement);
		}
	}

	public static final Registry<Trigger> TRIGGERS = new Registry<>();
	public static final Registry<Action> ACTIONS = new Registry<>();

	public static final Trigger REDSTONE_ACTIVE = trigger("redstone_active", false);
	public static final Trigger REDSTONE_INACTIVE = trigger("redstone_inactive", false);
	public static final Trigger MACHINE_ACTIVE = trigger("machine_active", false);
	public static final Trigger MACHINE_INACTIVE = trigger("machine_inactive", false);
	public static final Trigger INVENTORY_EMPTY = trigger("inventory_empty", false);
	public static final Trigger INVENTORY_CONTAINS = trigger("inventory_contains", true);
	public static final Trigger INVENTORY_SPACE = trigger("inventory_space", true);
	public static final Trigger INVENTORY_FULL = trigger("inventory_full", false);
	public static final Trigger LIQUID_EMPTY = trigger("liquid_empty", false);
	public static final Trigger LIQUID_CONTAINS = trigger("liquid_contains", true);
	public static final Trigger LIQUID_SPACE = trigger("liquid_space", true);
	public static final Trigger LIQUID_FULL = trigger("liquid_full", false);
	public static final Trigger PIPE_EMPTY = trigger("pipe_empty", false);
	public static final Trigger PIPE_ITEMS = trigger("pipe_items", true);
	public static final Trigger PIPE_LIQUIDS = trigger("pipe_liquids", true);
	public static final Trigger PIPE_ENERGY = trigger("pipe_energy", false);
	public static final Trigger RED_SIGNAL_ACTIVE = trigger("red_signal_active", false);
	public static final Trigger RED_SIGNAL_INACTIVE = trigger("red_signal_inactive", false);
	public static final Trigger BLUE_SIGNAL_ACTIVE = trigger("blue_signal_active", false);
	public static final Trigger BLUE_SIGNAL_INACTIVE = trigger("blue_signal_inactive", false);
	public static final Trigger GREEN_SIGNAL_ACTIVE = trigger("green_signal_active", false);
	public static final Trigger GREEN_SIGNAL_INACTIVE = trigger("green_signal_inactive", false);
	public static final Trigger YELLOW_SIGNAL_ACTIVE = trigger("yellow_signal_active", false);
	public static final Trigger YELLOW_SIGNAL_INACTIVE = trigger("yellow_signal_inactive", false);
	public static final Trigger ENGINE_BLUE = trigger("engine_blue", false);
	public static final Trigger ENGINE_GREEN = trigger("engine_green", false);
	public static final Trigger ENGINE_YELLOW = trigger("engine_yellow", false);
	public static final Trigger ENGINE_RED = trigger("engine_red", false);

	public static final Action REDSTONE = action("redstone");
	public static final Action RED_SIGNAL = action("red_signal");
	public static final Action BLUE_SIGNAL = action("blue_signal");
	public static final Action GREEN_SIGNAL = action("green_signal");
	public static final Action YELLOW_SIGNAL = action("yellow_signal");
	public static final Action ON = action("on");
	public static final Action OFF = action("off");
	public static final Action LOOP = action("loop");

	/** The BuildCraft triggers, in the original's numbering order. */
	public static final List<Trigger> BUILDCRAFT_TRIGGERS = TRIGGERS.values();
	/** The BuildCraft actions, in the original's numbering order. */
	public static final List<Action> BUILDCRAFT_ACTIONS = ACTIONS.values();

	private Statements() {
	}

	/** Registers a new trigger in {@link #TRIGGERS}. */
	public static Trigger trigger(String id, boolean parameter) {
		return TRIGGERS.register(new Trigger(id, parameter));
	}

	/** Registers a new action in {@link #ACTIONS}. */
	public static Action action(String id) {
		return ACTIONS.register(new Action(id));
	}

	/** Trigger that holds while the wire of {@code color} carries a signal. */
	public static Trigger signalActive(WireColor color) {
		return switch (color) {
			case RED -> RED_SIGNAL_ACTIVE;
			case BLUE -> BLUE_SIGNAL_ACTIVE;
			case GREEN -> GREEN_SIGNAL_ACTIVE;
			case YELLOW -> YELLOW_SIGNAL_ACTIVE;
		};
	}

	/** Trigger that holds while the wire of {@code color} carries no signal. */
	public static Trigger signalInactive(WireColor color) {
		return switch (color) {
			case RED -> RED_SIGNAL_INACTIVE;
			case BLUE -> BLUE_SIGNAL_INACTIVE;
			case GREEN -> GREEN_SIGNAL_INACTIVE;
			case YELLOW -> YELLOW_SIGNAL_INACTIVE;
		};
	}

	/** Action that makes the pipe broadcast on the wire of {@code color}. */
	public static Action signal(WireColor color) {
		return switch (color) {
			case RED -> RED_SIGNAL;
			case BLUE -> BLUE_SIGNAL;
			case GREEN -> GREEN_SIGNAL;
			case YELLOW -> YELLOW_SIGNAL;
		};
	}

	/** The colour {@code action} broadcasts on, or null when it is not a wire action. */
	public static WireColor signalColor(Action action) {
		for (WireColor color : WireColor.values()) {
			if (signal(color).equals(action)) {
				return color;
			}
		}
		return null;
	}
}
