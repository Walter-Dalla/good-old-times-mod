package com.goodoldtimes.buildcraft.builders;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * The builder's work on one template or blueprint put at a position, free of any game class: the
 * lists of cells to clear and to build, and the choice of the next cell, one call at a time.
 *
 * <p>In template mode the clear list holds, from the top layer down, every cell the template
 * leaves empty, and the build list (the primary list), from the bottom layer up, every "block"
 * cell; inside a layer the order is x, then z. A cell whose world softness already equals the
 * slot's (soft for a cell to clear, solid for a cell to build) is passed over and dropped. A cell
 * to clear is handed out as it is; a cell to build takes one item from the first building slot of
 * the inventory that gives one, and when none does the cell stays at the head of its list.
 *
 * @param <C> the cell type of the blueprint
 */
public final class BlueprintBuild<C> {
	/** What the robot does with a slot. */
	public enum Mode {
		/** Empties the cell when what is there is not valid for the slot. */
		CLEAR_IF_INVALID,
		/** Builds the slot's cell (or, with an item to use, places that item). */
		BUILD
	}

	/**
	 * One cell of the build in world coordinates. A null cell is nothing (air). In template mode
	 * a build slot carries the item taken from the inventory.
	 */
	public record Slot<C>(C cell, int x, int y, int z, Mode mode, Stack stackToUse) {
		Slot<C> withStack(Stack stack) {
			return new Slot<>(cell, x, y, z, mode, stack);
		}
	}

	/** What the world says about a cell. */
	public interface Site<C> {
		/** Whether the block there is soft (air, or one the builder may build over). */
		boolean soft(int x, int y, int z);

		/** Whether the world already holds what the cell asks for there (null cell: air). */
		boolean valid(C cell, int x, int y, int z);

		/** Whether the world is in creative mode, where nothing is consumed. */
		boolean creative();
	}

	/** The materials the builder reaches: its own slots, then the neighbouring inventories. */
	public interface Inventory {
		int size();

		/** Whether the slot may give materials (the builder's own template slot may not). */
		boolean isBuildingMaterial(int slot);

		/** The stack in the slot, or null. Changes to it are written back through {@link #set}. */
		Stack get(int slot);

		void set(int slot, Stack stack);

		/** Takes up to {@code count} items out of the slot; null or an empty stack when there are none. */
		Stack remove(int slot, int count);
	}

	private final Blueprint<C> blueprint;
	private final Blueprint.Box box;
	private final boolean template;
	private final Deque<Slot<C>> clearList = new ArrayDeque<>();
	private final Deque<Slot<C>> primaryList = new ArrayDeque<>();
	private final Deque<Slot<C>> secondaryList = new ArrayDeque<>();
	private boolean done;

	private BlueprintBuild(Blueprint<C> blueprint, int x, int y, int z, boolean template) {
		this.blueprint = blueprint;
		this.box = blueprint.boxAt(x, y, z);
		this.template = template;
	}

	/** The template build of {@code template} with its anchor at (x, y, z); a "block" cell is true. */
	public static BlueprintBuild<Boolean> template(Blueprint<Boolean> template, int x, int y, int z) {
		BlueprintBuild<Boolean> build = new BlueprintBuild<>(template, x, y, z, true);
		Blueprint.Box box = build.box;
		for (int j = template.sizeY() - 1; j >= 0; j--) {
			for (int i = 0; i < template.sizeX(); i++) {
				for (int k = 0; k < template.sizeZ(); k++) {
					if (!isBlock(template.get(i, j, k))) {
						build.clearList.add(new Slot<>(null, box.xMin() + i, box.yMin() + j, box.zMin() + k,
								Mode.CLEAR_IF_INVALID, null));
					}
				}
			}
		}
		for (int j = 0; j < template.sizeY(); j++) {
			for (int i = 0; i < template.sizeX(); i++) {
				for (int k = 0; k < template.sizeZ(); k++) {
					if (isBlock(template.get(i, j, k))) {
						build.primaryList.add(new Slot<>(Boolean.TRUE, box.xMin() + i, box.yMin() + j, box.zMin() + k,
								Mode.BUILD, null));
					}
				}
			}
		}
		return build;
	}

