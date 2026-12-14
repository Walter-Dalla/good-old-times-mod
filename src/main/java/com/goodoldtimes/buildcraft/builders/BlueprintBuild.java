package com.goodoldtimes.buildcraft.builders;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * The builder's work on one template or blueprint put at a position, free of any game class: the
 * lists of cells to clear and to build, and the choice of the next cell, one call at a time.
 * Blueprint mode is described on {@link #blueprint}; its validity, ignore and requirements of a
 * cell come from the {@link Site} and the {@link Cells} the game gives.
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
	public record Slot<C>(C cell, int x, int y, int z, Mode mode, ItemCount stackToUse) {
		Slot<C> withStack(ItemCount stack) {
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
		ItemCount get(int slot);

		void set(int slot, ItemCount stack);

		/** Takes up to {@code count} items out of the slot; null or an empty stack when there are none. */
		ItemCount remove(int slot, int count);
	}

	/** What the game says about a blueprint cell that is not null. */
	public interface Cells<C> {
		/** Whether the cell is air (built by emptying the world cell, needing nothing). */
		boolean air(C cell);

		/** Whether the cell's block is a full solid one (built in the first pass). */
		boolean solid(C cell);

		/** Whether the builder never builds the cell (it always counts as done and costs nothing). */
		boolean ignored(C cell);

		/** The items building the cell costs; see {@link #defaultRequirements}. */
		List<ItemCount> requirements(C cell);
	}

	private final Blueprint<C> blueprint;
	private final Blueprint.Box box;
	private final boolean template;
	private final Cells<C> cells;
	private final Deque<Slot<C>> clearList = new ArrayDeque<>();
	private final Deque<Slot<C>> primaryList = new ArrayDeque<>();
	private final Deque<Slot<C>> secondaryList = new ArrayDeque<>();
	private final List<Slot<C>> postProcessingList = new ArrayList<>();
	private List<ItemCount> neededItems = List.of();
	private boolean done;

	private BlueprintBuild(Blueprint<C> blueprint, int x, int y, int z, Cells<C> cells) {
		this.blueprint = blueprint;
		this.box = blueprint.boxAt(x, y, z);
		this.template = cells == null;
		this.cells = cells;
	}

	/**
	 * The blueprint build of {@code blueprint} with its anchor at (x, y, z).
	 *
	 * <p>The clear list holds every cell, from the top layer down, to be emptied where the world
	 * does not hold the cell's block. The build cells go from the bottom layer up: the solid ones
	 * into the primary list, the rest (air included: an air cell is built by emptying the world
	 * cell) into the secondary list. Every cell that is not air also goes, in that order, into the
	 * post-processing list.
	 */
	public static <C> BlueprintBuild<C> blueprint(Blueprint<C> blueprint, int x, int y, int z, Cells<C> cells) {
		BlueprintBuild<C> build = new BlueprintBuild<>(blueprint, x, y, z, Objects.requireNonNull(cells));
		Blueprint.Box box = build.box;
		for (int j = blueprint.sizeY() - 1; j >= 0; j--) {
			for (int i = 0; i < blueprint.sizeX(); i++) {
				for (int k = 0; k < blueprint.sizeZ(); k++) {
					build.clearList.add(new Slot<>(blueprint.get(i, j, k), box.xMin() + i, box.yMin() + j, box.zMin() + k,
							Mode.CLEAR_IF_INVALID, null));
				}
			}
		}
		for (int j = 0; j < blueprint.sizeY(); j++) {
			for (int i = 0; i < blueprint.sizeX(); i++) {
				for (int k = 0; k < blueprint.sizeZ(); k++) {
					C cell = blueprint.get(i, j, k);
					Slot<C> slot = new Slot<>(cell, box.xMin() + i, box.yMin() + j, box.zMin() + k, Mode.BUILD, null);
					boolean air = build.air(cell);
					if (!air && cells.solid(cell)) {
						build.primaryList.add(slot);
					} else {
						build.secondaryList.add(slot);
					}
					if (!air) {
						build.postProcessingList.add(slot);
					}
				}
			}
		}
		build.recomputeNeededItems();
		return build;
	}

	/** The template build of {@code template} with its anchor at (x, y, z); a "block" cell is true. */
	public static BlueprintBuild<Boolean> template(Blueprint<Boolean> template, int x, int y, int z) {
		BlueprintBuild<Boolean> build = new BlueprintBuild<>(template, x, y, z, null);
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
		Deque<Slot<C>> list = !clearList.isEmpty() ? clearList
				: !primaryList.isEmpty() ? primaryList
				: !secondaryList.isEmpty() ? secondaryList
				: null;
		Slot<C> result = null;
		if (list != null) {
			result = template ? nextTemplate(site, inventory, list) : nextBlueprint(site, inventory, list);
		}
		if (!template) {
			recomputeNeededItems();
		}
		done = clearList.isEmpty() && primaryList.isEmpty() && secondaryList.isEmpty();
		return result;
	}

	/**
	 * Blueprint mode: the head slot is taken off; a slot already valid in the world, or ignored,
	 * is dropped. A slot to clear is handed out when the world cell is not soft (else dropped). A
	 * slot to build is handed out in a creative world, or when the inventory pays all its
	 * requirements (they are consumed); else it is put aside and the next one is looked at. The
	 * slots put aside go back at the end of the list, in their order.
	 */
	private Slot<C> nextBlueprint(Site<C> site, Inventory inventory, Deque<Slot<C>> list) {
		List<Slot<C>> failed = new ArrayList<>();
		Slot<C> result = null;
		while (!list.isEmpty()) {
			Slot<C> slot = list.removeFirst();
			if (site.valid(slot.cell(), slot.x(), slot.y(), slot.z()) || ignored(slot.cell())) {
				continue;
			}
			if (slot.mode() == Mode.CLEAR_IF_INVALID) {
				if (!site.soft(slot.x(), slot.y(), slot.z())) {
					result = slot;
					break;
				}
			} else {
				if (site.creative()) {
					result = slot;
					break;
				}
				if (canPay(inventory, slot)) {
					pay(inventory, slot);
					result = slot;
					break;
				}
				failed.add(slot);
			}
		}
		list.addAll(failed);
		return result;
	}

	private boolean air(C cell) {
		return cell == null || cells.air(cell);
	}

	private boolean ignored(C cell) {
		return !air(cell) && cells.ignored(cell);
	}

	private List<ItemCount> requirementCopies(C cell) {
		List<ItemCount> result = new ArrayList<>();
		for (ItemCount stack : cells.requirements(cell)) {
			if (stack != null) {
				result.add(stack.copy());
			}
		}
		return result;
	}

	/** Whether the building slots hold every requirement of the slot, tried on copies. */
	private boolean canPay(Inventory inventory, Slot<C> slot) {
		if (air(slot.cell())) {
			return true;
		}
		List<ItemCount> held = new ArrayList<>();
		for (int i = 0; i < inventory.size(); i++) {
			ItemCount stack = inventory.get(i);
			if (inventory.isBuildingMaterial(i) && stack != null) {
				held.add(stack.copy());
			}
		}
		for (ItemCount required : requirementCopies(slot.cell())) {
			for (ItemCount stack : held) {
				if (matches(required, stack)) {
					useItem(required, stack);
					if (required.count() == 0) {
						break;
					}
				}
			}
			if (required.count() != 0) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Takes the requirements out of the inventory. As in the original, every slot is looked at
	 * here, the ones that give no building material included; a requirement that cannot be paid
	 * whole stops the payment.
	 */
	private void pay(Inventory inventory, Slot<C> slot) {
		if (air(slot.cell())) {
			return;
		}
		for (ItemCount required : requirementCopies(slot.cell())) {
			for (int i = 0; i < inventory.size(); i++) {
				ItemCount stack = inventory.get(i);
				if (stack != null && matches(required, stack)) {
					useItem(required, stack);
					inventory.set(i, stack.count() == 0 ? null : stack);
					if (required.count() == 0) {
						break;
					}
				}
			}
			if (required.count() != 0) {
				return;
			}
		}
	}

	/**
	 * Whether {@code stack} can pay {@code required}: the same item, not empty, and the same
	 * damage unless the stack is damageable.
	 */
	public static boolean matches(ItemCount required, ItemCount stack) {
		return required.item() == stack.item() && stack.count() > 0
				&& (stack.damageable() || required.damage() == stack.damage());
	}

	/**
	 * Pays {@code required} (changed in place) with {@code stack} (changed in place). A damageable
	 * stack pays with durability: it takes the requirement's damage when it has that much left,
	 * and is used up at its maximum damage. Any other stack pays with items, as many as it has.
	 * A stack used up whose item has a container turns into one container.
	 */
	public static void useItem(ItemCount required, ItemCount stack) {
		if (stack.damageable()) {
			if (required.damage() + stack.damage() <= stack.maxDamage()) {
				stack.setDamage(required.damage() + stack.damage());
				required.setCount(0);
			}
			if (stack.damage() >= stack.maxDamage()) {
				stack.setCount(0);
			}
		} else if (stack.count() >= required.count()) {
			stack.setCount(stack.count() - required.count());
			required.setCount(0);
		} else {
			required.setCount(required.count() - stack.count());
			stack.setCount(0);
		}
		if (stack.count() == 0 && stack.container() != null) {
			stack.becomeOneOf(stack.container());
		}
	}

	/**
	 * The default requirements of a block: what was stored when it was captured (its drops), or,
	 * when nothing was stored, one of the block's own item.
	 */
	public static List<ItemCount> defaultRequirements(List<ItemCount> stored, ItemCount blockItem) {
		return stored.isEmpty() ? List.of(blockItem) : stored;
	}

	/**
	 * The items the build still needs, recomputed after every call: the requirements of the
	 * cells left in the build lists, summed by item and damage; a damageable item is listed once,
	 * as one undamaged item. Most items first, then the higher item number, then the higher
	 * damage.
	 */
	public List<ItemCount> neededItems() {
		return neededItems.stream().map(ItemCount::copy).toList();
	}

	/** The cells to post-process once the build is over: every cell that is not air, bottom up. */
	public List<Slot<C>> postProcessingList() {
		return List.copyOf(postProcessingList);
	}

	private record ItemKey(int item, int damage) {
	}

	private void recomputeNeededItems() {
		Map<ItemKey, ItemCount> sums = new TreeMap<>(Comparator.comparingInt(ItemKey::item).thenComparingInt(ItemKey::damage));
		addNeeds(sums, primaryList, true);
		addNeeds(sums, secondaryList, false);
		TreeSet<ItemCount> needed = new TreeSet<>(NEEDED_ORDER);
		for (ItemCount sum : sums.values()) {
			if (sum.damageable()) {
				needed.add(new ItemCount(sum.item(), 1, 0, sum.maxDamage(), sum.container()));
			} else {
				needed.add(sum);
			}
		}
		neededItems = List.copyOf(needed);
	}

	/** Primary cells count a requirement of no items too (it lists the item); secondary ones do not. */
	private void addNeeds(Map<ItemKey, ItemCount> sums, Deque<Slot<C>> list, boolean keepEmpty) {
		for (Slot<C> slot : list) {
			if (air(slot.cell())) {
				continue;
			}
			for (ItemCount stack : cells.requirements(slot.cell())) {
				if (stack == null || (!keepEmpty && stack.count() == 0)) {
					continue;
				}
				ItemCount sum = sums.get(new ItemKey(stack.item(), stack.damage()));
				if (sum == null) {
					sums.put(new ItemKey(stack.item(), stack.damage()), stack.copy());
				} else {
					sum.setCount(sum.count() + stack.count());
				}
			}
		}
	}

	private static final Comparator<ItemCount> NEEDED_ORDER = Comparator.comparingInt(ItemCount::count).reversed()
			.thenComparing(Comparator.comparingInt(ItemCount::item).reversed())
			.thenComparing(Comparator.comparingInt(ItemCount::damage).reversed());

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
						ItemCount taken = inventory.remove(i, 1);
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
	 * An amount of one item (what an inventory slot holds, or what a cell requires), free of any
	 * game class. The item is the game's number for it (equality and the order of the needed
	 * list); it is damageable when its maximum damage is above 0; the container is what an
	 * emptied one turns into (a bucket's), or null.
	 */
	public static final class ItemCount {
		private int item;
		private int count;
		private int damage;
		private int maxDamage;
		private ItemCount container;

		/** A stack of a plain item: no damage, no container. */
		public ItemCount(int item, int count) {
			this(item, count, 0, 0, null);
		}

		public ItemCount(int item, int count, int damage, int maxDamage, ItemCount container) {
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
		public ItemCount container() {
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

		/** Turns this stack into one undamaged item of {@code other}'s kind. */
		void becomeOneOf(ItemCount other) {
			item = other.item;
			maxDamage = other.maxDamage;
			container = other.container;
			count = 1;
			damage = 0;
		}

		/** A copy (the container prototype is shared). */
		public ItemCount copy() {
			return new ItemCount(item, count, damage, maxDamage, container);
		}

		@Override
		public String toString() {
			return count + "x" + item + (damage != 0 ? "@" + damage : "");
		}
	}
}
