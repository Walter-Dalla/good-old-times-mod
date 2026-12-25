package com.goodoldtimes.ee2.energy;

import java.util.List;

/**
 * One energy collector: it makes EMC from light, and either works on what lies in slot 0 (fuel into dearer fuel, or
 * a Klein star) or shares the EMC among its neighbours. Spec, with the quirks kept from the original:
 * {@code docs/modpack/equivalent-exchange-2-energia.md}. Pure: no game class.
 *
 * <p>Slots: 0 is worked on, then the grid, then the output and, last, the lock, which names the fuel to stop at.
 */
public final class CollectorRule implements EmcNode {
	private static final String MOBIUS_FUEL = "good-old-times:mobius_fuel";
	private static final String AETERNALIS_FUEL = "good-old-times:aeternalis_fuel";
	private static final String DARK_MATTER = "good-old-times:dark_matter";
	/** With no lock, each of these becomes the one after it; any other fuel needs a lock to have a next step. */
	private static final List<String> LADDER = List.of("minecraft:charcoal", "minecraft:redstone", "minecraft:coal",
			"minecraft:gunpowder", "minecraft:glowstone_dust", "good-old-times:alchemical_coal", "minecraft:blaze_powder",
			"minecraft:glowstone", MOBIUS_FUEL, AETERNALIS_FUEL);
	private static final int BRIGHTEST = 16;
	private static final int PROGRESS_WIDTH = 24;

	/** What the collector asks about the items. */
	public interface Items {
		/** EMC of one item of the stack as it is, wear and charge counted; 0 = none. */
		int emc(EnergyStack stack);

		boolean isFuel(EnergyStack stack);

		/** The most of the item in a stack. */
		int maxCount(EnergyStack stack);

		/** What stays when one is used, as the empty bucket; null = nothing. */
		EnergyStack remainder(EnergyStack stack);
	}

	/** What leaves the collector's slots for the world. */
	public interface Outlet {
		/** Puts all of the stack in the first chest beside the collector, or nothing of it. */
		boolean store(EnergyStack stack);

		/** Throws out a lock that is no fuel, or the remainder of a fuel that leaves no free slot. */
		void drop(EnergyStack stack);
	}

	private final CollectorLevel level;
	private final EnergySlots slots;
	private final Neighbours neighbours;
	private final Items items;
	private final Outlet outlet;
	private final int output;
	private final int lock;
	private int store;
	private int accumulated;
	private int sun = 1;
	private int progress;
	private boolean working;

	public CollectorRule(CollectorLevel level, EnergySlots slots, Neighbours neighbours, Items items, Outlet outlet) {
		this.level = level;
		this.slots = slots;
		this.neighbours = neighbours;
		this.items = items;
		this.outlet = outlet;
		this.output = level.slots() - 2;
		this.lock = level.slots() - 1;
	}

	/** Puts back what was saved. */
	public void load(int store, int accumulated) {
		this.store = store;
		this.accumulated = accumulated;
	}

	/** Scaled EMC stored. */
	public int store() {
		return store;
	}

	/** Scaled EMC received since the last tick; saved with the store. */
	public int accumulated() {
		return accumulated;
	}

	/** Light of the last tick, 1 to 16. */
	public int sun() {
		return sun;
	}

	/** How far the upgrade was at the last tick, 0 to 24. */
	public int progress() {
		return progress;
	}

	/** Whether slot 0 had work at the start of the last tick, for the screen; packets are not answered from it. */
	public boolean working() {
		return working;
	}

