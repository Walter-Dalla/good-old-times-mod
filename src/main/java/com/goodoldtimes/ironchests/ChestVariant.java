package com.goodoldtimes.ironchests;

/**
 * The chest tiers of Iron Chests. The copper tier is the game's own copper chest,
 * so it has no variant here.
 */
public enum ChestVariant {
	IRON("iron_chest", 9, 6, 184, 202, false),
	GOLD("gold_chest", 9, 9, 184, 256, false),
	DIAMOND("diamond_chest", 12, 9, 238, 256, false),
	SILVER("silver_chest", 9, 8, 184, 238, false),
	CRYSTAL("crystal_chest", 12, 9, 238, 256, true);

	private final String id;
	private final int columns;
	private final int rows;
	private final int screenWidth;
	private final int screenHeight;
	private final boolean transparent;

	ChestVariant(String id, int columns, int rows, int screenWidth, int screenHeight, boolean transparent) {
		this.id = id;
		this.columns = columns;
		this.rows = rows;
		this.screenWidth = screenWidth;
		this.screenHeight = screenHeight;
		this.transparent = transparent;
	}

	/** Registry path of the chest block. */
	public String id() {
		return id;
	}

	public int slots() {
		return columns * rows;
	}

	public int columns() {
		return columns;
	}

	public int rows() {
		return rows;
	}

	public int screenWidth() {
		return screenWidth;
	}

	public int screenHeight() {
		return screenHeight;
	}

	/** Whether the contents show through the chest (the crystal chest). */
	public boolean transparent() {
		return transparent;
	}
}
