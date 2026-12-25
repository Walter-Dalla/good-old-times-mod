package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.goodoldtimes.ee2.FuelPayer.Purchase;
import com.goodoldtimes.ee2.FuelPayer.Slot;

/** The two price lists, source by source, and how a price is taken from the inventory. */
class FuelPayerTest {
	private static final String DUST = "minecraft:glowstone_dust";
	private static final String GUNPOWDER = "minecraft:gunpowder";
	private static final String COAL = "minecraft:coal";
	private static final String REDSTONE = "minecraft:redstone";
	private static final String CHARCOAL = "minecraft:charcoal";

	// The essence list.

	@Test
	void essenceFromAStar() {
		assertEquals(paid(star(0)), FuelPayer.payEssence(List.of(star(384)), 1));
		assertEquals(paid(star(0)), FuelPayer.payEssence(List.of(star(1920)), 5));
		assertEquals(Optional.empty(), FuelPayer.payEssence(List.of(star(1919)), 5));
	}

	@Test
	void essenceFromGlowstoneDustWhenTheStarLacksOnePoint() {
		assertEquals(paid(star(383), Slot.EMPTY), FuelPayer.payEssence(List.of(star(383), item(DUST, 1)), 1));
	}

	@Test
	void essenceFromTheFirstStarThatHoldsTheWholePrice() {
		assertEquals(paid(star(200), star(16), star(9000)), FuelPayer.payEssence(List.of(star(200), star(400), star(9000)), 1));
	}

	@Test
	void essenceIsNotSplitBetweenTwoStars() {
		assertEquals(Optional.empty(), FuelPayer.payEssence(List.of(star(200), star(200)), 1));
	}

	@Test
	void essenceFromAStarOfAnyLevel() {
		for (String name : List.of("ein", "zwei", "drei", "vier", "sphere", "omega")) {
			String id = "good-old-times:klein_star_" + name;
			assertEquals(paid(new Slot(id, 1, 1)), FuelPayer.payEssence(List.of(new Slot(id, 1, 385)), 1), id);
		}
	}

	/** Item, how many one unit costs. */
	static Stream<Arguments> essenceItems() {
		return Stream.of(Arguments.of(DUST, 1), Arguments.of(GUNPOWDER, 2), Arguments.of(COAL, 6), Arguments.of(REDSTONE, 12),
				Arguments.of(CHARCOAL, 24));
	}

	@ParameterizedTest
	@MethodSource("essenceItems")
	void essenceFromItems(String id, int perUnit) {
		assertEquals(paid(item(id, 1)), FuelPayer.payEssence(List.of(item(id, perUnit + 1)), 1));
		assertEquals(paid(Slot.EMPTY), FuelPayer.payEssence(List.of(item(id, 2 * perUnit)), 2));
		assertEquals(Optional.empty(), FuelPayer.payEssence(List.of(item(id, 2 * perUnit - 1)), 2));
	}

	@Test
	void essenceTriesItsSourcesInOrder() {
		List<Slot> inventory = List.of(item(CHARCOAL, 24), item(REDSTONE, 12), item(COAL, 6), item(GUNPOWDER, 2), item(DUST, 1), star(384));
		for (int at = inventory.size() - 1; at >= 0; at--) {
			List<Slot> after = new ArrayList<>(inventory);
			after.set(at, at == inventory.size() - 1 ? star(0) : Slot.EMPTY);
			inventory = FuelPayer.payEssence(inventory, 1).orElseThrow();
			assertEquals(after, inventory, "slot " + at);
		}
		assertEquals(Optional.empty(), FuelPayer.payEssence(inventory, 1));
	}

	@Test
	void essenceFromCoalInTwoStacks() {
		assertEquals(paid(Slot.EMPTY, item("minecraft:stick", 1), Slot.EMPTY),
				FuelPayer.payEssence(List.of(item(COAL, 3), item("minecraft:stick", 1), item(COAL, 3)), 1));
		assertEquals(paid(Slot.EMPTY, item(COAL, 2)), FuelPayer.payEssence(List.of(item(COAL, 4), item(COAL, 4)), 1));
	}

	@Test
	void essenceWithFiveCoalCannotBePaid() {
		List<Slot> inventory = new ArrayList<>(List.of(item(COAL, 5)));
		assertEquals(Optional.empty(), FuelPayer.payEssence(inventory, 1));
		assertEquals(List.of(item(COAL, 5)), inventory);
	}

	@Test
	void essenceIsNotSplitBetweenTwoSources() {
		assertEquals(Optional.empty(), FuelPayer.payEssence(List.of(item(COAL, 5), item(GUNPOWDER, 1)), 1));
	}

	@Test
	void essenceHasNoFreePayment() {
		assertThrows(IllegalArgumentException.class, () -> FuelPayer.payEssence(List.of(star(384)), 0));
	}

	// The reagent list.

