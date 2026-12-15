package com.goodoldtimes.forestry.factory;

import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntPredicate;

/**
 * The moistener: wheat rots stage by stage in the dark, spending water, and moistens the resource
 * into the product meanwhile. Its work step never works, so it takes MJ and never uses it.
 */
public final class MoistenerRule {
	/** Energy of the machine, in MJ. */
	public static final int MIN_ENERGY = 5;
	public static final int MAX_ENERGY = 25;
	public static final int ACTIVATION_ENERGY = 75;
	public static final int ENERGY_CAPACITY = 500;

	/** Units the tank holds. */
	public static final int TANK_CAPACITY = 10000;
	/** Units of a full container. */
	public static final int CONTAINER_UNITS = 1000;
	/** The only fluid the tank takes. */
	public static final String WATER = "minecraft:water";
	/** The brightest light the machine works in. */
	public static final int MAX_LIGHT = 11;

	/** The stash is the slots from 0 up to the reservoir. */
	public static final int RESERVOIR_SLOT = 6;
	/** The slot of the wheat being used, right after the reservoir; closed to hands and pipes. */
	public static final int WORKING_SLOT = 9;
	/** The product, and the water containers to empty. */
	public static final int PRODUCT_SLOT = 10;
	public static final int RESOURCE_SLOT = 11;
	public static final int SLOTS = 12;

	/** A pipe opens a new stash stack only while more stash slots than this are empty. */
	private static final int STASH_SLOTS_KEPT_FREE = 2;
	/** Stash stacks moved to the reservoir at once. */
	private static final int STACKS_PER_REFILL = 2;

	/** What the screen warns about. */
	public enum Status { OK, NOT_GLOOMY, NO_RECIPE }

	/** One stage of the rotting wheat: how long it works and the item it becomes. */
	public record Stage(int time, int stage, String becomes) {
	}

	/** The rotting stages, by item id. */
	public static final Map<String, Stage> STAGES = Map.of(
			"minecraft:wheat", new Stage(300, 0, "good-old-times:mouldy_wheat"),
			"good-old-times:mouldy_wheat", new Stage(600, 1, "good-old-times:decaying_wheat"),
			"good-old-times:decaying_wheat", new Stage(900, 2, "good-old-times:mulch"));

	/** What a recipe gives. */
	public record Product(String item, int count) {
	}

	/** {@code resource} becomes {@code product} in {@code time} (ticks at speed 1). */
	public record Recipe(String resource, Product product, int time) {
	}

	/** The slots and the world around the machine. */
	public interface Host {
		/** The item id in the slot, or null when it is empty. */
		String itemAt(int slot);

		int countAt(int slot);

		/** The stack limit of the item in the slot. */
		int maxAt(int slot);

		/** Whether the two slots hold items that stack together. */
		boolean stacks(int slot, int other);

		/** Adds to a slot that is empty or holds the same item with room. */
		void add(int slot, String item, int count);

		void remove(int slot, int count);

		/** Moves items as they are to a slot that is empty or stacks with them and has room. */
		void move(int from, int to, int count);

		/** The fluid of a full container of {@link #CONTAINER_UNITS} units, or null for any other item. */
		String fluidIn(String item);

		/** The tank took the container in the slot: leave the empty one, or use it up. */
		void emptyContainer(int slot);

		/** The recipe of the item in the resource slot, or null. */
		Recipe recipe();

		/** The light right above the machine. */
		int light();
	}

	private final Host host;
	private final Tank tank = new Tank(TANK_CAPACITY);
	private Recipe recipe;
	private int burnTime;
	private int totalTime;
	private int productionTime;
	private int timePerItem;
	private Product currentProduct;
	private Product pendingProduct;
	private Status status = Status.NO_RECIPE;
	private boolean restored;

	public MoistenerRule(Host host) {
		this.host = host;
	}

	/** Every tick, without energy. */
	public void update() {
		if (restored) {
			lookUpRecipe();
		}
		emptyWaterContainer();
		int light = host.light();
		if (light > MAX_LIGHT) {
			status = Status.NOT_GLOOMY;
			return;
		}
		if (burnTime > 0 && pendingProduct == null) {
			if (tank.amount() <= 0) {
				return;
			}
			lookUpRecipe();
			if (recipe == null) {
				return;
			}
			moisten(speed(light));
		} else if (pendingProduct != null) {
			tryAddPending();
		} else if (rotateWorkingSlot()) {
			lookUpRecipe();
			Stage stage = stageAt(WORKING_SLOT);
			if (stage != null) {
				burnTime = totalTime = stage.time();
			}
		} else {
			rotateReservoir();
		}
		status = recipe == null ? Status.NO_RECIPE : Status.OK;
	}

