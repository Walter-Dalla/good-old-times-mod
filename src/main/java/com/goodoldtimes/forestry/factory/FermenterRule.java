package com.goodoldtimes.forestry.factory;

import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;
import java.util.Map;

/**
 * The fermenter: turns a plant resource and a liquid into biomass, burning fertilizer. One resource
 * is a batch; each work step of a batch uses one burn step of the fertilizer.
 */
public final class FermenterRule {
	public static final int MIN_MJ = 5;
	public static final int MAX_MJ = 80;
	/** MJ one work step costs. */
	public static final int ACTIVATION_MJ = 80;
	public static final int CAPACITY_MJ = 500;

	/** Units each tank holds. */
	public static final int TANK_CAPACITY = 10000;

	public static final int SLOT_RESOURCE = 0;
	public static final int SLOT_FUEL = 1;
	public static final int SLOT_CAN_OUTPUT = 2;
	public static final int SLOT_CAN_INPUT = 3;
	public static final int SLOT_FILLED_INPUT = 4;
	public static final int SLOTS = 5;
	/** The answer of {@link #slotFor} for an item the machine refuses. */
	public static final int NO_SLOT = -1;

	/**
	 * A fertilizer.
	 *
	 * @param perStep units one work step ferments
	 * @param burn work steps one item lasts
	 */
	public record Fuel(int perStep, int burn) {}

	/** The fertilizers, by item id. */
	public static final Map<String, Fuel> FUELS = Map.of(
			"good-old-times:forestry_fertilizer", new Fuel(56, 200),
			"good-old-times:compost", new Fuel(48, 250),
			"good-old-times:mulch", new Fuel(48, 250));

	/**
	 * A recipe, already matched with a resource and a liquid.
	 *
	 * @param value units one resource ferments
	 * @param modifier units of product per unit fermented
	 * @param product fluid id
	 */
	public record Recipe(int value, float modifier, String product) {}

	/** The machine around the rule: its slots, the liquid containers and the recipes. */
	public interface Host {
		/** The id of the item in the slot, or null when it is empty. */
		String itemAt(int slot);

		/** Takes {@code count} items out of the slot. */
		void remove(int slot, int count);

		/** The fluid of a filled container item, or null when the item is none. */
		String fluidOf(String item);

		/** Whether the item is an empty container of some liquid. */
		boolean isEmptyContainer(String item);

		/** Empties the filled container of the slot into the tank, only when all of it fits. */
		void pour(int slot, Tank tank);

		/** Fills one empty container of {@code from} with the tank's liquid into {@code to}, if it can. */
		void bottle(int from, int to, Tank tank);

		/** The first recipe, by id, of the resource slot's item with this liquid, or null. */
		Recipe findRecipe(String fluid);

		/** Whether some recipe uses the item as its resource. */
		boolean isResource(String item);

		/** Whether some recipe uses the liquid. */
		boolean isRecipeFluid(String fluid);
	}

	private final Host host;
	private final Tank resourceTank = new Tank(TANK_CAPACITY);
	private final Tank productTank = new Tank(TANK_CAPACITY);
	/** The batch running, or null. Saved, so a load goes on with it. */
	private Recipe recipe;
	private int fermentationTime;
	private int fermentationTotalTime;
	private int fuelBurnTime;
	private int fuelTotalTime;
	private int fuelCurrentFerment;

	public FermenterRule(Host host) {
		this.host = host;
	}

