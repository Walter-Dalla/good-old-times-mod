package com.goodoldtimes.buildcraft.factory;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * The refinery, free of any game class: two input slots and a result slot of
 * {@link #SLOT_CAPACITY} units each, a filter per input slot, an MJ store and the animation
 * counters the renderer reads. Each tick it looks for a recipe the inputs match and, when the
 * store holds the recipe's MJ and the recipe's delay has passed, turns one batch of inputs into
 * the result.
 *
 * @param <F> the caller's fluid; only compared with {@link Object#equals}
 */
public final class RefineryRule<F> {
	/** Units each slot holds; a unit is a thousandth of a bucket. */
	public static final int SLOT_CAPACITY = 4000;
	/** MJ asked of power pipes while a recipe can run. */
	public static final int POWER_REQUEST = 25;
	/** Animation counter value past which the stage wraps back. */
	static final int STAGE_WRAP = 300;
	/** Where the stage goes when it wraps. */
	static final int STAGE_RESTART = 100;

	/** One slot: a fluid (or none) and the units held. */
	public static final class Slot<F> {
		private F fluid;
		private int amount;

		/** The fluid held, or {@code null} when the slot is empty. */
		public F fluid() {
			return amount == 0 ? null : fluid;
		}

		public int amount() {
			return amount;
		}

		/** For loading: with no fluid the slot reads empty. */
		public void set(F fluid, int amount) {
			this.fluid = fluid;
			this.amount = fluid == null ? 0 : Math.max(0, Math.min(amount, SLOT_CAPACITY));
		}

		/** Takes what fits when empty or holding the same fluid. */
		int fill(F offered, int quantity, boolean doFill) {
			if (amount != 0 && !Objects.equals(fluid, offered)) {
				return 0;
			}
			int used = Math.min(quantity, SLOT_CAPACITY - amount);
			if (doFill && used > 0) {
				fluid = offered;
				amount += used;
			}
			return used;
		}

		boolean holds(F wanted, int quantity) {
			return amount >= quantity && amount > 0 && Objects.equals(fluid, wanted);
		}
	}

	/** What leaves the result slot: the fluid (or {@code null}) and the units. */
	public record Drained<F>(F fluid, int amount) {
	}

	private final List<RefineryRecipe<F>> recipes;
	private final MjBuffer store = new MjBuffer(25, 25, 25, 1000, 0, MjBuffer.DEFAULT_LOSS_PERIOD);
	private final Slot<F> slot1 = new Slot<>();
	private final Slot<F> slot2 = new Slot<>();
	private final Slot<F> result = new Slot<>();
	private final List<F> filters = Arrays.asList(null, null);
	private float animationSpeed = 1.0F;
	private int animationStage;
	private long batchMark;
	private boolean active;

	/** @param recipes the recipes, matched in list order */
	public RefineryRule(List<RefineryRecipe<F>> recipes) {
		this.recipes = List.copyOf(recipes);
	}

	/** The MJ store; it never loses energy over time. */
	public MjBuffer store() {
		return store;
	}

	public Slot<F> slot1() {
		return slot1;
	}

	public Slot<F> slot2() {
		return slot2;
	}

	public Slot<F> result() {
		return result;
	}

	/**
	 * The filter of an input slot.
	 *
	 * @param index 0 for the first input slot, 1 for the second
	 * @return the fluid, or {@code null} when unset
	 */
	public F filter(int index) {
		return filters.get(index);
	}

	/** Sets or clears ({@code null}) the filter of an input slot (0 or 1). */
	public void setFilter(int index, F fluid) {
		filters.set(index, fluid);
	}

	/**
	 * Fills the input slots. With no filter set, the first slot takes first and the second takes
	 * the rest; with any filter set, only the slots whose filter is that fluid take it.
	 *
	 * @param doFill false only asks: nothing changes
	 * @return the units taken (or that would be taken)
	 */
	public int fill(F fluid, int quantity, boolean doFill) {
		Objects.requireNonNull(fluid, "fluid");
		int used = 0;
		boolean unfiltered = filters.get(0) == null && filters.get(1) == null;
		if (unfiltered || fluid.equals(filters.get(0))) {
			used += slot1.fill(fluid, quantity, doFill);
		}
		if (unfiltered || fluid.equals(filters.get(1))) {
			used += slot2.fill(fluid, quantity - used, doFill);
		}
		return used;
	}

	/**
	 * Takes from the result slot only.
	 *
	 * @param doEmpty false only asks: nothing changes
	 */
	public Drained<F> empty(int maxQuantity, boolean doEmpty) {
		F fluid = result.fluid();
		int given = Math.min(maxQuantity, result.amount);
		if (doEmpty) {
			result.amount -= given;
		}
		return new Drained<>(given == 0 ? null : fluid, given);
	}

	/** Whether a recipe matched last tick and its result fits. */
	public boolean active() {
		return active;
	}

	/** MJ asked of power pipes: {@link #POWER_REQUEST} while active, else 0. */
	public int powerRequest() {
		return active ? POWER_REQUEST : 0;
	}

	/**
	 * One server tick.
	 *
	 * @param worldTime the world's game time, for the recipe's delay
	 */
	public void tick(long worldTime) {
		active = false;
		RefineryRecipe<F> recipe = RefineryRecipe.find(recipes, slot1.fluid, slot1.amount, slot2.fluid, slot2.amount);
		if (recipe == null
				|| (result.amount != 0 && !Objects.equals(result.fluid, recipe.result()))
				|| result.amount + recipe.resultAmount() > SLOT_CAPACITY) {
			decreaseAnimation();
		} else {
			active = true;
			if (store.stored() >= recipe.energy()) {
				increaseAnimation();
				if (delayPassed(worldTime, recipe.delay())) {
					if (contains(recipe.input1(), recipe.amount1()) && contains(recipe.input2(), recipe.amount2())) {
						float used = store.use(recipe.energy(), recipe.energy(), true);
						if (used != 0 && consume(recipe.input1(), recipe.amount1())
								&& consume(recipe.input2(), recipe.amount2())) {
							result.fluid = recipe.result();
							result.amount += recipe.resultAmount();
						}
					} else {
						decreaseAnimation();
					}
				}
			} else {
				decreaseAnimation();
			}
		}
		store.tick(worldTime);
	}

	/** True when {@code delay} ticks passed since the last batch mark; a time before the mark moves it back. */
	private boolean delayPassed(long worldTime, int delay) {
		if (worldTime < batchMark) {
			batchMark = worldTime;
			return false;
		}
		if (batchMark + delay <= worldTime) {
			batchMark = worldTime;
			return true;
		}
		return false;
	}

	private boolean contains(F fluid, int quantity) {
		return fluid == null || slot1.holds(fluid, quantity) || slot2.holds(fluid, quantity);
	}

	private boolean consume(F fluid, int quantity) {
		if (fluid == null) {
			return true;
		}
		Slot<F> from = slot1.holds(fluid, quantity) ? slot1 : slot2.holds(fluid, quantity) ? slot2 : null;
		if (from == null) {
			return false;
		}
		from.amount -= quantity;
		return true;
	}

	public float animationSpeed() {
		return animationSpeed;
	}

	public int animationStage() {
		return animationStage;
	}

	/** For loading the saved animation counters. */
	public void setAnimation(float speed, int stage) {
		this.animationSpeed = speed;
		this.animationStage = stage;
	}

	/** The client's own step of the animation, run every tick on the client only. */
	public void simpleAnimationIterate() {
		if (animationSpeed > 1.0F) {
			advanceStage();
		} else if (animationStage > 0) {
			animationStage--;
		}
	}

	void increaseAnimation() {
		if (animationSpeed < 2.0F) {
			animationSpeed = 2.0F;
		} else if (animationSpeed <= 5.0F) {
			animationSpeed = (float) (animationSpeed + 0.1);
		}
		advanceStage();
	}

	void decreaseAnimation() {
		if (animationSpeed >= 1.0F) {
			animationSpeed = (float) (animationSpeed - 0.1);
			advanceStage();
		} else if (animationStage > 0) {
			animationStage--;
		}
	}

	private void advanceStage() {
		animationStage = (int) (animationStage + animationSpeed);
		if (animationStage > STAGE_WRAP) {
			animationStage = STAGE_RESTART;
		}
	}
}