	/** The work step: never works, so no energy is ever used. */
	public boolean work() {
		return false;
	}

	/** How much one tick takes off the times, at a light the machine works in. */
	private static int speed(int light) {
		if (light >= 9) {
			return 1;
		} else if (light >= 7) {
			return 2;
		} else if (light >= 5) {
			return 3;
		}
		return 4;
	}

	private void emptyWaterContainer() {
		if (isWaterContainer(host.itemAt(PRODUCT_SLOT))
				&& tank.fill(WATER, CONTAINER_UNITS, false) >= CONTAINER_UNITS) {
			tank.fill(WATER, CONTAINER_UNITS, true);
			host.emptyContainer(PRODUCT_SLOT);
		}
	}

	private boolean isWaterContainer(String item) {
		return item != null && WATER.equals(host.fluidIn(item));
	}

	private void moisten(int speed) {
		tank.setAmount(tank.amount() - 1);
		burnTime -= speed;
		productionTime -= speed;
		if (productionTime <= 0) {
			pendingProduct = currentProduct;
			host.remove(RESOURCE_SLOT, 1);
			resetProduction();
			tryAddPending();
		}
	}

	/**
	 * Looks the recipe of the resource slot up and starts over when it changed. The rule calls it
	 * while working; the block entity calls it when a player changes the resource slot.
	 */
	public void lookUpRecipe() {
		Recipe found = host.recipe();
		boolean resumes = restored && found != null && found.product().equals(currentProduct)
				&& found.time() == timePerItem;
		boolean changed = restored ? !resumes : !Objects.equals(found, recipe);
		restored = false;
		recipe = found;
		if (changed) {
			resetProduction();
		}
	}

	private void resetProduction() {
		currentProduct = recipe == null ? null : recipe.product();
		productionTime = timePerItem = recipe == null ? 0 : recipe.time();
		if (recipe == null) {
			status = Status.NO_RECIPE;
		}
	}

	private void tryAddPending() {
		String there = host.itemAt(PRODUCT_SLOT);
		if (there == null || there.equals(pendingProduct.item())
				&& host.countAt(PRODUCT_SLOT) <= host.maxAt(PRODUCT_SLOT) - pendingProduct.count()) {
			host.add(PRODUCT_SLOT, pendingProduct.item(), pendingProduct.count());
			pendingProduct = null;
		}
	}

	/** The used item goes to the reservoir in its next stage and the freshest one there replaces it. */
	private boolean rotateWorkingSlot() {
		if (host.itemAt(WORKING_SLOT) != null) {
			Stage stage = stageAt(WORKING_SLOT);
			IntPredicate same = stage == null
					? slot -> host.stacks(WORKING_SLOT, slot)
					: slot -> stage.becomes().equals(host.itemAt(slot));
			int target = roomFor(same, RESERVOIR_SLOT, WORKING_SLOT);
			if (target < 0) {
				return false;
			}
			if (stage == null) {
				host.move(WORKING_SLOT, target, 1);
			} else {
				host.add(target, stage.becomes(), 1);
				host.remove(WORKING_SLOT, 1);
			}
		}
		if (host.itemAt(WORKING_SLOT) != null) {
			return true;
		}
		int next = lowestStage(RESERVOIR_SLOT, WORKING_SLOT);
		if (next < 0) {
			return false;
		}
		host.move(next, WORKING_SLOT, 1);
		return true;
	}

	/** Finished items go back to the stash, and wheat of the lowest stages comes from it. */
	private void rotateReservoir() {
		for (int slot = RESERVOIR_SLOT; slot < WORKING_SLOT; slot++) {
			if (host.itemAt(slot) != null && stageAt(slot) == null) {
				moveStack(slot, 0, RESERVOIR_SLOT);
			}
		}
		for (int i = 0; i < STACKS_PER_REFILL; i++) {
			int next = lowestStage(0, RESERVOIR_SLOT);
			if (next < 0 || !moveStack(next, RESERVOIR_SLOT, WORKING_SLOT)) {
				return;
			}
		}
	}

	/** Moves what fits of a stack to one slot of the range; false when no slot has room. */
	private boolean moveStack(int from, int start, int end) {
		int target = roomFor(slot -> host.stacks(from, slot), start, end);
		if (target < 0) {
			return false;
		}
		int count = host.countAt(from);
		int room = host.itemAt(target) == null ? count : host.maxAt(target) - host.countAt(target);
		host.move(from, target, Math.min(count, room));
		return true;
	}