	/** Every tick, without energy: the filled container in, then the empty one out. */
	public void update() {
		String filled = host.itemAt(SLOT_FILLED_INPUT);
		if (filled != null) {
			String fluid = host.fluidOf(filled);
			if (fluid != null && host.isRecipeFluid(fluid)) {
				host.pour(SLOT_FILLED_INPUT, resourceTank);
			}
		}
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
		if (recipe == null) {
			return startBatch();
		}
		if (fuelBurnTime <= 0) {
			return takeFuel();
		}
		if (resourceTank.amount() <= 0 || productTank.amount() >= TANK_CAPACITY) {
			return false;
		}
		fuelBurnTime--;
		if (fermentationTime <= 0) {
			return false;
		}
		resourceTank.setAmount(Math.max(0, resourceTank.amount() - fuelCurrentFerment));
		fermentationTime -= fuelCurrentFerment;
		// The tank takes what fits; the rest of the product is lost.
		productTank.fill(recipe.product(), Math.round(fuelCurrentFerment * recipe.modifier()), true);
		if (fermentationTime <= 0) {
			recipe = null;
		}
		return true;
	}

	private boolean startBatch() {
		boolean canMatch = host.itemAt(SLOT_RESOURCE) != null && resourceTank.amount() > 0;
		recipe = canMatch ? host.findRecipe(resourceTank.fluid()) : null;
		fermentationTime = fermentationTotalTime = recipe == null ? 0 : recipe.value();
		if (recipe == null) {
			return false;
		}
		host.remove(SLOT_RESOURCE, 1);
		return true;
	}

	private boolean takeFuel() {
		String item = host.itemAt(SLOT_FUEL);
		Fuel fuel = item == null ? null : FUELS.get(item);
		fuelBurnTime = fuelTotalTime = fuel == null ? 0 : fuel.burn();
		fuelCurrentFerment = fuel == null ? 0 : fuel.perStep();
		if (fuel == null) {
			return false;
		}
		host.remove(SLOT_FUEL, 1);
		return true;
	}

	/** The slot automation puts the item in, or {@link #NO_SLOT}. */
	public int slotFor(String item) {
		if (FUELS.containsKey(item)) {
			return SLOT_FUEL;
		}
		if (host.isResource(item)) {
			return SLOT_RESOURCE;
		}
		if (host.isEmptyContainer(item)) {
			return SLOT_CAN_INPUT;
		}
		String fluid = host.fluidOf(item);
		return fluid != null && host.isRecipeFluid(fluid) ? SLOT_FILLED_INPUT : NO_SLOT;
	}

	/** Whether automation may take from the slot. */
	public static boolean canExtract(int slot) {
		return slot == SLOT_CAN_OUTPUT;
	}

	/**
	 * For loading: the saved values, as they are. The tanks are loaded through their setters.
	 *
	 * @param batch the recipe of the batch running ({@link #batch()}), or null for none; its resource
	 *     is already used up
	 */
	public void restore(Recipe batch, int fermentationTime, int fermentationTotalTime, int fuelBurnTime,
			int fuelTotalTime, int fuelCurrentFerment) {
		this.recipe = batch;
		this.fermentationTime = fermentationTime;
		this.fermentationTotalTime = fermentationTotalTime;
		this.fuelBurnTime = fuelBurnTime;
		this.fuelTotalTime = fuelTotalTime;
		this.fuelCurrentFerment = fuelCurrentFerment;
	}

	public Tank resourceTank() {
		return resourceTank;
	}

	public Tank productTank() {
		return productTank;
	}

	/**
	 * The recipe of the batch running, or null. To save: its modifier and its product; its value is
	 * {@link #fermentationTotalTime()}.
	 */
	public Recipe batch() {
		return recipe;
	}

	/** Units left to ferment of the batch. */
	public int fermentationTime() {
		return fermentationTime;
	}

	/** Units the batch had when it started (for the screen). */
	public int fermentationTotalTime() {
		return fermentationTotalTime;
	}

	/** Work steps left of the fertilizer burning. */
	public int fuelBurnTime() {
		return fuelBurnTime;
	}

	/** Work steps the fertilizer burning had when it was taken (for the screen). */
	public int fuelTotalTime() {
		return fuelTotalTime;
	}

	/** Units each work step ferments with the fertilizer burning. */
	public int fuelCurrentFerment() {
		return fuelCurrentFerment;
	}
}
