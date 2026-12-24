package com.goodoldtimes.ic2.item;

/**
 * The nano saber: its damage and what it spends while on. The spec is the "Sabre nano" section of
 * {@code docs/modpack/industrialcraft-2-ferramentas.md}.
 */
public final class SaberRule {
	/** Charge, transfer limit and tier of the saber. */
	public static final int CAPACITY = 40000;
	public static final int LIMIT = 128;
	public static final int TIER = 2;
	/** Damage of a hit with the saber on and off. */
	public static final int DAMAGE_ON = 20;
	public static final int DAMAGE_OFF = 4;
	/** Digging speed on cobweb while on. */
	public static final float SPEED_ON = 4.0f;
	/** EU per hit while on. */
	public static final int EU_PER_HIT = 40;
	/** EU per block broken while on. */
	public static final int EU_PER_BLOCK = 80;
	/** EU more per nano armour piece worn by a player hit while on. */
	public static final int EU_PER_NANO_PIECE = 16;
	/** While on in the hotbar: this much EU every {@link #HOTBAR_PERIOD} ticks. */
	public static final int HOTBAR_EU = 128;
	public static final int HOTBAR_PERIOD = 16;
	/** While on elsewhere in the inventory: this much EU every {@link #INVENTORY_PERIOD} ticks. */
	public static final int INVENTORY_EU = 512;
	public static final int INVENTORY_PERIOD = 64;
	/** Hotbar slots are the inventory slots below this index. */
	public static final int HOTBAR_SLOTS = 9;

	private SaberRule() {
	}

	/** Damage of a hit. */
	public static int damage(boolean on) {
		return on ? DAMAGE_ON : DAMAGE_OFF;
	}

	/** Damage of a hit with the saber on by a player with Weakness and no Strength; 0 = no hit. */
	public static double weakened(int amplifier) {
		return weakened(amplifier, 0);
	}

	/**
	 * Damage of a hit with the saber on by a player with Weakness, which takes 2 at level I and twice as
	 * much at each level after it, as in 1.2.5; 0 = no hit.
	 *
	 * @param amplifier the effect's amplifier, 0 for level I
	 * @param strength  what the Strength effect adds, 0 without it
	 */
	public static double weakened(int amplifier, double strength) {
		return Math.max(0, DAMAGE_ON + strength - (2L << Math.min(amplifier, Integer.SIZE)));
	}

	/** Whether a right-click on an off saber turns it on: it needs some charge. */
	public static boolean canTurnOn(int charge) {
		return charge > 0;
	}

	/**
	 * The drains of a hit while on, in order: one per nano piece the target player wears, then the
	 * hit itself. Each is paid on its own; every one is tried even after one failed (the failed one
	 * turns the saber off).
	 *
	 * @param nanoPiecesWorn nano armour pieces worn by the target; 0 when it is not a player
	 */
	public static int[] hitDrains(int nanoPiecesWorn) {
		int[] drains = new int[nanoPiecesWorn + 1];
		for (int i = 0; i < nanoPiecesWorn; i++) {
			drains[i] = EU_PER_NANO_PIECE;
		}
		drains[nanoPiecesWorn] = EU_PER_HIT;
		return drains;
	}

	/**
	 * EU an on saber spends this tick for being carried.
	 *
	 * @param tick the player's tick counter
	 * @param slot the inventory slot the saber is in
	 * @return 0 when nothing is due this tick
	 */
	public static int carryCost(long tick, int slot) {
		if (slot < HOTBAR_SLOTS) {
			return tick % HOTBAR_PERIOD == 0 ? HOTBAR_EU : 0;
		}
		return tick % INVENTORY_PERIOD == 0 ? INVENTORY_EU : 0;
	}

	/**
	 * Whether the saber stays on after a drain. A drain takes the whole amount or nothing; when it
	 * cannot be paid, the saber turns off.
	 *
	 * @param charge the charge before the drain, including what worn energy packs can give
	 * @param cost   the drain
	 */
	public static boolean staysOn(int charge, int cost) {
		return charge >= cost;
	}
}
