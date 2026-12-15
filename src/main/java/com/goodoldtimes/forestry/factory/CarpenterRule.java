package com.goodoldtimes.forestry.factory;

import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;

/**
 * The carpenter: crafts the pattern of its grid with a liquid and sometimes a box. The grid is a
 * template: the last item of each stack stays, unless the player arms one craft.
 */
public final class CarpenterRule {
	/** Energy of the machine, in MJ. */
	public static final int MIN_ENERGY = 1;
	public static final int MAX_ENERGY = 10;
	public static final int ACTIVATION_ENERGY = 10;
	public static final int ENERGY_CAPACITY = 500;

	/** Units the tank holds. */
	public static final int TANK_CAPACITY = 10000;
	/** Units of a full container. */
	public static final int CONTAINER_UNITS = 1000;

	/** The grid is the slots from 0 up to this one, row by row. */
	public static final int GRID_SLOTS = 9;
	/** The box, and the containers to empty. */
	public static final int BOX_SLOT = 9;
	public static final int PRODUCT_SLOT = 10;
	public static final int SLOTS = 11;

	/** Ticks between two pulls from the neighbours. */
	private static final int PULL_PERIOD = 61;
	/** The tick of the period that pulls. */
	private static final int PULL_TICK = 10;

	/** What a recipe gives. */
	public record Product(String item, int count) {
	}

	/**
	 * A recipe whose pattern the grid already matches.
	 *
	 * @param fluid the liquid used, or null
	 * @param amount the units of it, 0 without a liquid
	 * @param box the item of the box slot used, one per craft, or null
	 */
	public record Recipe(Product product, int time, String fluid, int amount, String box) {
	}

	/** The slots and the world around the machine. */
	public interface Host {
		/** The item id in the slot, or null when it is empty. */
		String itemAt(int slot);

		int countAt(int slot);

		/** The stack limit of the item in the slot. */
		int maxAt(int slot);

		/** Adds to a slot that is empty or holds the same item with room. */
		void add(int slot, String item, int count);

		void remove(int slot, int count);

		/** The fluid of a full container of {@link #CONTAINER_UNITS} units, or null for any other item. */
		String fluidIn(String item);

		/** The tank took the container in the slot: leave the empty one, or use it up. */
		void emptyContainer(int slot);

		/** The recipe that matches the grid and, when it has a box, the box slot; or null. */
		Recipe recipe();

		/** Whether some carpenter recipe uses the liquid. */
		boolean isRecipeFluid(String fluid);

		/** Moves one item equal to the one in the grid slot from a neighbouring inventory, if any has it. */
		void pullFromNeighbours(int slot);
	}

	private final Host host;
	private final Tank tank = new Tank(TANK_CAPACITY);
	private int craftTime;
	private int totalTime;
	private Product currentProduct;
	private Product pendingProduct;
	private boolean armed;
	private int pullTimer;

	public CarpenterRule(Host host) {
		this.host = host;
	}

	/** Every tick, without energy. */
	public void update() {
		emptyContainer();
		pullTimer = (pullTimer + 1) % PULL_PERIOD;
		if (pullTimer == PULL_TICK) {
			for (int slot = 0; slot < GRID_SLOTS; slot++) {
				if (host.itemAt(slot) != null && host.countAt(slot) == 1) {
					host.pullFromNeighbours(slot);
				}
			}
		}
	}

	private void emptyContainer() {
		String item = host.itemAt(BOX_SLOT);
		String fluid = item == null ? null : host.fluidIn(item);
		if (fluid != null && host.isRecipeFluid(fluid)
				&& tank.fill(fluid, CONTAINER_UNITS, false) >= CONTAINER_UNITS) {
			tank.fill(fluid, CONTAINER_UNITS, true);
			host.emptyContainer(BOX_SLOT);
		}
	}

	/**
	 * One work step.
	 *
	 * @return whether it worked, so that the activation energy is used
	 */
	public boolean work() {
		if (craftTime > 0) {
			return craft();
		}
		if (pendingProduct != null) {
			return tryAddPending();
		}
		Recipe recipe = host.recipe();
		if (recipe == null || !canStart(recipe)) {
			return false;
		}
		craftTime = totalTime = recipe.time();
		currentProduct = recipe.product();
		armed = false;
		return true;
	}

