package com.goodoldtimes.forestry.factory;

import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;
import com.goodoldtimes.forestry.factory.LiquidContainers.Row;

/**
 * The rain tank: gathers water while it rains on it and fills containers with it. Water and empty
 * container leave when a fill starts; the filled container comes {@link #STEPS} work steps later.
 */
public final class RainTankRule {
	/** Least MJ taken from one delivery. */
	public static final int MIN_MJ = 5;
	/** Most MJ taken from one delivery. */
	public static final int MAX_MJ = 30;
	/** MJ one work step uses. */
	public static final int ACTIVATION_MJ = 30;
	/** Most MJ stored. */
	public static final int CAPACITY_MJ = 100;
	/** Units the tank holds. */
	public static final int TANK_CAPACITY = 30000;
	/** Units of rain per tick. */
	public static final int RAIN_PER_TICK = 10;
	/** Work steps of a fill, after the one that starts it. */
	public static final int STEPS = 10;
	/** The slot of empty containers. */
	public static final int EMPTY_SLOT = 0;
	/** The slot of the filled product. */
	public static final int PRODUCT_SLOT = 1;
	/** The only liquid of the tank. */
	public static final String WATER = "minecraft:water";

	/** Why the tank gathers no rain. The names are contract: the screen's errors match them. */
	public enum Status {
		OK, INVALID_BIOME, NO_SKY, NOT_RAINING
	}

	/** The machine's slots and sky. A bottle of water goes by {@link LiquidContainers#WATER_BOTTLE}. */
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

		/** Whether rain ever falls at the machine. */
		boolean canRain();

		/** Whether nothing covers the machine. */
		boolean openSky();

		/** Whether it rains now. */
		boolean raining();
	}

	private final Host host;
	private final Tank tank = new Tank(TANK_CAPACITY);
	private Status status = Status.OK;
	private int fillingTime;
	private int fillingTotalTime;
	private String usedEmpty;
	private String pendingProduct;

	public RainTankRule(Host host) {
		this.host = host;
	}

	/** Whether automation may put this item in {@link #EMPTY_SLOT}: an empty container for water. */
	public static boolean acceptsEmpty(String id) {
		return LiquidContainers.byEmpty(id, WATER) != null;
	}

	/**
	 * Liquid offered by a pipe: only water.
	 *
	 * @param doFill false only asks: the tank does not change
	 * @return the units taken
	 */
	public int fill(String id, int units, boolean doFill) {
		return WATER.equals(id) ? tank.fill(id, units, doFill) : 0;
	}

	/** Every tick, without energy: gathers rain, or says why not. */
	public void update() {
		if (!host.canRain()) {
			status = Status.INVALID_BIOME;
		} else if (!host.openSky()) {
			status = Status.NO_SKY;
		} else if (!host.raining()) {
			status = Status.NOT_RAINING;
		} else {
			tank.fill(WATER, RAIN_PER_TICK, true);
			status = Status.OK;
		}
	}

	/** One work step, in any weather. Only a step that answers true uses {@link #ACTIVATION_MJ}. */
	public boolean work() {
		if (pendingProduct != null) {
			if (!productFits(pendingProduct)) {
				return false;
			}
			host.add(PRODUCT_SLOT, pendingProduct, 1);
			pendingProduct = null;
			return true;
		}
		if (fillingTime > 0) {
			fillingTime--;
			if (fillingTime == 0) {
				finish();
			}
			return true;
		}
		if (start()) {
			return true;
		}
		usedEmpty = null;
		return false;
	}

	private boolean start() {
		Row row = LiquidContainers.byEmpty(host.itemAt(EMPTY_SLOT), WATER);
		if (row == null || !productFits(row.filled()) || tank.amount() < row.units()) {
			return false;
		}
		tank.setAmount(tank.amount() - row.units());
		host.remove(EMPTY_SLOT, 1);
		fillingTime = fillingTotalTime = STEPS;
		usedEmpty = row.empty();
		return true;
	}

	private void finish() {
		Row row = LiquidContainers.byEmpty(usedEmpty, WATER);
		if (row == null) {
			return;
		}
		if (productFits(row.filled())) {
			host.add(PRODUCT_SLOT, row.filled(), 1);
		} else {
			pendingProduct = row.filled();
		}
	}

	private boolean productFits(String filled) {
		String there = host.itemAt(PRODUCT_SLOT);
		return there == null || there.equals(filled) && host.countAt(PRODUCT_SLOT) < host.limitOf(filled);
	}

	/**
	 * For loading: the saved values, as they are. The status is not saved, the next tick tells it.
	 *
	 * @param usedEmpty the empty container of the fill under way, or null
	 * @param pendingProduct the filled container waiting for the product slot, or null
	 */
	public void restore(int amount, int fillingTime, int fillingTotalTime, String usedEmpty, String pendingProduct) {
		tank.setFluid(WATER);
		tank.setAmount(amount);
		this.fillingTime = fillingTime;
		this.fillingTotalTime = fillingTotalTime;
		this.usedEmpty = usedEmpty;
		this.pendingProduct = pendingProduct;
	}

	/** The tank of water; pipes may also drain it. */
	public Tank tank() {
		return tank;
	}

	/** What the last {@link #update} found. */
	public Status status() {
		return status;
	}

	/** Work steps left of the fill under way. */
	public int fillingTime() {
		return fillingTime;
	}

	/** Work steps of the last fill when it started (for the screen). */
	public int fillingTotalTime() {
		return fillingTotalTime;
	}

	/** The empty container of the fill under way, or null. */
	public String usedEmpty() {
		return usedEmpty;
	}

	/** The filled container waiting for the product slot, or null. */
	public String pendingProduct() {
		return pendingProduct;
	}
}