	/** The last slot with the same item and room, else the first empty one, else -1. */
	private int roomFor(IntPredicate same, int start, int end) {
		int found = -1;
		for (int slot = start; slot < end; slot++) {
			if (host.itemAt(slot) == null) {
				if (found < 0) {
					found = slot;
				}
			} else if (same.test(slot) && host.countAt(slot) < host.maxAt(slot)) {
				found = slot;
			}
		}
		return found;
	}

	/** The first slot with the item of the lowest stage, or -1. */
	private int lowestStage(int start, int end) {
		int found = -1;
		int lowest = 0;
		for (int slot = start; slot < end; slot++) {
			Stage stage = stageAt(slot);
			if (stage != null && (found < 0 || stage.stage() < lowest)) {
				lowest = stage.stage();
				found = slot;
			}
		}
		return found;
	}

	private Stage stageAt(int slot) {
		String item = host.itemAt(slot);
		return item == null ? null : STAGES.get(item);
	}

	/**
	 * Fluid offered by a pipe: only water.
	 *
	 * @param doFill false only asks: the tank does not change
	 * @return the units taken
	 */
	public int fill(String fluid, int units, boolean doFill) {
		return WATER.equals(fluid) ? tank.fill(fluid, units, doFill) : 0;
	}

	/**
	 * Whether a pipe or hopper may put the item in the slot: water containers in the product slot,
	 * the rest in the resource slot from above and below and in the stash from the sides.
	 *
	 * @param vertical whether it comes through the top or the bottom face
	 */
	public boolean canInsert(int slot, String item, boolean vertical) {
		if (isWaterContainer(item)) {
			return slot == PRODUCT_SLOT && fits(slot, item);
		}
		if (vertical) {
			return slot == RESOURCE_SLOT && fits(slot, item);
		}
		return slot == stashSlotFor(item);
	}

	private boolean fits(int slot, String item) {
		String there = host.itemAt(slot);
		return there == null || there.equals(item) && host.countAt(slot) < host.maxAt(slot);
	}

	/** The first equal stack with room, else the last empty slot while enough others stay free. */
	private int stashSlotFor(String item) {
		int free = 0;
		int empty = -1;
		for (int slot = 0; slot < RESERVOIR_SLOT; slot++) {
			if (host.itemAt(slot) == null) {
				free++;
				empty = slot;
			} else if (fits(slot, item)) {
				return slot;
			}
		}
		return free > STASH_SLOTS_KEPT_FREE ? empty : -1;
	}

	/** Whether a pipe or hopper may take from the slot: the product, and once it is out, finished stash items. */
	public boolean canExtract(int slot) {
		if (slot == PRODUCT_SLOT) {
			return host.itemAt(slot) != null;
		}
		return slot >= 0 && slot < RESERVOIR_SLOT && host.itemAt(PRODUCT_SLOT) == null
				&& host.itemAt(slot) != null && stageAt(slot) == null;
	}

	/**
	 * For loading: the saved values, as they are. The next update goes on with the production when
	 * the recipe is still the one it was saved with, else starts over. The tank is loaded through {@link #tank()}.
	 *
	 * @param currentProduct the product being made, or null
	 * @param pendingProduct the product waiting for room, or null
	 */
	public void restore(int burnTime, int totalTime, int productionTime, int timePerItem,
			Product currentProduct, Product pendingProduct, Status status) {
		this.restored = true;
		this.burnTime = burnTime;
		this.totalTime = totalTime;
		this.productionTime = productionTime;
		this.timePerItem = timePerItem;
		this.currentProduct = currentProduct;
		this.pendingProduct = pendingProduct;
		this.status = status;
	}

	public Tank tank() {
		return tank;
	}

	/** Time left of the item in the working slot. */
	public int burnTime() {
		return burnTime;
	}

	/** Time the item in the working slot started with. */
	public int totalTime() {
		return totalTime;
	}

	/** Time left of the product being made. */
	public int productionTime() {
		return productionTime;
	}

	/** Time the product being made started with. */
	public int timePerItem() {
		return timePerItem;
	}

	/** The product being made, or null. */
	public Product currentProduct() {
		return currentProduct;
	}

	/** The product waiting for room in its slot, or null. */
	public Product pendingProduct() {
		return pendingProduct;
	}

	public Status status() {
		return status;
	}
}