	/**
	 * One tick.
	 *
	 * @param light raw brightness of the block above, 0 to 15
	 * @param waterEvaporates full light whatever is above, as in the Nether
	 * @param reciprocal {@link TimeFactorRule#reciprocal}
	 */
	public void tick(int light, boolean waterEvaporates, float reciprocal) {
		store = Math.max(0, store);
		sun = waterEvaporates ? BRIGHTEST : light + 1;
		// Both look at slot 0 and may refill or empty it: neither call can be left out.
		progress = measureProgress();
		working = isUsingPower();
		shiftGrid();
		int production = (int) (sun * level.factor() * reciprocal);
		boolean using = isUsingPower();
		store += accumulated;
		accumulated = 0;
		if (!using) {
			sendAll(production);
			return;
		}
		store += production;
		if (slots.get(0).isStar()) {
			fillStar(production);
		} else {
			upgrade();
		}
	}

	@Override
	public boolean receive(int scaled, boolean commit) {
		if (!isUsingPower()) {
			return false;
		}
		if (commit) {
			accumulated += scaled;
		}
		return true;
	}

	private void sendAll(int production) {
		int takers = 0;
		for (int side = 0; side < Neighbours.SIDES; side++) {
			if (send(production, side, false)) {
				takers++;
			}
		}
		if (takers == 0) {
			if (store <= level.limit() - production) {
				store += production;
			}
			return;
		}
		int part = production / takers;
		if (part >= 1) {
			// Every side again: one that refused the whole may take the part.
			for (int side = 0; side < Neighbours.SIDES; side++) {
				send(part, side, true);
			}
		}
	}

	private boolean send(int scaled, int side, boolean commit) {
		EmcNode node = neighbours.at(side);
		return node != null && node.receive(scaled + node.relayBonus(), commit);
	}

	private void fillStar(int production) {
		EnergyStack star = slots.get(0);
		long points = Math.min(Math.min((long) production * star.starLevel(), store / SCALE), star.room());
		if (points > 0) {
			store -= (int) points * SCALE;
			slots.set(0, star.withPoints(star.points() + points));
		}
	}

	private void upgrade() {
		int price = difference() * SCALE;
		while (price > 0 && store >= price) {
			// Paid even when the product has no place any more.
			store -= price;
			upgradeOne();
			price = difference() * SCALE;
		}
	}

	/** Computed from the slots at each call, and it moves stacks among them. */
	private boolean isUsingPower() {
		return hasWork() && hasPlace();
	}

	/** Refills slot 0, moves a full star out of it, and says whether what is there can be worked on. */
	private boolean hasWork() {
		for (int slot = output - 1; slot >= 1 && slots.get(0) == null; slot--) {
			EnergyStack stack = slots.get(slot);
			if (stack != null && !stack.matches(slots.get(lock)) && isUpgradable(stack)) {
				move(slot, 0);
			}
		}
		if (slots.get(0) == null) {
			EnergyStack made = slots.get(output);
			if (made == null || !isUpgradable(made)) {
				return false;
			}
			move(output, 0);
		}
		EnergyStack first = slots.get(0);
		if (first.isStar()) {
			if (first.room() > 0) {
				return true;
			}
			if (slots.get(output) != null) {
				int free = freeGridSlot();
				if (free < 0) {
					return false;
				}
				move(output, free);
			}
			move(0, output);
			return false;
		}
		return isUpgradable(first) || first.id().equals(DARK_MATTER);
	}

	/** With something in slot 0: whether it has a next step and the output takes it, once emptied if need be. */
	private boolean hasPlace() {
		EnergyStack first = slots.get(0);
		if (first.isStar()) {
			return true;
		}
		EnergyStack next = nextFuel(first);
		if (next == null) {
			return false;
		}
		if (slots.get(output) == null) {
			return true;
		}
		if (!slots.get(output).matches(next) && clearOutput()) {
			return true;
		}
		if (!slots.get(output).matches(next)) {
			return false;
		}
		if (hasRoom(slots.get(output))) {
			return true;
		}
		for (int slot = 1; slot <= output; slot++) {
			EnergyStack stack = slots.get(slot);
			if (stack != null && (stack.id().equals(MOBIUS_FUEL) || stack.matches(slots.get(lock)))
					&& stack.count() >= items.maxCount(stack) && outlet.store(stack)) {
				slots.set(slot, null);
			}
		}
		return slots.get(output) == null || clearOutput() || hasRoom(slots.get(output));
	}

