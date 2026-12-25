package com.goodoldtimes.ee2.machine;

/**
 * The matter furnaces: one tick of burning, smelting and moving the products. Pure rule over the caller's stacks;
 * spec: docs/modpack/equivalent-exchange-2-maquinas.md, section "Fornalhas de matéria".
 */
public final class FurnaceRule<S> {
	/** EMC of a Klein star spent each time it lights the fire, and the fuel time it pays. */
	public static final int KLEIN_COST = 32;
	public static final int KLEIN_TIME = 1600;
	private static final int FUEL = 0;
	/** The outputs are filled up to here, whatever the size of a full stack of the product. */
	private static final int STACK = 64;

	/** What the furnace asks of the block entity. */
	public interface Furnace<S> extends MachineSlots<S> {
		/** What the input smelts into, or null. */
		S result(S input);

		/** Whether the input is an ore block or a raw ore. */
		boolean isOre(S input);

		/** What crafting leaves of the item, one of it, or null. */
		S remainder(S stack);

		boolean isKleinStar(S stack);

		/** Takes the EMC from the Klein star in the fuel slot; false, with nothing taken, when it holds less. */
		boolean payKlein(int emc);

		/** {@link FurnaceRule#fuelTime} of a stack that is not a Klein star. */
		int fuelTime(S stack);

		/** Puts the whole stack in the neighbour chest; false, with nothing moved, when it does not go in. */
		boolean push(S stack);

		/** A draw of one in two. */
		boolean coin();
	}

	/**
	 * What a tick did.
	 *
	 * @param changed the content changed and is to be saved
	 * @param updated the block is to be told to its neighbours and drawn again: the fire started or ended, or an item was made
	 */
	public record Tick(boolean changed, boolean updated) {
	}

	private final FurnaceLevel level;
	private final Furnace<S> furnace;
	private int burnTime;
	private int fuelTime;
	private int cookTime;

	public FurnaceRule(FurnaceLevel level, Furnace<S> furnace) {
		this.level = level;
		this.furnace = furnace;
	}

	/**
	 * How long a fuel burns, before the division of the level; 0 = it is no fuel. Nothing outside this table burns
	 * here, not even what the game's own furnace takes: the original asked the other mods, and the pack answered 0.
	 *
	 * @param wood a wooden block
	 * @param sapling a sapling of any tree
	 */
	public static int fuelTime(String id, boolean wood, boolean sapling) {
		if (wood) {
			return 300;
		}
		if (sapling) {
			return 100;
		}
		return switch (id) {
			case "minecraft:stick" -> 100;
			case "minecraft:coal", "minecraft:charcoal" -> 6400;
			case "minecraft:lava_bucket" -> 3200;
			case "good-old-times:alchemical_coal" -> 25_600;
			case "good-old-times:mobius_fuel" -> 102_400;
			case "good-old-times:aeternalis_fuel" -> 409_600;
			default -> 0;
		};
	}

	/** Puts back what was saved. */
	public void load(int burnTime, int fuelTime, int cookTime) {
		this.burnTime = burnTime;
		this.fuelTime = fuelTime;
		this.cookTime = cookTime;
	}

	/** Ticks of fire left. */
	public int burnTime() {
		return burnTime;
	}

	/** What the last fuel gave, for the flame of the screen. */
	public int fuelTime() {
		return fuelTime;
	}

	/** Progress of the item being smelted. */
	public int cookTime() {
		return cookTime;
	}

	public boolean isBurning() {
		return burnTime > 0;
	}

	/** One tick; {@code pace} is how many times faster than normal the time runs, as TimeFactor.of gives it; below 1 it counts as 1. */
	public Tick tick(float pace) {
		boolean changed = false;
		boolean updated = false;
		float step = pace >= 1.0F ? pace : 1.0F;
		if (burnTime > 0) {
			burnTime = (int) (burnTime - step);
			if (burnTime <= 0) {
				burnTime = 0;
				updated = true;
			}
		}
		if (burnTime <= 0 && canSmelt() && light()) {
			changed = true;
			updated = true;
		}
		if (isBurning() && canSmelt()) {
			cookTime = (int) (cookTime + step);
			while (cookTime >= level.ticks() && canSmelt()) {
				// Only the red matter furnace keeps what is left over, and so may make more than one in a tick.
				cookTime = level == FurnaceLevel.RED_MATTER ? cookTime - level.ticks() : 0;
				smelt();
				changed = true;
				updated = true;
			}
		} else {
			pushFullOutputs();
			cookTime = 0;
			burnTime = 0;
		}
		return new Tick(changed, updated);
	}

	/** Energy from a relay or a collector: each scaled unit is one tick of fire, taken only while there is something to smelt. */
	public boolean receive(int scaled, boolean simulate) {
		if (!canSmelt()) {
			return false;
		}
		if (!simulate) {
			burnTime += scaled;
		}
		return true;
	}