	private static boolean isBlock(Boolean mark) {
		return mark != null && mark;
	}

	/** The blueprint being built (already turned for the builder's facing). */
	public Blueprint<C> blueprint() {
		return blueprint;
	}

	/** The box the build covers. */
	public Blueprint.Box box() {
		return box;
	}

	/** Cells still to clear, head first. */
	public List<Slot<C>> clearList() {
		return List.copyOf(clearList);
	}

	/** Cells still to build, head first: the solid ones of a blueprint, or all of a template's. */
	public List<Slot<C>> primaryList() {
		return List.copyOf(primaryList);
	}

	/** The other cells of a blueprint still to build, head first; always empty for a template. */
	public List<Slot<C>> secondaryList() {
		return List.copyOf(secondaryList);
	}

	/**
	 * Whether every list was empty after the last {@link #next} call. Before the first call it is
	 * false, even for a build with nothing to do.
	 */
	public boolean done() {
		return done;
	}

	/**
	 * The next slot for the robot, from the clear list while it has cells, then the build lists,
	 * or null when nothing can be handed out in this call.
	 */
	public Slot<C> next(Site<C> site, Inventory inventory) {
		Slot<C> result = null;
		if (!clearList.isEmpty()) {
			result = nextTemplate(site, inventory, clearList);
		} else if (!primaryList.isEmpty()) {
			result = nextTemplate(site, inventory, primaryList);
		}
		done = clearList.isEmpty() && primaryList.isEmpty() && secondaryList.isEmpty();
		return result;
	}

	private Slot<C> nextTemplate(Site<C> site, Inventory inventory, Deque<Slot<C>> list) {
		while (!list.isEmpty()) {
			Slot<C> slot = list.peekFirst();
			boolean slotSoft = slot.mode() == Mode.CLEAR_IF_INVALID;
			if (slotSoft != site.soft(slot.x(), slot.y(), slot.z())) {
				if (slot.mode() == Mode.CLEAR_IF_INVALID) {
					list.removeFirst();
					return slot;
				}
				for (int i = 0; i < inventory.size(); i++) {
					if (inventory.isBuildingMaterial(i)) {
						Stack taken = inventory.remove(i, 1);
						if (taken != null && taken.count() > 0) {
							list.removeFirst();
							return slot.withStack(taken);
						}
					}
				}
				return null;
			}
			list.removeFirst();
		}
		return null;
	}

	/**
	 * A stack of items, free of any game class. The item is the game's number for it (equality
	 * and the order of the needed list); a stack is damageable when its maximum damage is above 0;
	 * the container is the stack an emptied one turns into (a bucket's), or null.
	 */
	public static final class Stack {
		private int item;
		private int count;
		private int damage;
		private int maxDamage;
		private Stack container;

		/** A stack of a plain item: no damage, no container. */
		public Stack(int item, int count) {
			this(item, count, 0, 0, null);
		}

		public Stack(int item, int count, int damage, int maxDamage, Stack container) {
			this.item = item;
			this.count = count;
			this.damage = damage;
			this.maxDamage = maxDamage;
			this.container = container;
		}

		public int item() {
			return item;
		}

		public int count() {
			return count;
		}

		public int damage() {
			return damage;
		}

		public int maxDamage() {
			return maxDamage;
		}

		/** The stack an emptied one turns into, or null. */
		public Stack container() {
			return container;
		}

		public boolean damageable() {
			return maxDamage > 0;
		}

		public void setCount(int count) {
			this.count = count;
		}

		public void setDamage(int damage) {
			this.damage = damage;
		}

		/** A copy (the container prototype is shared). */
		public Stack copy() {
			return new Stack(item, count, damage, maxDamage, container);
		}

		@Override
		public String toString() {
			return count + "x" + item + (damage != 0 ? "@" + damage : "");
		}
	}
}
