package com.goodoldtimes.portalgun.rule;

import java.util.List;
import java.util.Optional;

/**
 * The gun's own rules, with no game class: which colour it may fire, the reset, the furnace and the
 * merge of two single guns. The spec is the section "Arma" of {@code docs/modpack/portal-gun.md}.
 */
public final class GunRule {
	/** Pack option {@code canShootPortalsThroughGlass = 0}: glass and panes stop the projectile. */
	public static final boolean SHOOT_THROUGH_GLASS = false;
	/** Pack option {@code autoMergeGuns = 1}: a blue and an orange single gun merge in the inventory. */
	public static final boolean AUTO_MERGE = true;
	/** Pack option {@code equipPortalGunSound = 1}: selecting the gun plays the equip sound. */
	public static final boolean EQUIP_SOUND = true;

	/** Channel of the gun a merge leaves; it also is the only channel a single gun has. */
	public static final PortalChannel MERGED_CHANNEL = PortalChannel.DEF;
	/** Last colour of the gun a merge leaves. */
	public static final PortalColour MERGED_LAST = PortalColour.BLUE;

	private GunRule() {
	}

	/** A gun that fires one colour only, or {@link #NONE} for a gun that fires both. */
	public enum Single {
		NONE,
		BLUE,
		ORANGE;

		/** The single gun of {@code colour}. */
		public static Single of(PortalColour colour) {
			return colour == PortalColour.BLUE ? BLUE : ORANGE;
		}
	}

	/** Whether a gun may fire {@code colour}: a single gun fires only its own. */
	public static boolean canFire(Single single, PortalColour colour) {
		return single == Single.NONE || single == Single.of(colour);
	}

	/** Whether the reset key closes the portals of the gun: not on a single gun. */
	public static boolean canReset(Single single) {
		return single == Single.NONE;
	}

	/**
	 * What the furnace makes of a plain gun of {@link PortalChannel#DEF}: the single gun of the
	 * colour it last fired. A dyed or single gun is no furnace input.
	 */
	public static Single smelted(PortalColour last) {
		return Single.of(last);
	}

	/**
	 * The two slots of an inventory merge: the slot {@code keep} becomes a plain gun
	 * ({@link #MERGED_CHANNEL}, {@link Single#NONE}, {@link #MERGED_LAST}) and the slot
	 * {@code empty} is emptied.
	 */
	public record Merge(int keep, int empty) {
	}

	/**
	 * The merge of the first blue single gun and the first orange single gun of an inventory, the
	 * lower of the two slots keeping the merged gun; empty when one of them is missing.
	 *
	 * @param slots the single kind of each slot in order; {@code null} or {@link Single#NONE} for a
	 *              slot that holds no single gun
	 */
	public static Optional<Merge> merge(List<Single> slots) {
		if (!AUTO_MERGE) {
			return Optional.empty();
		}
		int blue = -1;
		int orange = -1;
		for (int i = 0; i < slots.size(); i++) {
			Single kind = slots.get(i);
			if (kind == Single.BLUE && blue == -1) {
				blue = i;
			} else if (kind == Single.ORANGE && orange == -1) {
				orange = i;
			}
		}
		if (blue == -1 || orange == -1) {
			return Optional.empty();
		}
		return Optional.of(new Merge(Math.min(blue, orange), Math.max(blue, orange)));
	}
}