	/** Moves the output into the grid, up to 64 in a slot whatever the item, on equal stacks or in the first free slot; whether all of it went. */
	private boolean clearOutput() {
		for (int slot = 1; slot < output; slot++) {
			EnergyStack made = slots.get(output);
			EnergyStack stack = slots.get(slot);
			if (stack == null) {
				move(output, slot);
				return true;
			}
			if (stack.matches(made) && stack.count() < EnergyStack.MAX) {
				int moved = Math.min(EnergyStack.MAX - stack.count(), made.count());
				slots.set(slot, stack.withCount(stack.count() + moved));
				slots.set(output, moved == made.count() ? null : made.withCount(made.count() - moved));
				if (moved == made.count()) {
					return true;
				}
			}
		}
		return false;
	}

	private void upgradeOne() {
		if (!hasPlace()) {
			return;
		}
		EnergyStack product = nextFuel(slots.get(0)).withCount(1);
		boolean finished = product.id().equals(AETERNALIS_FUEL) || product.matches(slots.get(lock));
		if (!finished || !outlet.store(product)) {
			EnergyStack made = slots.get(output);
			slots.set(output, made == null ? product : made.withCount(made.count() + 1));
		}
		EnergyStack used = slots.get(0);
		EnergyStack remainder = items.remainder(used);
		if (used.count() > 1 && remainder != null) {
			outlet.drop(remainder);
			remainder = null;
		}
		slots.set(0, remainder != null ? remainder : used.less());
	}

	/** EMC between slot 0 and its next step; without a next step, less than nothing. */
	private int difference() {
		EnergyStack first = slots.get(0);
		if (first == null) {
			return 0;
		}
		EnergyStack next = nextFuel(first);
		return (next == null ? 0 : items.emc(next)) - items.emc(first);
	}

	/** What the fuel becomes, or null. Throws out a lock that is no fuel, and then answers null once. */
	private EnergyStack nextFuel(EnergyStack fuel) {
		EnergyStack goal = slots.get(lock);
		if (goal == null) {
			int step = LADDER.indexOf(fuel.id());
			return step < 0 || step == LADDER.size() - 1 ? null : EnergyStack.of(LADDER.get(step + 1), 1);
		}
		if (!items.isFuel(goal)) {
			slots.set(lock, null);
			outlet.drop(goal);
			return null;
		}
		// A star with any charge counted as worthless here.
		int value = fuel.points() > 0 ? 0 : items.emc(fuel);
		return value < items.emc(goal) ? goal : null;
	}

	private int measureProgress() {
		if (!hasWork()) {
			return 0;
		}
		int difference = difference();
		if (difference <= 0) {
			return slots.get(0).isStar() ? PROGRESS_WIDTH : 0;
		}
		return Math.min(PROGRESS_WIDTH, store * PROGRESS_WIDTH / (difference * SCALE));
	}

	/** Every stack goes one slot towards the output when that slot is empty. */
	private void shiftGrid() {
		for (int slot = output - 1; slot >= 2; slot--) {
			if (slots.get(slot) == null && slots.get(slot - 1) != null) {
				move(slot - 1, slot);
			}
		}
	}

	private int freeGridSlot() {
		for (int slot = 1; slot < output; slot++) {
			if (slots.get(slot) == null) {
				return slot;
			}
		}
		return -1;
	}

	private void move(int from, int to) {
		slots.set(to, slots.get(from));
		slots.set(from, null);
	}

	private boolean hasRoom(EnergyStack stack) {
		return stack.count() < Math.min(EnergyStack.MAX, items.maxCount(stack));
	}

	private boolean isUpgradable(EnergyStack stack) {
		return items.isFuel(stack) && !stack.id().equals(AETERNALIS_FUEL);
	}
}
