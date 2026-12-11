package com.goodoldtimes.ironchests;

/**
 * Pixel positions inside a chest screen, shared by the menu (slot positions)
 * and the screen (background drawing). Every slot is 18 px apart.
 */
public final class ChestLayout {
	public static final int SLOT_PITCH = 18;
	public static final int CHEST_LEFT = 12;
	public static final int CHEST_TOP = 8;
	/** Width of the 9-slot player inventory and hotbar. */
	public static final int PLAYER_INVENTORY_WIDTH = 9 * SLOT_PITCH;

	private ChestLayout() {
	}

	public static int chestSlotX(ChestVariant variant, int index) {
		return CHEST_LEFT + (index % variant.columns()) * SLOT_PITCH;
	}

	public static int chestSlotY(ChestVariant variant, int index) {
		return CHEST_TOP + (index / variant.columns()) * SLOT_PITCH;
	}

	/** X of the first column of the player inventory and of the hotbar. */
	public static int playerInventoryLeft(ChestVariant variant) {
		return (variant.screenWidth() - PLAYER_INVENTORY_WIDTH) / 2 + 1;
	}

	/** Y of player inventory row {@code row} (0..2, top to bottom). */
	public static int playerInventoryRowY(ChestVariant variant, int row) {
		return variant.screenHeight() - (4 - row) * SLOT_PITCH - 10;
	}

	public static int hotbarY(ChestVariant variant) {
		return variant.screenHeight() - 24;
	}
}
