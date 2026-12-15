package com.goodoldtimes.forestry.factory;

import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;
import java.util.List;
import java.util.Objects;
import java.util.function.IntFunction;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;

/**
 * The squeezer: presses the items of its nine input slots into a liquid, sometimes leaving a
 * remnant. Product that does not fit stays pending and stops the machine.
 */
public final class SqueezerRule {
	public static final int MIN_MJ = 5;
	public static final int MAX_MJ = 25;
	/** MJ one work step costs. */
	public static final int ACTIVATION_MJ = 25;
	public static final int CAPACITY_MJ = 100;

	/** Units the product tank holds. */
	public static final int TANK_CAPACITY = 10000;

	/** The input slots are 0 to 8. */
	public static final int INPUT_SLOTS = 9;
	public static final int SLOT_REMNANT = 9;
	public static final int SLOT_CAN_INPUT = 10;
	public static final int SLOT_CAN_OUTPUT = 11;
	public static final int SLOTS = 12;

	/** One ingredient: which item ids it takes and how many items. */
	public record Ingredient(Predicate<String> item, int count) {}

	/** Units of a liquid. */
	public record Liquid(String fluid, int amount) {}

	/** Items a recipe may leave. */
	public record Remnant(String item, int count) {}

	/**
	 * A recipe.
	 *
	 * @param id the recipe's own id: two lookups that answer the same id are the same recipe, so the
	 *     countdown goes on
	 * @param time work steps
	 * @param remnant null for none
	 * @param chance percent (0 to 100) of leaving the remnant
	 */
	public record Recipe(String id, List<Ingredient> ingredients, int time, Liquid liquid,
			Remnant remnant, int chance) {
		public Recipe {
			ingredients = List.copyOf(ingredients);
		}

		/**
		 * Whether each ingredient is in some single slot in the needed count, as the original: two
		 * stacks of one are not a stack of two.
		 *
		 * @param slots how many slots to look at
		 * @param items the item id of a slot, or null when it is empty
		 * @param counts the item count of a slot
		 */
		public boolean matches(int slots, IntFunction<String> items, IntUnaryOperator counts) {
			for (Ingredient ingredient : ingredients) {
				boolean found = false;
				for (int slot = 0; slot < slots && !found; slot++) {
					String item = items.apply(slot);
					found = item != null && counts.applyAsInt(slot) >= ingredient.count()
							&& ingredient.item().test(item);
				}
				if (!found) {
					return false;
				}
			}
			return true;
		}
	}

	/** The machine around the rule: its slots, the liquid containers, the recipes and the dice. */
	public interface Host {
		/** The id of the item in the slot, or null when it is empty. */
		String itemAt(int slot);

		/** The item count of the slot. */
		int countAt(int slot);

		/** Takes {@code count} items out of the slot. */
		void remove(int slot, int count);

		/** Puts all the items in the slot, or none when they do not all fit; answers whether it did. */
		boolean add(int slot, String item, int count);

		/** Whether the item is an empty container of some liquid. */
		boolean isEmptyContainer(String item);

		/** Fills one empty container of {@code from} with the tank's liquid into {@code to}, if it can. */
		void bottle(int from, int to, Tank tank);

		/** The first recipe, by id, that matches the input slots, or null. */
		Recipe findRecipe();

		/** A random number from 0 to {@code bound - 1}. */
		int random(int bound);
	}

	private final Host host;
	private final Tank productTank = new Tank(TANK_CAPACITY);
	private Recipe recipe;
	/** The id of the recipe the countdown belongs to, or null. Saved, so a load goes on with it. */
	private String recipeId;
	private int productionTime;
	private int timePerItem;
	private Liquid pendingLiquid;
	private Remnant pendingRemnant;

	public SqueezerRule(Host host) {
		this.host = host;
	}

	/** Every tick, without energy: the recipe looked up, then the empty container out. */
	public void update() {
		checkRecipe();
		if (host.itemAt(SLOT_CAN_INPUT) != null) {
			host.bottle(SLOT_CAN_INPUT, SLOT_CAN_OUTPUT, productTank);
		}
	}

