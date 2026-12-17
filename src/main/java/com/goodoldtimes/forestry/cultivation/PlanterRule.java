package com.goodoldtimes.forestry.cultivation;

import com.goodoldtimes.forestry.cultivation.Blueprint.Cell;

/**
 * The work of a planter, with no game class: it clears its site once, then keeps the water and the
 * soil, plants and sends the waste out. Cells are told from the planter, which stands at (0, 0, 0).
 */
public final class PlanterRule {
	/** The soil items are used from the first four slots. */
	public static final int SOIL_SLOTS = 4;
	/** Pipes put the germlings from this slot to the one before the waste. */
	public static final int FIRST_GERMLING_SLOT = SOIL_SLOTS;
	/** The waste goes from this slot to the last one. */
	public static final int FIRST_WASTE_SLOT = 8;
	public static final int SLOTS = 12;
	/** How many cells a step looks at, of the soil and again of the plantation. */
	public static final int CELLS_PER_STEP = 10;

	/** What {@link Host#blockAt} answers for every kind of air. */
	public static final String AIR = "minecraft:air";
	public static final String WATER = "minecraft:water";
	private static final String DIRT = "minecraft:dirt";
	private static final String GRASS = "minecraft:grass_block";

	/** The slots and the world around the planter. */
	public interface Host {
		/** The item id in the slot, or null when it is empty. */
		String itemAt(int slot);

		int countAt(int slot);

		/** The stack limit of the item in the slot. */
		int maxAt(int slot);

		/** Adds to a slot that is empty or holds the same item with room. */
		void add(int slot, String item, int count);

		void remove(int slot, int count);

		/** The id of the block, {@link #AIR} for every kind of air. */
		String blockAt(int x, int y, int z);

		/** Whether clearing spares the block. */
		boolean isHoly(int x, int y, int z);

		/** Whether the block right above this cell is air or a snow layer. */
		boolean isAirOrSnowLayerAbove(int x, int y, int z);

		/** Removes the block and throws its drops there. */
		void removeWithDrops(int x, int y, int z);

		/** Removes the block and gives nothing. */
		void removeWithoutDrops(int x, int y, int z);

		/** Writes the ground over whatever is there; a container there spills what it holds. */
		void setGround(int x, int y, int z, String blockId);

		/** Writes a water source. */
		void setWater(int x, int y, int z);

		/** Writes the block of a germling, newly planted. */
		void plant(int x, int y, int z, String blockId);

		/** Whether the item places one of the game's own saplings; the azaleas, in the same tag, do not count. */
		boolean isSapling(String itemId);

		/** Sends what it can of the waste slots to the pipes or inventories around; the rest stays. */
		void pushWaste();
	}

	/**
	 * What a planter saves beside its slots. A walk that is null when loading starts at its first cell.
	 *
	 * @param plantation null for a planter that plants nothing
	 */
	public record Saved(boolean cleared, AreaCursor.Saved site, AreaCursor.Saved soil, AreaCursor.Saved water,
			AreaCursor.Saved plantation) {
	}

	private final PlanterKind kind;
	private final Host host;
	private final Blueprint.Walk site;
	private final Blueprint.Walk water;
	private final Blueprint.Walk soil;
	/** Null when the kind plants nothing. */
	private final Blueprint.Walk plantation;
	private boolean cleared;

	public PlanterRule(PlanterKind kind, Host host) {
		this.kind = kind;
		this.host = host;
		this.site = kind.site().walk();
		this.water = kind.soil().walk();
		this.soil = kind.soil().walk();
		this.plantation = kind.plantation() == null ? null : kind.plantation().walk();
	}

	/**
	 * One work step.
	 *
	 * @return whether it uses the activation energy: always, even with nothing to do
	 */
	public boolean work() {
		if (!cleared) {
			clear();
			return true;
		}
		keepWater();
		if (!keepSoil() && plantation != null) {
			plant();
		}
		host.pushWaste();
		return true;
	}

	/** To the next block that is not air, which is removed unless it is spared; past the last cell, done for good. */
	private void clear() {
		if (site.finished()) {
			cleared = true;
			site.reset();
			return;
		}
		boolean met = false;
		while (!met && !site.finished()) {
			int x = site.x();
			int y = site.y();
			int z = site.z();
			met = !host.blockAt(x, y, z).equals(AIR);
			if (met && site.cell() == Cell.CLEAR && !host.isHoly(x, y, z)) {
				host.removeWithDrops(x, y, z);
			}
			site.advance();
		}
	}

	/** Goes on to the first water cell that can be filled, and stays on it; without any, to the end. */
	private void keepWater() {
		if (water.finished()) {
			water.reset();
		}
		for (; !water.finished(); water.advance()) {
			int x = water.x();
			int y = water.y();
			int z = water.z();
			if (water.cell() == Cell.WATER && !host.blockAt(x, y, z).equals(WATER)
					&& holdsWater(x - 1, y, z) && holdsWater(x + 1, y, z)
					&& holdsWater(x, y, z - 1) && holdsWater(x, y, z + 1)) {
				host.setWater(x, y, z);
				return;
			}
		}
	}

