package com.goodoldtimes.ic2.brew;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Drawing a barrel, its ratios and the packed value of a drink. */
class BoozeTest {
	private static BarrelRule beer(int amount, int wheat, int hops) {
		return BarrelRule.restore(BarrelRule.BEER, amount, 0, true, 3, wheat, hops, 0, 0, 0);
	}

	private static Booze drawn(int amount, int wheat, int hops) {
		return Booze.of(beer(amount, wheat, hops));
	}

	@Test
	void theRatioBandsOfABeer() {
		assertEquals(new Booze(1, 10, 4, 1, 0, 0), drawn(10, 10, 3));
		assertEquals(new Booze(1, 10, 4, 1, 0, 0), drawn(10, 9, 3));
		assertEquals(new Booze(1, 10, 5, 3, 0, 0), drawn(10, 10, 10));
		assertEquals(new Booze(1, 10, 3, 0, 0, 0), drawn(10, 10, 0));
		assertEquals(new Booze(1, 32, 3, 1, 0, 0), drawn(32, 24, 8));
		assertEquals(new Booze(1, 5, 6, 0, 0, 0), drawn(5, 12, 0));
		assertEquals(new Booze(1, 10, 6, 2, 0, 0), drawn(10, 16, 8));
	}

	@Test
	void theEdgesOfTheHopsBands() {
		assertEquals(0, drawn(10, 4, 1).hopsRatio());
		assertEquals(1, drawn(10, 7, 2).hopsRatio());
		assertEquals(2, drawn(10, 2, 1).hopsRatio());
		assertEquals(3, drawn(10, 10, 6).hopsRatio());
		assertEquals(3, drawn(10, 10, 19).hopsRatio());
		assertEquals(4, drawn(10, 3, 6).hopsRatio());
		assertEquals(4, drawn(10, 10, 20).hopsRatio());
		assertEquals(5, drawn(10, 2, 6).hopsRatio());
		assertEquals(6, drawn(10, 2, 8).hopsRatio());
		assertEquals(6, drawn(10, 2, 9).hopsRatio());
		assertEquals(0, drawn(10, 2, 9).timeRatio());
	}

	@Test
	void theEdgesOfTheSolidBands() {
		assertEquals(0, drawn(10, 5, 0).solidRatio());
		assertEquals(0, drawn(12, 5, 0).solidRatio());
		assertEquals(2, drawn(10, 6, 0).solidRatio());
		assertEquals(3, drawn(10, 2, 8).solidRatio());
		assertEquals(4, drawn(10, 2, 9).solidRatio());
		assertEquals(4, drawn(10, 19, 0).solidRatio());
		assertEquals(5, drawn(10, 23, 0).solidRatio());
		assertEquals(6, drawn(10, 24, 0).solidRatio());
		assertEquals(6, drawn(10, 39, 0).solidRatio());
		assertEquals(0, drawn(10, 39, 0).timeRatio());
	}

	@Test
	void theFirstSolidBandNeverMatches() {
		assertEquals(0, drawn(10, 4, 0).solidRatio());
		assertEquals(0, drawn(20, 9, 0).solidRatio());
	}

	@Test
	void tooMuchHopsOrSolidIsTheBlackStuff() {
		assertEquals(new Booze(1, 10, 4, 0, 5, 0), drawn(10, 2, 10));
		assertEquals(new Booze(1, 10, 0, 0, 5, 0), drawn(10, 0, 5));
		assertEquals(new Booze(1, 10, 0, 0, 5, 0), drawn(10, 40, 0));
	}

	@Test
	void theRecipeIsFixedOnceAndIngredientsAreRefusedAfter() {
		BarrelRule barrel = beer(10, 10, 3);
		Booze first = barrel.drawMug();
		assertEquals(new Booze(1, 10, 4, 1, 0, 0), first);
		assertFalse(barrel.detailed());
		assertEquals(9, barrel.amount());
		assertEquals(new Booze(1, 9, 4, 1, 0, 0), barrel.drawMug());
		assertEquals(0, barrel.fill(BarrelRule.Input.WHEAT, 1, false, new BarrelRuleTest.Coins()));
	}

	@Test
	void theLastDrawResetsTheBarrel() {
		BarrelRule barrel = BarrelRule.restore(BarrelRule.BEER, 1, 50, false, 3, 10, 10, 4, 3, 2);
		assertEquals(new Booze(1, 1, 4, 3, 2, 0), barrel.drawMug());
		assertTrue(barrel.isEmpty());
		assertEquals(BarrelRule.EMPTY, barrel.type());
		assertTrue(barrel.detailed());
		assertEquals(0, barrel.wheat());
		assertEquals(0, barrel.hops());
		assertEquals(0, barrel.solidRatio());
		assertEquals(0, barrel.hopsRatio());
		assertEquals(0, barrel.timeRatio());
		assertNull(barrel.drawMug());
		assertFalse(barrel.drain(1));
		assertFalse(beer(3, 0, 0).drain(4));
	}

	@Test
	void theTimeARumNeeds() {
		assertEquals(1200, BarrelRule.rumTimeNeeded(1));
		assertEquals(2280, BarrelRule.rumTimeNeeded(2));
		assertEquals(7562, BarrelRule.rumTimeNeeded(10));
		assertEquals(9056, BarrelRule.rumTimeNeeded(20));
		assertEquals(7830, BarrelRule.rumTimeNeeded(32));
	}