	private boolean craft() {
		Recipe recipe = host.recipe();
		if (recipe == null || !recipe.product().equals(currentProduct)) {
			currentProduct = null;
			craftTime = totalTime = 0;
			return false;
		}
		craftTime--;
		if (craftTime > 0) {
			return true;
		}
		pendingProduct = currentProduct;
		currentProduct = null;
		totalTime = 0;
		tank.setAmount(Math.max(0, tank.amount() - recipe.amount()));
		for (int slot = 0; slot < GRID_SLOTS; slot++) {
			if (host.itemAt(slot) != null) {
				host.remove(slot, 1);
			}
		}
		if (recipe.box() != null) {
			host.remove(BOX_SLOT, 1);
		}
		return tryAddPending();
	}

	/** Enough liquid (whichever it is, as the original), and no grid stack at its last item unless armed. */
	private boolean canStart(Recipe recipe) {
		if (tank.amount() < recipe.amount() || recipe.box() != null && host.itemAt(BOX_SLOT) == null) {
			return false;
		}
		for (int slot = 0; slot < GRID_SLOTS; slot++) {
			if (host.itemAt(slot) != null && host.countAt(slot) <= 1 && !armed) {
				return false;
			}
		}
		return true;
	}

	private boolean tryAddPending() {
		String there = host.itemAt(PRODUCT_SLOT);
		if (there != null && !(there.equals(pendingProduct.item())
				&& host.countAt(PRODUCT_SLOT) <= host.maxAt(PRODUCT_SLOT) - pendingProduct.count())) {
			return false;
		}
		host.add(PRODUCT_SLOT, pendingProduct.item(), pendingProduct.count());
		pendingProduct = null;
		return true;
	}

	/** A click on the product display: with a recipe in the grid, the next craft may use the last items. */
	public void armOneCraft() {
		if (host.recipe() != null) {
			armed = true;
		}
	}

	/**
	 * Whether a pipe or hopper may put the item in the slot: the box slot from above and below, and
	 * from the sides only the grid stack of the same item that {@link #gridSlotFor} picks.
	 *
	 * @param vertical whether it comes through the top or the bottom face
	 */
	public boolean canInsert(int slot, String item, boolean vertical) {
		if (vertical) {
			return slot == BOX_SLOT && (host.itemAt(slot) == null || hasRoom(slot, item));
		}
		return slot == gridSlotFor(item);
	}

	private boolean hasRoom(int slot, String item) {
		return item.equals(host.itemAt(slot)) && host.countAt(slot) < host.maxAt(slot);
	}

	/**
	 * The first grid stack of the item with room, or the last one smaller than that first one
	 * (not the smallest, as the original); -1 when there is none.
	 */
	private int gridSlotFor(String item) {
		int first = -1;
		int found = -1;
		for (int slot = 0; slot < GRID_SLOTS; slot++) {
			if (!hasRoom(slot, item)) {
				continue;
			}
			if (first < 0) {
				first = found = slot;
			} else if (host.countAt(slot) < host.countAt(first)) {
				found = slot;
			}
		}
		return found;
	}

	/** Whether a pipe or hopper may take from the slot. */
	public boolean canExtract(int slot) {
		return slot == PRODUCT_SLOT;
	}

	/**
	 * For loading: the saved values, as they are. The tank is loaded through {@link #tank()}.
	 *
	 * @param currentProduct the product being crafted, or null
	 * @param pendingProduct the product waiting for room, or null
	 */
	public void restore(int craftTime, int totalTime, Product currentProduct, Product pendingProduct) {
		this.craftTime = craftTime;
		this.totalTime = totalTime;
		this.currentProduct = currentProduct;
		this.pendingProduct = pendingProduct;
	}

	/** The tank: a pipe fills it with any liquid, and a craft uses whichever it holds. */
	public Tank tank() {
		return tank;
	}

	/** Work steps left of the craft, 0 when none runs. */
	public int craftTime() {
		return craftTime;
	}

	/** Work steps the craft started with, 0 when none runs. */
	public int totalTime() {
		return totalTime;
	}

	/** The product being crafted, or null. */
	public Product currentProduct() {
		return currentProduct;
	}

	/** The product waiting for room in its slot, or null. */
	public Product pendingProduct() {
		return pendingProduct;
	}

	/** Whether the next craft may use the last items of the grid; not saved. */
	public boolean armed() {
		return armed;
	}
}
