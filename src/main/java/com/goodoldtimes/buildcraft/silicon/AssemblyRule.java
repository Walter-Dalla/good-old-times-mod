package com.goodoldtimes.buildcraft.silicon;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The assembly table, free of any game class: the outputs the player planned, the one being
 * assembled now and the energy lasers handed to it. A recipe is a set of input kinds, an energy and
 * an output; it can be done when every input kind sits in some slot (counts are never compared).
 * <p>
 * Each tick, a current recipe that can no longer be done gives way to the next planned one that
 * can. Once the stored energy reaches the current recipe's, the energy drops to 0 (the surplus is
 * lost), one item of each input is taken from the first slot holding it, the output is handed out
 * and the next planned recipe that can be done becomes current. The energy has no cap and is kept
 * when no recipe is current.
 *
 * @param <K> the caller's item kind; only compared with {@link Object#equals}
 * @param <R> the caller's recipe key; only compared with {@link Object#equals}
 */
public final class AssemblyRule<K, R> {
	/** What one recipe asks: its input kinds and the energy, in MJ. */
	public record Spec<K>(List<K> inputs, int energy) {
		public Spec {
			inputs = List.copyOf(inputs);
		}
	}

	/** The table's slots, as the rule sees them. */
	public interface Slots<K> {
		int size();

		/** The kind of item in {@code slot}, or {@code null} when it is empty. */
		K kind(int slot);

		/** Takes one item out of {@code slot}, which holds at least one. */
		void removeOne(int slot);
	}

	private final Function<? super R, ? extends Spec<K>> recipes;
	private final List<R> planned = new ArrayList<>();
	private R current;
	private float energyStored;

	/**
	 * @param recipes the spec of a recipe key, or {@code null} when the key names no recipe now
	 *                (such a recipe can never be done)
	 */
	public AssemblyRule(Function<? super R, ? extends Spec<K>> recipes) {
		this.recipes = Objects.requireNonNull(recipes, "recipes");
	}

	/** Whether every input kind of {@code recipe} sits in some slot. An unknown recipe cannot be done. */
	public boolean canBeDone(R recipe, Slots<K> slots) {
		Spec<K> spec = recipe == null ? null : recipes.apply(recipe);
		if (spec == null) {
			return false;
		}
		for (K input : spec.inputs()) {
			if (firstSlotWith(input, slots) < 0) {
				return false;
			}
		}
		return true;
	}

	/** The recipes of {@code all} the slots allow, in the order of {@code all}. */
	public List<R> potentialOutputs(Collection<R> all, Slots<K> slots) {
		List<R> result = new ArrayList<>();
		for (R recipe : all) {
			if (canBeDone(recipe, slots)) {
				result.add(recipe);
			}
		}
		return result;
	}

	/** Adds what a laser hands over; there is no cap. */
	public void receiveLaserEnergy(float energy) {
		energyStored += energy;
	}

	/**
	 * One tick of the table.
	 *
	 * @param output takes the key of each recipe completed this tick
	 */
	public void tick(Slots<K> slots, Consumer<? super R> output) {
		if (current == null) {
			return;
		}
		if (!canBeDone(current, slots)) {
			setNextCurrentRecipe(slots);
			if (current == null) {
				return;
			}
		}
		Spec<K> spec = recipes.apply(current);
		if (spec == null || energyStored < spec.energy()) {
			return;
		}
		energyStored = 0.0F;
		if (!canBeDone(current, slots)) {
			return;
		}
		for (K input : spec.inputs()) {
			int slot = firstSlotWith(input, slots);
			if (slot >= 0) {
				slots.removeOne(slot);
			}
		}
		output.accept(current);
		setNextCurrentRecipe(slots);
	}

	/** {@code ratio} scaled by how far the stored energy got towards the current recipe's; 0 with no current recipe. */
	public float completionRatio(float ratio) {
		Spec<K> spec = current == null ? null : recipes.apply(current);
		if (spec == null) {
			return 0.0F;
		}
		return energyStored >= spec.energy() ? ratio : energyStored / spec.energy() * ratio;
	}

	public boolean isPlanned(R recipe) {
		return recipe != null && planned.contains(recipe);
	}

	public boolean isAssembling(R recipe) {
		return recipe != null && recipe.equals(current);
	}

	/**
	 * Marks {@code recipe} as planned, at the end of the plan. It becomes current unless a planned
	 * recipe already is, whether or not it can be done now.
	 */
	public void planOutput(R recipe) {
		if (recipe == null || isPlanned(recipe)) {
			return;
		}
		planned.add(recipe);
		if (!isAssembling(current) || !isPlanned(current)) {
			current = recipe;
		}
	}

	/** Takes {@code recipe} out of the plan; the first planned recipe left, if any, becomes current. */
	public void cancelPlanOutput(R recipe) {
		if (isAssembling(recipe)) {
			current = null;
		}
		planned.remove(recipe);
		if (!planned.isEmpty()) {
			current = planned.get(0);
		}
	}

	/** Empties the plan; the current recipe is left as it is. */
	public void cleanPlannedOutput() {
		planned.clear();
	}

	/**
	 * The first planned recipe after the current one that can be done, else the first planned
	 * recipe that can be done, else none.
	 */
	public void setNextCurrentRecipe(Slots<K> slots) {
		boolean takeNext = false;
		for (R recipe : planned) {
			if (recipe.equals(current)) {
				takeNext = true;
			} else if (takeNext && canBeDone(recipe, slots)) {
				current = recipe;
				return;
			}
		}
		for (R recipe : planned) {
			if (canBeDone(recipe, slots)) {
				current = recipe;
				return;
			}
		}
		current = null;
	}

	/** What the table does when a slot is set: with no current recipe, it looks for the next one. */
	public void slotSet(Slots<K> slots) {
		if (current == null) {
			setNextCurrentRecipe(slots);
		}
	}

	/** The planned recipes, in plan order (a copy). */
	public List<R> planned() {
		return List.copyOf(planned);
	}

	/** The recipe being assembled, or {@code null}. */
	public R current() {
		return current;
	}

	public float energyStored() {
		return energyStored;
	}

	/**
	 * Puts back what was saved. A saved current recipe that is not in {@code planned} is dropped, as
	 * is a repeated planned key.
	 */
	public void load(float energy, List<R> plannedKeys, R currentKey) {
		energyStored = energy;
		planned.clear();
		for (R recipe : plannedKeys) {
			if (recipe != null && !planned.contains(recipe)) {
				planned.add(recipe);
			}
		}
		current = planned.contains(currentKey) ? currentKey : null;
	}

	private static <K> int firstSlotWith(K kind, Slots<K> slots) {
		if (kind == null) {
			return -1;
		}
		for (int i = 0; i < slots.size(); i++) {
			if (kind.equals(slots.kind(i))) {
				return i;
			}
		}
		return -1;
	}
}
