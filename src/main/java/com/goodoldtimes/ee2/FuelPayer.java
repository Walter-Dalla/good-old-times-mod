package com.goodoldtimes.ee2;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Pays what the powers of Equivalent Exchange 2 cost, from a player's Klein stars and fuel items
 * ({@code docs/modpack/equivalent-exchange-2-materiais.md} § Como um custo é pago). Two price lists, each
 * tried in its order until one source pays the whole price, and two prices of a single source: a price is never split between two sources, nor
 * between two stars. Pure: no game class.
 */
public final class FuelPayer {
	/** The Klein stars as a source, in place of an item id. */
	private static final String KLEIN_STAR = "klein star";
	private static final Set<String> KLEIN_STARS = Set.of("good-old-times:klein_star_ein", "good-old-times:klein_star_zwei",
			"good-old-times:klein_star_drei", "good-old-times:klein_star_vier", "good-old-times:klein_star_sphere",
			"good-old-times:klein_star_omega");

	/** What one unit of essence costs in each source. */
	private static final List<Price> ESSENCE = List.of(
			new Price(KLEIN_STAR, 384),
			new Price("minecraft:glowstone_dust", 1),
			new Price("minecraft:gunpowder", 2),
			new Price("minecraft:coal", 6),
			new Price("minecraft:redstone", 12),
			new Price("minecraft:charcoal", 24));

	/** What one purchase takes from each source, and the fuel it gives. */
	private static final List<Reagent> REAGENTS = List.of(
			new Reagent(new Price(KLEIN_STAR, 32), 4),
			new Reagent(new Price("good-old-times:aeternalis_fuel", 1), 1024),
			new Reagent(new Price("good-old-times:mobius_fuel", 1), 256),
			new Reagent(new Price("minecraft:glowstone", 1), 192),
			new Reagent(new Price("good-old-times:alchemical_coal", 1), 64),
			new Reagent(new Price("minecraft:glowstone_dust", 1), 48),
			new Reagent(new Price("minecraft:gunpowder", 1), 24),
			new Reagent(new Price("minecraft:coal", 1), 16),
			new Reagent(new Price("minecraft:redstone", 1), 8),
			new Reagent(new Price("minecraft:charcoal", 1), 4));

	/** Ticks of effect that go for one point of fuel when a purchase buys time. */
	private static final int TICKS_PER_FUEL = 16;

	private FuelPayer() {
	}

	/**
	 * One of the 36 slots of the player's inventory, armour and off hand apart, in its order.
	 *
	 * @param id     the item's id; empty in an empty slot
	 * @param points what the Klein star holds; 0 in any other item
	 */
	public record Slot(String id, int count, long points) {
		public static final Slot EMPTY = new Slot("", 0, 0);
	}

	/**
	 * What a purchase leaves.
	 *
	 * @param slots the inventory afterwards, slot by slot
	 * @param fuel  what it gave: fuel to add to the item's meter, or the ticks its effect lasts from now on
	 */
	public record Purchase(List<Slot> slots, int fuel) {
	}

	/** Amount of an item, or points of a star when {@code source} is {@link #KLEIN_STAR}. */
	private record Price(String source, long amount) {
	}

	private record Reagent(Price price, int fuel) {
	}

	/** Pays {@code units}, 1 or more, of essence: the inventory afterwards, slot by slot, or empty when no source pays it whole. */
	public static Optional<List<Slot>> payEssence(List<Slot> inventory, int units) {
		if (units < 1) {
			throw new IllegalArgumentException("units " + units);
		}
		for (Price price : ESSENCE) {
			Optional<List<Slot>> paid = pay(inventory, price.source(), price.amount() * units);
			if (paid.isPresent()) {
				return paid;
			}
		}
		return Optional.empty();
	}

	/** Buys once from the first source that has it, however much fuel is needed; empty when none has. */
	public static Optional<Purchase> buyReagent(List<Slot> inventory) {
		for (Reagent reagent : REAGENTS) {
			Optional<List<Slot>> paid = pay(inventory, reagent.price().source(), reagent.price().amount());
			if (paid.isPresent()) {
				return Optional.of(new Purchase(paid.get(), reagent.fuel()));
			}
		}
		return Optional.empty();
	}

	/** {@link #buyReagent} from the same sources in the same order, but what it gives is ticks of effect. */
	public static Optional<Purchase> buyDuration(List<Slot> inventory) {
		return buyReagent(inventory).map(bought -> new Purchase(bought.slots(), bought.fuel() * TICKS_PER_FUEL));
	}

	/** Pays {@code count}, 1 or more, of one item across the stacks in order, or empty when together they have fewer. */
	public static Optional<List<Slot>> payItem(List<Slot> inventory, String id, int count) {
		return payInItems(inventory, id, atLeastOne(count));
	}

	/** Pays {@code points}, 1 or more, from the first Klein star that holds them all, or empty when none does. */
	public static Optional<List<Slot>> payStar(List<Slot> inventory, int points) {
		return payFromOneStar(inventory, atLeastOne(points));
	}

	private static int atLeastOne(int amount) {
		if (amount < 1) {
			throw new IllegalArgumentException("amount " + amount);
		}
		return amount;
	}

	private static Optional<List<Slot>> pay(List<Slot> inventory, String source, long amount) {
		return source.equals(KLEIN_STAR) ? payFromOneStar(inventory, amount) : payInItems(inventory, source, amount);
	}

	/** From the first star that holds it all. */
	private static Optional<List<Slot>> payFromOneStar(List<Slot> inventory, long amount) {
		for (int at = 0; at < inventory.size(); at++) {
			Slot slot = inventory.get(at);
			if (!KLEIN_STARS.contains(slot.id())) {
				continue;
			}
			KleinStarRule.Change change = KleinStarRule.take(slot.points(), amount);
			if (change.done()) {
				List<Slot> after = new ArrayList<>(inventory);
				after.set(at, new Slot(slot.id(), slot.count(), change.points()));
				return Optional.of(List.copyOf(after));
			}
		}
		return Optional.empty();
	}

	/** Across the stacks in order, only when together they have it all. */
	private static Optional<List<Slot>> payInItems(List<Slot> inventory, String id, long amount) {
		long left = amount;
		List<Slot> after = new ArrayList<>(inventory);
		for (int at = 0; at < inventory.size() && left > 0; at++) {
			Slot slot = inventory.get(at);
			if (slot.id().equals(id)) {
				int taken = (int) Math.min(left, slot.count());
				left -= taken;
				after.set(at, taken == slot.count() ? Slot.EMPTY : new Slot(id, slot.count() - taken, slot.points()));
			}
		}
		return left > 0 ? Optional.empty() : Optional.of(List.copyOf(after));
	}
}
