package com.goodoldtimes.ee2.storage;

import java.util.ArrayList;
import java.util.List;

/**
 * What an alchemical chest or an alchemy bag does to its own content, read from the items lying in it.
 *
 * @param repair a Talisman of Repair is there: {@link RepairRule}
 * @param condense a Gem of Eternal Density or a Void Ring is there: {@link CondenseRule}
 * @param attract a Black Hole Band or a Void Ring is there: {@link AttractRule}
 * @param workingSlot the slot whose item keeps the EMC of the condenser, or -1: the last gem or ring in slot order
 * @param active every slot with a gem, a ring or a band: the storage switches all of them on, not only the working one
 */
public record StorageEffects(boolean repair, boolean condense, boolean attract, int workingSlot, List<Integer> active) {
	public static final String TALISMAN_OF_REPAIR = "good-old-times:talisman_of_repair";
	public static final String GEM_OF_ETERNAL_DENSITY = "good-old-times:gem_of_eternal_density";
	public static final String BLACK_HOLE_BAND = "good-old-times:black_hole_band";
	public static final String VOID_RING = "good-old-times:void_ring";

	/**
	 * One slot of the storage, as plain data.
	 *
	 * @param id the item, whatever its components: a named gem is still a gem
	 * @param mergeKey equal in two stacks exactly when they may merge: the id for a stack with the item's default
	 *     components, something else for any other (a name, a damage, an EMC kept on it)
	 * @param value EMC of one item, 0 = none
	 * @param maxDamage 0 = the item takes no damage
	 * @param excluded the caller keeps the effect at hand away from this slot; each rule says from what
	 */
	public record Slot(String id, String mergeKey, int count, int value, int damage, int maxDamage, boolean excluded) {
		public static final Slot EMPTY = new Slot("", "", 0, 0, 0, 0, false);

		public boolean isEmpty() {
			return count <= 0;
		}
	}

	public StorageEffects {
		active = List.copyOf(active);
	}

	/** Reads the first {@code visible} slots; asked again whenever the content changes. */
	public static StorageEffects of(List<Slot> slots, int visible) {
		boolean repair = false;
		boolean condense = false;
		boolean attract = false;
		int workingSlot = -1;
		List<Integer> active = new ArrayList<>();
		for (int i = 0; i < Math.min(visible, slots.size()); i++) {
			if (slots.get(i).isEmpty()) {
				continue;
			}
			switch (slots.get(i).id()) {
				case TALISMAN_OF_REPAIR -> repair = true;
				case GEM_OF_ETERNAL_DENSITY -> {
					condense = true;
					workingSlot = i;
					active.add(i);
				}
				case VOID_RING -> {
					condense = true;
					attract = true;
					workingSlot = i;
					active.add(i);
				}
				case BLACK_HOLE_BAND -> {
					attract = true;
					active.add(i);
				}
				default -> {
				}
			}
		}
		return new StorageEffects(repair, condense, attract, workingSlot, active);
	}
}