	/**
	 * One work step.
	 *
	 * @return whether it did something, so it costs {@link #ACTIVATION_MJ}
	 */
	public boolean work() {
		tryAddPending();
		if (pendingLiquid != null || pendingRemnant != null) {
			return false;
		}
		if (recipe == null || productionTime <= 0) {
			return false;
		}
		productionTime--;
		if (productionTime > 0) {
			return true;
		}
		pendingLiquid = recipe.liquid();
		if (recipe.remnant() != null && host.random(100) < recipe.chance()) {
			pendingRemnant = recipe.remnant();
		}
		removeIngredients(recipe.ingredients());
		startRecipe(host.findRecipe());
		tryAddPending();
		return true;
	}

	private void checkRecipe() {
		Recipe found = host.findRecipe();
		if (Objects.equals(recipeId, found == null ? null : found.id())) {
			recipe = found;
		} else {
			startRecipe(found);
		}
	}

	private void startRecipe(Recipe found) {
		recipe = found;
		recipeId = found == null ? null : found.id();
		productionTime = timePerItem = recipe == null ? 0 : recipe.time();
	}

	/** The liquid first; the remnant only in a try that did not finish the liquid. */
	private void tryAddPending() {
		if (pendingLiquid != null) {
			int used = productTank.fill(pendingLiquid.fluid(), pendingLiquid.amount(), true);
			int left = pendingLiquid.amount() - used;
			if (left <= 0) {
				pendingLiquid = null;
				return;
			}
			pendingLiquid = new Liquid(pendingLiquid.fluid(), left);
		}
		if (pendingRemnant != null
				&& host.add(SLOT_REMNANT, pendingRemnant.item(), pendingRemnant.count())) {
			pendingRemnant = null;
		}
	}

	/**
	 * Uses the ingredients up, slot by slot. A stack smaller than its ingredient's count is used up
	 * and a later one still gives the whole count, as the original.
	 */
	private void removeIngredients(List<Ingredient> ingredients) {
		int[] removed = new int[ingredients.size()];
		for (int slot = 0; slot < INPUT_SLOTS; slot++) {
			for (int i = 0; i < removed.length && host.itemAt(slot) != null; i++) {
				Ingredient ingredient = ingredients.get(i);
				if (removed[i] < ingredient.count() && ingredient.item().test(host.itemAt(slot))) {
					int used = Math.min(host.countAt(slot), ingredient.count());
					host.remove(slot, used);
					removed[i] += used;
				}
			}
		}
	}

	/** What is left of the countdown on a scale; the whole scale when there is no countdown. */
	public int progress(int scale) {
		return timePerItem == 0 ? scale : productionTime * scale / timePerItem;
	}

	/** Whether automation may put the item in the slot: empty containers apart from the rest. */
	public boolean canInsert(int slot, String item) {
		return host.isEmptyContainer(item) ? slot == SLOT_CAN_INPUT : slot >= 0 && slot < INPUT_SLOTS;
	}

	/** Whether automation may take from the slot now: the remnant only while no can is out. */
	public boolean canExtract(int slot) {
		return slot == SLOT_CAN_OUTPUT
				|| slot == SLOT_REMNANT && host.itemAt(SLOT_CAN_OUTPUT) == null;
	}

	/**
	 * For loading: the saved values, as they are. The tank is loaded through its setters.
	 *
	 * @param recipeId the recipe the countdown belongs to, or null for none: when the first
	 *     {@link #update} still finds it, the countdown goes on
	 * @param pendingLiquid null for none
	 * @param pendingRemnant null for none
	 */
	public void restore(String recipeId, int productionTime, int timePerItem, Liquid pendingLiquid,
			Remnant pendingRemnant) {
		this.recipe = null;
		this.recipeId = recipeId;
		this.productionTime = productionTime;
		this.timePerItem = timePerItem;
		this.pendingLiquid = pendingLiquid;
		this.pendingRemnant = pendingRemnant;
	}

	public Tank productTank() {
		return productTank;
	}

	/** The id of the recipe the countdown belongs to, or null. */
	public String recipeId() {
		return recipeId;
	}

	/** Work steps left of the recipe. */
	public int productionTime() {
		return productionTime;
	}

	/** Work steps of the recipe found, 0 without one. */
	public int timePerItem() {
		return timePerItem;
	}

	/** Liquid made that still waits for room in the tank, or null. */
	public Liquid pendingLiquid() {
		return pendingLiquid;
	}

	/** Remnant made that still waits for its slot, or null. */
	public Remnant pendingRemnant() {
		return pendingRemnant;
	}
}