	private boolean holdsWater(int x, int y, int z) {
		String block = host.blockAt(x, y, z);
		return kind.isGround(block) || block.equals(kind.wasteBlock());
	}

	/**
	 * Goes on to the first cell without its ground and stays on it, laying the ground when there is
	 * soil. The waste there is dug up either way.
	 *
	 * @return whether it laid the ground
	 */
	private boolean keepSoil() {
		if (soil.finished()) {
			soil.reset();
		}
		for (int looked = 0; looked < CELLS_PER_STEP && !soil.finished(); looked++, soil.advance()) {
			int x = soil.x();
			int y = soil.y();
			int z = soil.z();
			if (soil.cell() != Cell.GROUND) {
				continue;
			}
			String block = host.blockAt(x, y, z);
			if (kind.isGround(block) || !host.isAirOrSnowLayerAbove(x, y, z)) {
				continue;
			}
			if (isWaste(block)) {
				host.removeWithoutDrops(x, y, z);
				storeWaste();
			}
			return layGround(x, y, z);
		}
		return false;
	}

	private boolean isWaste(String block) {
		return block.equals(kind.wasteBlock()) || block.equals(GRASS) && kind.wasteBlock().equals(DIRT);
	}

	/** One waste item to the first slot with room; with none it is lost. */
	private void storeWaste() {
		for (int slot = FIRST_WASTE_SLOT; slot < SLOTS; slot++) {
			String there = host.itemAt(slot);
			if (there == null || there.equals(kind.wasteItem()) && host.countAt(slot) < host.maxAt(slot)) {
				host.add(slot, kind.wasteItem(), 1);
				return;
			}
		}
	}

	private boolean layGround(int x, int y, int z) {
		for (int slot = 0; slot < SOIL_SLOTS; slot++) {
			if (kind.soilItem().equals(host.itemAt(slot))) {
				host.setGround(x, y, z, kind.ground());
				if (kind.isGround(host.blockAt(x, y, z))) {
					host.remove(slot, 1);
				}
				return true;
			}
		}
		return false;
	}

	/** Plants on the first free cell, among the next ones, that has the kind's own ground below. */
	private void plant() {
		if (plantation.finished()) {
			plantation.reset();
		}
		int slot = germlingSlot();
		boolean planted = false;
		for (int looked = 0; looked < CELLS_PER_STEP && !plantation.finished() && !planted; looked++) {
			int x = plantation.x();
			int y = plantation.y();
			int z = plantation.z();
			if (slot > 0 && plantation.cell() == Cell.PLANT && host.blockAt(x, y, z).equals(AIR)
					&& host.blockAt(x, y - 1, z).equals(kind.ground())) {
				host.plant(x, y, z, germlingFor(host.itemAt(slot)));
				host.remove(slot, 1);
				planted = true;
			}
			plantation.advance();
		}
	}

	/**
	 * The first slot before the waste with a germling, the soil slots included, or -1. The original
	 * takes slot 0 for none: a germling there is never planted and holds back all the others.
	 */
	private int germlingSlot() {
		for (int slot = 0; slot < FIRST_WASTE_SLOT; slot++) {
			String item = host.itemAt(slot);
			if (item != null && germlingFor(item) != null) {
				return slot;
			}
		}
		return -1;
	}

	private String germlingFor(String itemId) {
		return kind.germlingFor(itemId, host::isSapling);
	}

	/** Whether a pipe or hopper, on any face, may put the item in the slot. */
	public boolean canInsert(int slot, String itemId) {
		if (itemId.equals(kind.soilItem())) {
			return slot >= 0 && slot < SOIL_SLOTS;
		}
		return slot >= FIRST_GERMLING_SLOT && slot < FIRST_WASTE_SLOT && germlingFor(itemId) != null;
	}

	/** Whether a pipe or hopper, on any face, may take the item from the slot. */
	public boolean canExtract(int slot, String itemId) {
		return slot >= FIRST_WASTE_SLOT && slot < SLOTS && itemId.equals(kind.wasteItem());
	}

	public Saved save() {
		return new Saved(cleared, site.save(), soil.save(), water.save(),
				plantation == null ? null : plantation.save());
	}

	/** For loading: the saved values, as they are; the work goes on where it stopped. */
	public void load(Saved saved) {
		cleared = saved.cleared();
		load(site, saved.site());
		load(soil, saved.soil());
		load(water, saved.water());
		load(plantation, saved.plantation());
	}

	private static void load(Blueprint.Walk walk, AreaCursor.Saved saved) {
		if (walk == null) {
			return;
		}
		if (saved == null) {
			walk.reset();
		} else {
			walk.load(saved);
		}
	}
}
