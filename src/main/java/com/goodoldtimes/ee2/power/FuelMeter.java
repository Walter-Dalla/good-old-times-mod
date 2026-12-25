package com.goodoldtimes.ee2.power;

import java.util.function.IntSupplier;

/**
 * How the items of power fill and spend the fuel written on them
 * ({@code docs/modpack/equivalent-exchange-2-poder.md} § Combustível). There is no single refill: each kind of item buys
 * in its own way, and those ways are the methods here. A {@code purchase} buys once and returns the fuel it gave, 0
 * when the player has nothing to pay with. Pure: no game class.
 */
public final class FuelMeter {
	/** What one charge level of a sword's or katar's release costs. */
	public static final int SWORD_LEVEL = 16;
	/** What one charge level of shears used on an animal costs. */
	public static final int SHEAR_LEVEL = 10;
	/** What one use of the body, soul or life stone costs. */
	public static final int STONE_USE = 4;

	private static final int SHEAR_PURCHASES = 3;
	private static final int ROD_PURCHASES = 2;

	/** What a payment leaves on the item, and whether it was paid; what was bought stays even when it was not. */
	public record Paid(int balance, boolean paid) {
	}

	/** What the shears are left with, and how many charge levels were paid. */
	public record Levels(int balance, int levels) {
	}

	private FuelMeter() {
	}

	/** The value the item keeps: 16 bits, so that a debt one past -32768 turns into 32767. */
	public static int wrap(int balance) {
		return (short) balance;
	}

	/** Takes {@code cost}, also from a meter that does not have it. */
	public static int spend(int balance, int cost) {
		return wrap(balance - cost);
	}

	/** Buys while the meter is below {@code need}, {@code maxPurchases} times at the most, until a purchase gives nothing. */
	public static int refill(int balance, int need, int maxPurchases, IntSupplier purchase) {
		int now = balance;
		for (int bought = 0; bought < maxPurchases && now < need; bought++) {
			int fuel = purchase.getAsInt();
			if (fuel == 0) {
				break;
			}
			now = wrap(now + fuel);
		}
		return now;
	}

	/** Area tools and catalysts, before each cell: one purchase when below 1. The cell is worked on when the result is above 0. */
	public static int beforeCell(int balance, IntSupplier purchase) {
		return refill(balance, 1, 1, purchase);
	}

	/** The divining rod: two purchases at the most, then it charges {@code cost} and works, paid or not. */
	public static int divine(int balance, int cost, IntSupplier purchase) {
		return spend(refill(balance, cost, ROD_PURCHASES, purchase), cost);
	}

	/** One charge level of a sword's or katar's release: buys as many times as it takes. */
	public static Paid swordLevel(int balance, IntSupplier purchase) {
		return allOrNothing(refill(balance, SWORD_LEVEL, Integer.MAX_VALUE, purchase), SWORD_LEVEL);
	}

	/**
	 * Shears on an animal, for an item of charge {@code charge}: up to three purchases before the first level and again
	 * after each one paid, the last included. Without charge nothing is bought.
	 */
	public static Levels shear(int balance, int charge, IntSupplier purchase) {
		if (charge <= 0) {
			return new Levels(balance, 0);
		}
		int now = refill(balance, SHEAR_LEVEL, SHEAR_PURCHASES, purchase);
		int levels = 0;
		while (now >= SHEAR_LEVEL && levels < charge) {
			levels++;
			now = refill(spend(now, SHEAR_LEVEL), SHEAR_LEVEL, SHEAR_PURCHASES, purchase);
		}
		return new Levels(now, levels);
	}

	/** One use of the body, soul or life stone: one purchase at the most. */
	public static Paid stoneUse(int balance, IntSupplier purchase) {
		return allOrNothing(refill(balance, STONE_USE, 1, purchase), STONE_USE);
	}

	private static Paid allOrNothing(int balance, int cost) {
		return balance >= cost ? new Paid(spend(balance, cost), true) : new Paid(balance, false);
	}
}