	/** Length of the arrow of the screen, out of {@code full}. */
	public int arrow(int full) {
		int shown = level == FurnaceLevel.RED_MATTER && isBurning() && canSmelt() ? cookTime + 1 : cookTime;
		return shown * full / level.arrowTicks();
	}

	/** Height of the flame of the screen, out of {@code full}; more than it when a relay feeds the fire. */
	public int flame(int full) {
		return burnTime * full / (fuelTime == 0 ? 10 : fuelTime);
	}

	/** Spends one fuel, if there is any. */
	private boolean light() {
		S fuel = furnace.get(FUEL);
		int time = 0;
		if (fuel != null) {
			boolean star = furnace.isKleinStar(fuel);
			time = star ? furnace.payKlein(KLEIN_COST) ? KLEIN_TIME : 0 : furnace.fuelTime(fuel);
		}
		burnTime = time / level.fuelDivisor();
		fuelTime = burnTime;
		if (burnTime <= 0) {
			return false;
		}
		if (!furnace.isKleinStar(fuel)) {
			useOne(FUEL);
		}
		return true;
	}

	/** Takes one item; what crafting leaves of it stays when it was the last. The original left one remainder for a whole stack. */
	private void useOne(int slot) {
		S stack = furnace.get(slot);
		S remainder = furnace.count(stack) == 1 ? furnace.remainder(stack) : null;
		furnace.take(slot, 1);
		if (remainder != null) {
			furnace.set(slot, remainder);
		}
	}

	/** Whether the first input has a product and a place for it; making that place moves stacks. */
	private boolean canSmelt() {
		if (furnace.get(level.firstInput()) == null && !bringInput()) {
			return false;
		}
		S product = furnace.result(furnace.get(level.firstInput()));
		if (product == null) {
			return false;
		}
		int first = level.firstOutput();
		S output = furnace.get(first);
		if (output == null) {
			return true;
		}
		if (!furnace.same(output, product)) {
			if (furnace.push(output)) {
				furnace.set(first, null);
				return true;
			}
			if (storeOutput()) {
				return true;
			}
		} else if (furnace.count(output) < Math.min(STACK, furnace.maxCount(output))) {
			return true;
		}
		pushFullOutputs();
		if (storeOutput()) {
			return true;
		}
		// The original went on over another product, and then the input was spent for nothing.
		output = furnace.get(first);
		return furnace.same(output, product) && furnace.count(output) < furnace.maxCount(product);
	}

	private boolean bringInput() {
		for (int slot = level.firstInput() + 1; slot <= level.lastInput(); slot++) {
			S waiting = furnace.get(slot);
			if (waiting != null) {
				furnace.set(level.firstInput(), waiting);
				furnace.set(slot, null);
				return true;
			}
		}
		return false;
	}

	/** Moves the first output to the others, slot by slot; true when all of it left. */
	private boolean storeOutput() {
		int first = level.firstOutput();
		for (int slot = first + 1; slot <= level.lastOutput(); slot++) {
			S output = furnace.get(first);
			S stored = furnace.get(slot);
			if (stored == null) {
				furnace.set(slot, output);
				furnace.set(first, null);
				return true;
			}
			if (furnace.same(stored, output)) {
				int moved = Math.min(furnace.count(output), STACK - furnace.count(stored));
				if (moved > 0) {
					furnace.set(slot, furnace.withCount(stored, furnace.count(stored) + moved));
					furnace.take(first, moved);
					if (furnace.get(first) == null) {
						return true;
					}
				}
			}
		}
		return false;
	}

	private void pushFullOutputs() {
		for (int slot = level.firstOutput() + 1; slot <= level.lastOutput(); slot++) {
			S stored = furnace.get(slot);
			if (stored != null && furnace.count(stored) >= furnace.maxCount(stored) && furnace.push(stored)) {
				furnace.set(slot, null);
			}
		}
	}

	/** Makes one product, with one more of an ore: always in the red matter furnace, half of the times in the other. */
	private void smelt() {
		S input = furnace.get(level.firstInput());
		S product = furnace.result(input);
		int first = level.firstOutput();
		S output = furnace.get(first);
		int full = furnace.maxCount(product);
		int count = (output == null ? 0 : furnace.count(output)) + furnace.count(product);
		boolean bonus = (level == FurnaceLevel.RED_MATTER || furnace.coin()) && furnace.isOre(input);
		boolean bonusWaits = bonus && output != null && count >= full;
		if (bonus && !bonusWaits) {
			count++;
		}
		furnace.set(first, furnace.withCount(product, count));
		if (count == full && clearOutput()) {
			furnace.set(first, bonusWaits ? product : null);
		}
		useOne(level.firstInput());
	}

	/** Sends the full first output to the chest, or else to the first empty output. */
	private boolean clearOutput() {
		S output = furnace.get(level.firstOutput());
		if (furnace.push(output)) {
			return true;
		}
		for (int slot = level.firstOutput() + 1; slot <= level.lastOutput(); slot++) {
			if (furnace.get(slot) == null) {
				furnace.set(slot, output);
				return true;
			}
		}
		return false;
	}
}