	@Test
	void drawingUnfinishedRumStartsItsAgeOver() {
		BarrelRule rum = BarrelRule.restore(BarrelRule.RUM, 10, 7561, true, 3, 0, 0, 0, 0, 0);
		assertEquals(new Booze(2, 10, 0, 0, 0, 99), rum.drawMug());
		assertEquals(9, rum.amount());
		assertEquals(0, rum.age());
	}

	@Test
	void drawingFinishedRumKeepsWholeMultiplesOfItsTime() {
		BarrelRule rum = BarrelRule.restore(BarrelRule.RUM, 10, 7562, true, 3, 0, 0, 0, 0, 0);
		assertEquals(new Booze(2, 10, 0, 0, 0, 100), rum.drawMug());
		assertEquals(7164, rum.age());
		BarrelRule old = BarrelRule.restore(BarrelRule.RUM, 10, 7562 * 3, true, 3, 0, 0, 0, 0, 0);
		assertEquals(100, Booze.of(old).rumProgress());
		old.drain(1);
		assertEquals(21492, old.age());
	}

	@Test
	void rumTooOldOverflowsAsIn195b() {
		BarrelRule edge = BarrelRule.restore(BarrelRule.RUM, 10, 21474836, true, 3, 0, 0, 0, 0, 0);
		assertEquals(100, edge.rumProgress());
		BarrelRule old = BarrelRule.restore(BarrelRule.RUM, 10, 21474837, true, 3, 0, 0, 0, 0, 0);
		Booze mug = old.drawMug();
		assertEquals(-283983, mug.rumProgress());
		assertEquals(49, Booze.unpack(mug.packed()).rumProgress());
		assertEquals(-20338596, old.age());
		assertEquals(1, old.fill(BarrelRule.Input.SUGAR_CANE, 1, false, new BarrelRuleTest.Coins()));
	}

	@Test
	void anEmptyBarrelHasNoRumProgress() {
		assertEquals(0, new BarrelRule().rumProgress());
		assertEquals(0, BarrelRule.restore(BarrelRule.RUM, 0, 500, true, 0, 0, 0, 0, 0, 0).rumProgress());
	}

	@Test
	void packedValuesAreThoseOf125() {
		assertEquals(1573, drawn(10, 10, 3).packed());
		assertEquals(37, drawn(10, 4, 0).packed());
		assertEquals(3749, drawn(10, 10, 10).packed());
		assertEquals(41509, drawn(10, 2, 10).packed());
		assertEquals(40997, drawn(10, 0, 5).packed());
		assertEquals(421, drawn(10, 10, 0).packed());
		assertEquals(1533, drawn(32, 24, 8).packed());
		assertEquals(1, drawn(1, 0, 0).packed());
		assertEquals(6438, Booze.of(BarrelRule.restore(BarrelRule.RUM, 10, 3781, true, 0, 0, 0, 0, 0, 0)).packed());
		assertEquals(12838, Booze.of(BarrelRule.restore(BarrelRule.RUM, 10, 7562 * 3, true, 0, 0, 0, 0, 0, 0)).packed());
		assertEquals(0, Booze.of(new BarrelRule()).packed());
	}

	@Test
	void unpackingGivesTheSameDrinkBack() {
		assertEquals(new Booze(1, 10, 4, 1, 0, 0), Booze.unpack(1573));
		assertEquals(new Booze(1, 10, 4, 0, 5, 0), Booze.unpack(41509));
		assertEquals(new Booze(2, 10, 0, 0, 0, 50), Booze.unpack(6438));
		assertEquals(new Booze(2, 10, 0, 0, 0, 100), Booze.unpack(12838));
		assertEquals(Booze.EMPTY, Booze.unpack(0));
		Booze drink = new Booze(1, 32, 6, 6, 4, 0);
		assertEquals(drink, Booze.unpack(drink.packed()));
	}

	@Test
	void aBarrelItemPlacesBackItsDrink() {
		BarrelRule beer = BarrelRule.placed(Booze.unpack(1573));
		assertEquals(BarrelRule.BEER, beer.type());
		assertEquals(10, beer.amount());
		assertFalse(beer.detailed());
		assertEquals(4, beer.solidRatio());
		assertEquals(1, beer.hopsRatio());
		assertEquals(0, beer.timeRatio());
		BarrelRule rum = BarrelRule.placed(Booze.unpack(6438));
		assertEquals(BarrelRule.RUM, rum.type());
		assertTrue(rum.detailed());
		assertEquals(3781, rum.age());
		assertTrue(BarrelRule.placed(Booze.EMPTY).isEmpty());
	}

	@Test
	void namesOfTheDrinks() {
		assertEquals("Strong Alcfree Brew", new Booze(1, 10, 4, 1, 0, 0).name());
		assertEquals("Beer", new Booze(1, 10, 3, 3, 2, 0).name());
		assertEquals("Watery Soup Dragonblood", new Booze(1, 10, 0, 0, 4, 0).name());
		assertEquals("Stodge Black Ale", new Booze(1, 10, 6, 6, 3, 0).name());
		assertEquals("Thick Full Youngster", new Booze(1, 10, 5, 5, 1, 0).name());
		assertEquals("Clear White Beer", new Booze(1, 10, 1, 2, 2, 0).name());
		assertEquals("Lite Dark Brew", new Booze(1, 10, 2, 4, 0, 0).name());
		assertEquals("Black Stuff", new Booze(1, 10, 4, 0, 5, 0).name());
		assertEquals("Rum", new Booze(2, 10, 0, 0, 0, 40).name());
		assertEquals("Zero", Booze.EMPTY.name());
	}
}
