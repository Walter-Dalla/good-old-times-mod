package com.goodoldtimes.redpower.world;

import java.util.List;

/**
 * How paint cans, brushes and the tools worn by crafting are spent, with no game class. A use is one
 * point of damage, whether the tool was used in the hand or stayed in the crafting grid. The uses are
 * one more than the original's maximum damage: in 1.2.5 a tool ended when its damage passed the maximum.
 */
public final class PaintRule {
	/** Uses of a coloured paint can, which then becomes the empty can. */
	public static final int CAN_USES = 16;
	/** Uses of a coloured brush, which then becomes the dry brush. */
	public static final int BRUSH_USES = 16;
	/** Uses of a wool card, which then breaks. */
	public static final int WOOL_CARD_USES = 64;
	/** Uses of a diamond drawplate, which then breaks. */
	public static final int DRAWPLATE_USES = 256;
	/** What {@link #afterUse} answers when the tool has no use left. */
	public static final int EMPTY = -1;
	/** What {@link #hotbarSlotOfDryBrush} answers when no slot serves. */
	public static final int NO_SLOT = -1;

	private static final int HOTBAR_SLOTS = 9;

	/** One inventory slot: whether it holds dry brushes, and how many items. */
	public record Slot(boolean dryBrush, int count) {
	}

	private PaintRule() {
	}

	/**
	 * The hotbar slot whose brush a can paints: the first holding exactly one dry brush, or
	 * {@link #NO_SLOT}, and then the can does nothing and loses nothing.
	 *
	 * @param inventory the player's slots, the hotbar first; those after it are never looked at
	 */
	public static int hotbarSlotOfDryBrush(List<Slot> inventory) {
		for (int index = 0; index < Math.min(HOTBAR_SLOTS, inventory.size()); index++) {
			Slot slot = inventory.get(index);
			if (slot.dryBrush() && slot.count() == 1) {
				return index;
			}
		}
		return NO_SLOT;
	}

	/**
	 * The damage of a tool after one more use, or {@link #EMPTY} when that was its last. It is also
	 * what the tool leaves in the crafting grid.
	 */
	public static int afterUse(int damage, int uses) {
		return damage + 1 >= uses ? EMPTY : damage + 1;
	}
}
