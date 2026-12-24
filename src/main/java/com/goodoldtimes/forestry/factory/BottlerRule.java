package com.goodoldtimes.forestry.factory;

import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;
import com.goodoldtimes.forestry.factory.LiquidContainers.Row;

/**
 * The bottler: fills empty containers from its tank, {@link Row#steps} work steps each. The filled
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
	/** Work steps of most containers; only those of {@link LiquidContainers#BOTTLED} take another number. */
	public static final int STEPS = LiquidContainers.STEPS;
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

		/** The fluid of which a filled container in the slot can pour {@link LiquidContainers#UNITS} units, or null when none can. */
		String fluidIn(int slot);

		/** The tank took the container in the slot: leave what is left of it, or use it up. */
		void emptyContainer(int slot);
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
		return LiquidContainers.isBottled(id);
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
		String fluid = host.fluidIn(INPUT_SLOT);
		if (fluid != null && fill(fluid, LiquidContainers.UNITS, false) >= LiquidContainers.UNITS) {
			fill(fluid, LiquidContainers.UNITS, true);
			host.emptyContainer(INPUT_SLOT);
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
		Row found = LiquidContainers.bottledByEmpty(host.itemAt(EMPTY_SLOT), tank.fluid());
		if (found != null && tank.amount() < found.units()) {
			found = null;
		}
		if (found != recipe) {
			recipe = found;
			resetTimes();
		}
	}

	private void resetTimes() {
		fillingTime = fillingTotalTime = recipe == null ? 0 : recipe.steps();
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
	 * For loading: the saved values, as they are. The container under way goes on from its saved
	 * count; the next {@link #update} starts the count again only if there is something else to fill.
	 *
	 * @param filling what {@link #filling} answered when saved, or null
	 * @param pendingProduct the filled container waiting for the product slot, or null
	 */
	public void restore(String fluid, int amount, String filling, int fillingTime, int fillingTotalTime,
			String pendingProduct) {
		tank.setFluid(fluid);
		tank.setAmount(amount);
		this.pendingProduct = pendingProduct;
		recipe = fillingTime > 0 ? LiquidContainers.bottledByFilled(filling) : null;
		if (recipe == null) {
			resetTimes();
		} else {
			this.fillingTime = fillingTime;
			this.fillingTotalTime = fillingTotalTime;
		}
	}

	public Tank tank() {
		return tank;
	}

	/** The filled form of the container under way, or null when there is nothing to fill. */
	public String filling() {
		return recipe == null ? null : recipe.filled();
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