	/** Every source at once, last of the list first; each purchase takes one unit of the best one left. */
	@Test
	void reagentsAreBoughtOneAtATimeInOrder() {
		List<Slot> inventory = List.of(item(CHARCOAL, 1), item(REDSTONE, 1), item(COAL, 1), item(GUNPOWDER, 1), item(DUST, 1),
				item("good-old-times:alchemical_coal", 1), item("minecraft:glowstone", 1), item("good-old-times:mobius_fuel", 1),
				item("good-old-times:aeternalis_fuel", 1), star(32));
		int[] fuel = {4, 8, 16, 24, 48, 64, 192, 256, 1024, 4};
		for (int at = inventory.size() - 1; at >= 0; at--) {
			List<Slot> after = new ArrayList<>(inventory);
			after.set(at, at == inventory.size() - 1 ? star(0) : Slot.EMPTY);
			Purchase purchase = FuelPayer.buyReagent(inventory).orElseThrow();
			assertEquals(new Purchase(after, fuel[at]), purchase, "slot " + at);
			inventory = purchase.slots();
		}
		assertEquals(Optional.empty(), FuelPayer.buyReagent(inventory));
	}

	@Test
	void reagentFromAStarTakesThirtyTwoPointsHoweverManyItHolds() {
		assertEquals(Optional.of(new Purchase(List.of(star(968)), 4)), FuelPayer.buyReagent(List.of(star(1000))));
		assertEquals(Optional.empty(), FuelPayer.buyReagent(List.of(star(31), star(31))));
	}

	@Test
	void reagentFromAStackTakesOneItem() {
		assertEquals(Optional.of(new Purchase(List.of(item(COAL, 63), item(COAL, 64)), 16)),
				FuelPayer.buyReagent(List.of(item(COAL, 64), item(COAL, 64))));
	}

	// Time, from the same list.

	/** The original's own numbers of ticks, a separate list there. */
	@Test
	void durationIsBoughtFromTheSameSourcesInTheSameOrder() {
		List<Slot> inventory = List.of(item(CHARCOAL, 1), item(REDSTONE, 1), item(COAL, 1), item(GUNPOWDER, 1), item(DUST, 1),
				item("good-old-times:alchemical_coal", 1), item("minecraft:glowstone", 1), item("good-old-times:mobius_fuel", 1),
				item("good-old-times:aeternalis_fuel", 1), star(32));
		int[] ticks = {64, 128, 256, 384, 768, 1024, 3072, 4096, 16384, 64};
		for (int at = inventory.size() - 1; at >= 0; at--) {
			List<Slot> after = new ArrayList<>(inventory);
			after.set(at, at == inventory.size() - 1 ? star(0) : Slot.EMPTY);
			Purchase purchase = FuelPayer.buyDuration(inventory).orElseThrow();
			assertEquals(new Purchase(after, ticks[at]), purchase, "slot " + at);
			inventory = purchase.slots();
		}
		assertEquals(Optional.empty(), FuelPayer.buyDuration(inventory));
	}

	// A price in one item, or in the points of one star.

	@Test
	void anItemIsPaidAcrossTheStacksInOrder() {
		assertEquals(paid(Slot.EMPTY, item(COAL, 9), item("minecraft:dirt", 4), item("minecraft:dirt", 8)),
				FuelPayer.payItem(List.of(item("minecraft:dirt", 6), item(COAL, 9), item("minecraft:dirt", 12), item("minecraft:dirt", 8)), "minecraft:dirt", 14));
	}

	@Test
	void anItemIsPaidWholeOrNotAtAll() {
		assertEquals(paid(Slot.EMPTY, Slot.EMPTY), FuelPayer.payItem(List.of(item(REDSTONE, 6), item(REDSTONE, 8)), REDSTONE, 14));
		assertEquals(Optional.empty(), FuelPayer.payItem(List.of(item(REDSTONE, 6), item(REDSTONE, 7)), REDSTONE, 14));
		assertEquals(Optional.empty(), FuelPayer.payItem(List.of(star(9000)), REDSTONE, 1));
	}

	@Test
	void theFirstStarThatHoldsThePointsPaysThem() {
		assertEquals(paid(star(13), star(0), star(50)), FuelPayer.payStar(List.of(star(13), star(14), star(50)), 14));
		assertEquals(Optional.empty(), FuelPayer.payStar(List.of(star(40), star(40), item(DUST, 64)), 64));
	}

	@Test
	void nothingIsPaidForFree() {
		assertThrows(IllegalArgumentException.class, () -> FuelPayer.payItem(List.of(item(COAL, 1)), COAL, 0));
		assertThrows(IllegalArgumentException.class, () -> FuelPayer.payStar(List.of(star(1)), 0));
	}

	private static Slot star(long points) {
		return new Slot("good-old-times:klein_star_ein", 1, points);
	}

	private static Slot item(String id, int count) {
		return new Slot(id, count, 0);
	}

	private static Optional<List<Slot>> paid(Slot... after) {
		return Optional.of(Arrays.asList(after));
	}
}
