package com.goodoldtimes.forestry.factory;

import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;
import com.goodoldtimes.forestry.factory.LiquidContainers.Emptied;
import com.goodoldtimes.forestry.factory.LiquidContainers.Row;

/**
 * The bottler: fills empty containers from its tank, {@link #STEPS} work steps each. The filled
 * container waits as pending while the product slot does not take it.
 */
public final class BottlerRule {
	/** Least MJ taken from one delivery. */
	public static final int MIN_MJ = 5;
	/** Most MJ taken from one delivery. */
	public static final int MAX_MJ = 30;
	/** MJ one work step uses. */
	public static final int ACTIVATION_MJ = 30;
	/** Most MJ stored. */
	public static final int CAPACITY_MJ = 100;
	/** Units the tank holds. */
	public static final int TANK_CAPACITY = 10000;
	/** Work steps per container. */
	public static final int STEPS = 5;
	/** The slot of empty containers. */
	public static final int EMPTY_SLOT = 0;
	/** The slot of the filled product. */
	public static final int PRODUCT_SLOT = 1;
	/** The slot of filled containers poured into the tank. */
	public static final int INPUT_SLOT = 2;

	/** The machine's slots. A bottle of water goes by {@link LiquidContainers#WATER_BOTTLE}. */
	public interface Host {
		/** The id of the item in the slot, or null when it is empty. */
		String itemAt(int slot);

		/** How many items the slot holds. */
		int countAt(int slot);

		/** How many of this item one slot holds. */
		int limitOf(String id);

		/** Adds to a slot that is empty or holds the same item. */
		void add(int slot, String id, int count);

		void remove(int slot, int count);
	}

	private final Host host;
	private final Tank tank = new Tank(TANK_CAPACITY);
	private Row recipe;
	private int fillingTime;
	private int fillingTotalTime;
	private String pendingProduct;

	public BottlerRule(Host host) {
		this.host = host;
	}

	/** Whether automation may put this item in {@link #EMPTY_SLOT}. */
	public static boolean acceptsEmpty(String id) {
		return LiquidContainers.isEmpty(id);
	}

	/** Whether the tank takes this liquid: some container holds it. */
	public static boolean acceptsFluid(String id) {
		return LiquidContainers.holds(id);
	}

	/**
	 * Liquid offered by a pipe.
	 *
	 * @param doFill false only asks: the tank does not change
	 * @return the units taken
	 */
	public int fill(String id, int units, boolean doFill) {
		return acceptsFluid(id) ? tank.fill(id, units, doFill) : 0;
	}

	/** Every tick, without energy: pours the input slot into the tank and looks up what to fill. */
	public void update() {
		// Every liquid of the table can be bottled, so any filled container may pour.
		Row input = LiquidContainers.byFilled(host.itemAt(INPUT_SLOT));
		if (input != null) {
			Emptied emptied = LiquidContainers.replenish(input, tank);
			if (emptied.poured()) {
				host.remove(INPUT_SLOT, 1);
				if (emptied.left() != null) {
					host.add(INPUT_SLOT, emptied.left(), 1);
				}
			}
		}
		checkRecipe();
	}

	/** One work step. Only a step that answers true uses {@link #ACTIVATION_MJ}. */
	public boolean work() {
		if (pendingProduct != null) {
			tryAddPending();
			return false;
		}
		if (recipe == null || fillingTime <= 0) {
			return false;
		}
		fillingTime--;
		if (fillingTime > 0) {
			return true;
		}
		pendingProduct = recipe.filled();
		host.remove(EMPTY_SLOT, 1);
		tank.setAmount(Math.max(0, tank.amount() - recipe.units()));
		checkRecipe();
		resetTimes();
		tryAddPending();
		return true;
	}

	/** A change of container or liquid, or the end of either, starts the count again. */
	private void checkRecipe() {
		Row found = LiquidContainers.byEmpty(host.itemAt(EMPTY_SLOT), tank.fluid());
		if (found != null && tank.amount() < found.units()) {
			found = null;
		}
		if (found != recipe) {
			recipe = found;
			resetTimes();
		}
	}

	private void resetTimes() {
		fillingTime = fillingTotalTime = recipe == null ? 0 : STEPS;
	}

	private void tryAddPending() {
		String there = host.itemAt(PRODUCT_SLOT);
		if (there == null || there.equals(pendingProduct)
				&& host.countAt(PRODUCT_SLOT) < host.limitOf(pendingProduct)) {
			host.add(PRODUCT_SLOT, pendingProduct, 1);
			pendingProduct = null;
		}
	}

	/**
	 * For loading, after the slots are loaded. As the original, the machine looks up at once what
	 * to fill, so a container under way starts its count again.
	 *
	 * @param pendingProduct the filled container waiting for the product slot, or null
	 */
	public void restore(String fluid, int amount, int fillingTime, int fillingTotalTime, String pendingProduct) {
		tank.setFluid(fluid);
		tank.setAmount(amount);
		this.fillingTime = fillingTime;
		this.fillingTotalTime = fillingTotalTime;
		this.pendingProduct = pendingProduct;
		recipe = null;
		checkRecipe();
	}

	public Tank tank() {
		return tank;
	}

	/** Work steps left for the container under way. */
	public int fillingTime() {
		return fillingTime;
	}

	/** Work steps of the container under way when it started (for the screen). */
	public int fillingTotalTime() {
		return fillingTotalTime;
	}

	/** The filled container waiting for the product slot, or null. */
	public String pendingProduct() {
		return pendingProduct;
	}
}
