package com.goodoldtimes.forestry.factory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** The centrifuge: splits one item into products, each with its own chance. */
public final class CentrifugeRule {
	/** Energy of the machine, in MJ. */
	public static final int MIN_ENERGY = 1;
	public static final int MAX_ENERGY = 48;
	public static final int ACTIVATION_ENERGY = 12;
	public static final int ENERGY_CAPACITY = 100;

	public static final int INPUT_SLOT = 0;
	/** The outputs go from this slot to the last one. */
	public static final int FIRST_OUTPUT_SLOT = 1;
	public static final int SLOTS = 10;

	/** Width of the progress bar of the screen. */
	public static final int PROGRESS_WIDTH = 16;

	/** Items made. */
	public record Product(String item, int count) {
	}

	/** A product that comes out {@code chance} times in a hundred. */
	public record Chance(Product product, int chance) {
	}

	/** {@code input} becomes its {@code products} in {@code time} work steps. */
	public record Recipe(String input, int time, List<Chance> products) {
		public Recipe {
			products = List.copyOf(products);
		}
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

		/** The recipe of the item in the input slot, or null. */
		Recipe recipe();

		/** A random number from 0 to {@code bound - 1}. */
		int random(int bound);
	}

	private final Host host;
	/** Products waiting for room; the last one goes out first. */
	private final List<Product> pendingProducts = new ArrayList<>();
	private Recipe recipe;
	private int productionTime;
	private int timePerItem;
	private boolean restored;

	public CentrifugeRule(Host host) {
		this.host = host;
	}

	/** Every tick, without energy: looks the recipe up and starts over when it changed. */
	public void update() {
		Recipe found = host.recipe();
		boolean resumes = restored && found != null && found.time() == timePerItem;
		boolean changed = restored ? !resumes : !Objects.equals(found, recipe);
		restored = false;
		recipe = found;
		if (changed) {
			resetProduction();
		}
	}

	private void resetProduction() {
		productionTime = timePerItem = recipe == null ? 0 : recipe.time();
	}

	/**
	 * One work step.
	 *
	 * @return whether it worked, so that the activation energy is used
	 */
	public boolean work() {
		if (!pendingProducts.isEmpty()) {
			tryAddPending();
			return false;
		}
		if (productionTime <= 0 || recipe == null) {
			return false;
		}
		productionTime--;
		if (productionTime > 0) {
			return true;
		}
		for (Chance entry : recipe.products()) {
			if (entry.chance() >= 100 || host.random(100) < entry.chance()) {
				pendingProducts.add(entry.product());
			}
		}
		host.remove(INPUT_SLOT, 1);
		recipe = host.recipe();
		resetProduction();
		while (tryAddPending()) {
			// Every product that fits goes out in the same step.
		}
		return true;
	}

	private boolean tryAddPending() {
		if (pendingProducts.isEmpty()) {
			return false;
		}
		Product next = pendingProducts.getLast();
		for (int slot = FIRST_OUTPUT_SLOT; slot < SLOTS; slot++) {
			String there = host.itemAt(slot);
			if (there == null || there.equals(next.item())
					&& host.countAt(slot) <= host.maxAt(slot) - next.count()) {
				host.add(slot, next.item(), next.count());
				pendingProducts.removeLast();
				return true;
			}
		}
		return false;
	}

	/** Whether a pipe or hopper may put the item in the slot: anything in the input, recipe or not. */
	public boolean canInsert(int slot, String item) {
		if (slot != INPUT_SLOT) {
			return false;
		}
		String there = host.itemAt(slot);
		return there == null || there.equals(item) && host.countAt(slot) < host.maxAt(slot);
	}

	/** Whether a pipe or hopper may take from the slot. */
	public boolean canExtract(int slot) {
		return slot >= FIRST_OUTPUT_SLOT && slot < SLOTS;
	}

	/** The time left on a bar of {@link #PROGRESS_WIDTH}: full when nothing is being made. */
	public static int progress(int productionTime, int timePerItem) {
		return timePerItem == 0 ? PROGRESS_WIDTH : productionTime * PROGRESS_WIDTH / timePerItem;
	}

	/**
	 * For loading: the saved values, as they are. The next update goes on with the production when
	 * the recipe still takes the same time, else starts over.
	 *
	 * @param pendingProducts the products waiting for room, in the order of {@link #pendingProducts()}
	 */
	public void restore(int productionTime, int timePerItem, List<Product> pendingProducts) {
		this.restored = true;
		this.productionTime = productionTime;
		this.timePerItem = timePerItem;
		this.pendingProducts.clear();
		this.pendingProducts.addAll(pendingProducts);
	}

	/** Work steps left of the item being split. */
	public int productionTime() {
		return productionTime;
	}

	/** Work steps the item being split started with, 0 without a recipe. */
	public int timePerItem() {
		return timePerItem;
	}

	/** The products waiting for room; the last one goes out first. */
	public List<Product> pendingProducts() {
		return List.copyOf(pendingProducts);
	}
}
