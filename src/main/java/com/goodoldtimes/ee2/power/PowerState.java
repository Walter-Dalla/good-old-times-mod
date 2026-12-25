package com.goodoldtimes.ee2.power;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What the items of power remember about a player and not about a stack
 * ({@code docs/modpack/equivalent-exchange-2-poder.md} § Modos): the modes, the time left of each item's effect and the
 * wait between two presses of an armour key. Server side only and never saved: it outlives death and a change of
 * dimension and ends when the player leaves. Pure: no game class.
 */
public final class PowerState {
	/** The modes a key goes round, each with the ends of the lang keys of its states, the first one first. */
	public enum Mode {
		/** Of pickaxes, shovels and the morning star: one block, or three up, across or ahead. */
		TOOL("tool_mode", "normal", "tall", "wide", "long"),
		/** Of hammers and the morning star; on = the mega impact. */
		HAMMER("hammer_mode", "normal", "mega"),
		/** Of swords and the katar; on = every creature, not only the hostile ones. */
		SWORD("sword_mode", "aggro", "all"),
		/** Of the Watch of Flowing Time: the time of day as it is, forwards or backwards. */
		WATCH("watch_cycle", "off", "forward", "backward"),
		/** Of the Mercurial Eye. */
		BUILD("build_mode", "extend", "create", "transmute", "pillar"),
		ARMOR_OFFENSIVE("armor_offensive", "off", "on"),
		ARMOR_MOVEMENT("armor_movement", "off", "on");

		private final List<String> keys;

		Mode(String name, String... states) {
			this.keys = List.of(states).stream().map(state -> "message.good-old-times.ee2." + name + "." + state).toList();
		}

		/** The lang keys of the chat lines, by state. */
		public List<String> keys() {
			return keys;
		}
	}

	private static final Map<UUID, PowerState> PLAYERS = new ConcurrentHashMap<>();

	/** Absent = never looked at nor pressed, which is not the same as the first state. */
	private final Map<Mode, Integer> modes = new EnumMap<>(Mode.class);
	private final Map<String, Integer> durations = new HashMap<>();
	private int toggleCooldown;

	PowerState() {
	}

	/** The state of the player with this UUID, new when there is none. */
	public static PowerState of(UUID player) {
		return PLAYERS.computeIfAbsent(player, id -> new PowerState());
	}

	/** The player left. */
	public static void forget(UUID player) {
		PLAYERS.remove(player);
	}

	/** The state of {@code mode}, 0 for the first. Looking at one that was never set sets it to the first. */
	public int get(Mode mode) {
		return modes.computeIfAbsent(mode, unset -> 0);
	}

	/** Whether a mode of two states is in the second; looks at it as {@link #get} does. */
	public boolean isOn(Mode mode) {
		return get(mode) != 0;
	}

	/**
	 * A press of the mode's key: the next state, round to the first after the last. The first press of a mode that was
	 * never set nor looked at only sets the first state.
	 *
	 * @return the lang key of the line that tells the player the state it is in now
	 */
	public String next(Mode mode) {
		int state = modes.merge(mode, 0, (now, first) -> (now + 1) % mode.keys().size());
		return mode.keys().get(state);
	}

	/** Ticks left of the effect of the item with this id, shared by all the player's stacks of it; 0 or less = none. */
	public int duration(String itemId) {
		return durations.getOrDefault(itemId, 0);
	}

	/** Replaces what was left. */
	public void setDuration(String itemId, int ticks) {
		durations.put(itemId, ticks);
	}

	/** Ticks until an armour key answers again. */
	public int toggleCooldown() {
		return toggleCooldown;
	}

	public void setToggleCooldown(int ticks) {
		toggleCooldown = ticks;
	}

	/** Once per server tick. */
	void tickToggleCooldown() {
		if (toggleCooldown > 0) {
			toggleCooldown--;
		}
	}
}
