package com.goodoldtimes.ee2.charge;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.Ee2Components;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;

/**
 * How an item of Equivalent Exchange 2 gains and loses charge. The charge key raises a goal, one
 * level per press; in any slot of the player's inventory the item then climbs to it, ten counting
 * ticks and the level on the eleventh. {@code max} is always the item's highest level; an item
 * with 0 cannot be charged and nothing here changes it.
 */
public final class ChargeRule {
	/** Ticks counted, each with its sound, before the tick that raises the level. */
	public static final int COUNTED_TICKS = 10;

	/** The charge of one item: the level it has, the level it climbs to and the ticks counted for the next. */
	public record State(int level, int goal, int ticks) {
		public static final State EMPTY = new State(0, 0, 0);
	}

	/** The sounds of charging. */
	public enum Sound {
		/** One counting tick. */
		TICK,
		/** A level was reached. */
		FLASH,
		/** The charge was lowered. */
		BREAK
	}

	/** A sound due now. */
	public record Cue(Sound sound, float volume, float pitch) {
	}

	/** What an action leaves: the new state and the sound due, null for none. */
	public record Step(State state, @Nullable Cue cue) {
	}

	private ChargeRule() {
	}

	/** The charge key: the goal goes up by one, unless the item is full or already climbing to its maximum. */
	public static State raiseGoal(State state, int max) {
		if (max <= 0 || state.level >= max || state.goal >= max) {
			return state;
		}
		return new State(state.level, state.goal + 1, state.ticks);
	}

	/** One game tick in the player's inventory. The pitch rises with the charge the item had before it. */
	public static Step tick(State state, int max) {
		if (max <= 0 || state.level >= state.goal) {
			return new Step(state, null);
		}
		float pitch = 0.5F + fill(state, max);
		if (state.ticks < COUNTED_TICKS) {
			return new Step(new State(state.level, state.goal, state.ticks + 1), new Cue(Sound.TICK, 1.0F, pitch));
		}
		return new Step(new State(state.level + 1, state.goal, 0), new Cue(Sound.FLASH, 1.0F, pitch));
	}

	/** The charge key while sneaking: one level less and no climb left. It sounds at level 0 too. */
	public static Step uncharge(State state, int max) {
		if (max <= 0) {
			return new Step(state, null);
		}
		int level = Math.max(0, state.level - 1);
		return new Step(new State(level, Math.min(state.goal, level), 0), new Cue(Sound.BREAK, 0.5F, 0.5F + (float) level / max));
	}

	/** How full the item's bar is, 0 to just under 1: ten parts per level, one per tick counted, of {@code 10 max + 1}. */
	public static float fill(State state, int max) {
		return max <= 0 ? 0.0F : (float) (state.level * 10 + state.ticks) / (max * 10 + 1);
	}

	/** The charge level of {@code stack}. */
	public static int level(ItemStack stack) {
		return stack.getOrDefault(Ee2Components.CHARGE, 0);
	}

	/** The whole charge of {@code stack}. */
	public static State state(ItemStack stack) {
		return new State(level(stack), stack.getOrDefault(Ee2Components.CHARGE_GOAL, 0), stack.getOrDefault(Ee2Components.CHARGE_TICKS, 0));
	}

	/** {@link #raiseGoal} on {@code stack}. */
	public static void raiseGoalOf(ItemStack stack, int max) {
		write(stack, raiseGoal(state(stack), max));
	}

	/** {@link #tick} on {@code stack}, once per server tick from the item's inventory tick; the sound to play, null for none. */
	public static @Nullable Cue tickStack(ItemStack stack, int max) {
		return apply(stack, tick(state(stack), max));
	}

	/** {@link #uncharge} on {@code stack}; the sound to play, null for none. */
	public static @Nullable Cue unchargeStack(ItemStack stack, int max) {
		return apply(stack, uncharge(state(stack), max));
	}

	private static @Nullable Cue apply(ItemStack stack, Step step) {
		write(stack, step.state);
		return step.cue;
	}

	private static void write(ItemStack stack, State state) {
		write(stack, Ee2Components.CHARGE, state.level);
		write(stack, Ee2Components.CHARGE_GOAL, state.goal);
		write(stack, Ee2Components.CHARGE_TICKS, state.ticks);
	}

	/** A zero is no component, so that an item with no charge left is again equal to a new one. */
	private static void write(ItemStack stack, DataComponentType<Integer> type, int value) {
		if (value == 0) {
			stack.remove(type);
		} else {
			stack.set(type, value);
		}
	}
}
