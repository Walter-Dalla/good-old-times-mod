package com.goodoldtimes.ic2.brew;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.ic2.brew.BarrelRule.Input;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** A barrel while it is filled and while it ages. */
class BarrelRuleTest {
	/** A random whose coins are given in order; any other draw fails the test. */
	static final class Coins extends Random {
		private final Deque<Boolean> coins;

		Coins(Boolean... coins) {
			this.coins = new ArrayDeque<>(List.of(coins));
		}

		@Override
		public boolean nextBoolean() {
			return coins.removeFirst();
		}

		@Override
		protected int next(int bits) {
			throw new AssertionError("unexpected draw");
		}

		boolean used() {
			return coins.isEmpty();
		}
	}

	private static BarrelRule beer(int timeRatio, int age) {
		return BarrelRule.restore(BarrelRule.BEER, 10, age, true, 0, 5, 5, 0, 0, timeRatio);
	}

	@Test
	void aNewBarrelIsEmptyAndDetailed() {
		BarrelRule barrel = new BarrelRule();
		assertTrue(barrel.isEmpty());
		assertTrue(barrel.detailed());
		assertEquals(BarrelRule.EMPTY, barrel.type());
	}

	@Test
	void aWaterBucketAddsOneLitreUpTo32() {
		BarrelRule barrel = new BarrelRule();
		assertEquals(1, barrel.fill(Input.WATER_BUCKET, 1, false, new Coins()));
		assertEquals(BarrelRule.BEER, barrel.type());
		assertEquals(1, barrel.amount());
		BarrelRule full = BarrelRule.restore(BarrelRule.BEER, 32, 0, true, 0, 0, 0, 0, 0, 0);
		assertEquals(0, full.fill(Input.WATER_BUCKET, 1, false, new Coins()));
		BarrelRule drawn = BarrelRule.restore(BarrelRule.BEER, 5, 0, false, 0, 0, 0, 0, 0, 0);
		assertEquals(0, drawn.fill(Input.WATER_BUCKET, 1, false, new Coins()));
		BarrelRule rum = BarrelRule.restore(BarrelRule.RUM, 5, 0, true, 0, 0, 0, 0, 0, 0);
		assertEquals(0, rum.fill(Input.WATER_BUCKET, 1, false, new Coins()));
	}

	@Test
	void waterCellsGoByTheStackUpTo32OrOneWhenSneaking() {
		BarrelRule barrel = BarrelRule.restore(BarrelRule.BEER, 20, 0, true, 0, 0, 0, 0, 0, 0);
		assertEquals(12, barrel.fill(Input.WATER_CELL, 64, false, new Coins()));
		assertEquals(32, barrel.amount());
		assertEquals(0, barrel.fill(Input.WATER_CELL, 64, false, new Coins()));
		BarrelRule empty = new BarrelRule();
		assertEquals(1, empty.fill(Input.WATER_CELL, 10, true, new Coins()));
		assertEquals(1, empty.amount());
		assertEquals(10, empty.fill(Input.WATER_CELL, 10, false, new Coins()));
		assertEquals(11, empty.amount());
	}

	@Test
	void wheatAndHopsGoUpTo64AndRestartAYoungBrew() {
		BarrelRule barrel = beer(0, 500);
		assertEquals(59, barrel.fill(Input.WHEAT, 64, false, new Coins()));
		assertEquals(64, barrel.wheat());
		assertEquals(0, barrel.age());
		assertEquals(0, barrel.fill(Input.WHEAT, 64, false, new Coins()));
		assertEquals(1, barrel.fill(Input.HOPS, 64, true, new Coins()));
		assertEquals(6, barrel.hops());
		BarrelRule empty = new BarrelRule();
		assertEquals(3, empty.fill(Input.HOPS, 3, false, new Coins()));
		assertEquals(BarrelRule.BEER, empty.type());
		assertEquals(3, empty.hops());
	}

	@Test
	void ingredientsNeedADetailedBeerOrEmptyBarrel() {
		BarrelRule drawn = BarrelRule.restore(BarrelRule.BEER, 5, 0, false, 0, 0, 0, 0, 0, 0);
		assertEquals(0, drawn.fill(Input.WHEAT, 1, false, new Coins()));
		assertEquals(0, drawn.fill(Input.HOPS, 1, false, new Coins()));
		assertEquals(0, drawn.fill(Input.WATER_CELL, 1, false, new Coins()));
		BarrelRule rum = BarrelRule.restore(BarrelRule.RUM, 5, 0, true, 0, 0, 0, 0, 0, 0);
		assertEquals(0, rum.fill(Input.WHEAT, 1, false, new Coins()));
		assertEquals(0, rum.fill(Input.HOPS, 1, false, new Coins()));
	}

	@Test
	void sugarCaneMakesRumWhileYoung() {
		BarrelRule barrel = new BarrelRule();
		assertEquals(32, barrel.fill(Input.SUGAR_CANE, 64, false, new Coins()));
		assertEquals(BarrelRule.RUM, barrel.type());
		assertEquals(32, barrel.amount());
		BarrelRule young = BarrelRule.restore(BarrelRule.RUM, 4, 600, true, 0, 0, 0, 0, 0, 0);
		assertEquals(1, young.fill(Input.SUGAR_CANE, 64, true, new Coins()));
		assertEquals(5, young.amount());
		BarrelRule old = BarrelRule.restore(BarrelRule.RUM, 4, 601, true, 0, 0, 0, 0, 0, 0);
		assertEquals(0, old.fill(Input.SUGAR_CANE, 64, false, new Coins()));
		assertEquals(0, beer(0, 0).fill(Input.SUGAR_CANE, 1, false, new Coins()));
	}

	@Test
	void ingredientsDisturbAnAgedBeer() {
		BarrelRule one = beer(1, 100);
		one.fill(Input.WHEAT, 1, false, new Coins(true));
		assertEquals(0, one.timeRatio());
		assertEquals(100, one.age());

		BarrelRule spoiled = beer(1, 100);
		spoiled.fill(Input.HOPS, 1, false, new Coins(false, true));
		assertEquals(5, spoiled.timeRatio());

		BarrelRule kept = beer(1, 100);
		Coins coins = new Coins(false, false);
		kept.fill(Input.WHEAT, 1, false, coins);
		assertEquals(1, kept.timeRatio());
		assertTrue(coins.used());

		BarrelRule two = beer(2, 0);
		two.fill(Input.WHEAT, 1, false, new Coins(true));
		assertEquals(5, two.timeRatio());
		BarrelRule twoKept = beer(2, 0);
		twoKept.fill(Input.WHEAT, 1, false, new Coins(false));
		assertEquals(2, twoKept.timeRatio());

		BarrelRule three = beer(3, 0);
		three.fill(Input.HOPS, 1, false, new Coins());
		assertEquals(5, three.timeRatio());
	}

	@Test
	void theStepAgesOfABeer() {
		assertEquals(24000.0, BarrelRule.beerStepAge(0));
		assertEquals(72000.0, BarrelRule.beerStepAge(1));
		assertEquals(216000.0, BarrelRule.beerStepAge(2));
		assertEquals(648000.0, BarrelRule.beerStepAge(3));
		assertEquals(17496000.0, BarrelRule.beerStepAge(4));
	}

	@Test
	void aBeerAgesOneStepAndStartsTheAgeOver() {
		BarrelRule barrel = beer(0, 0);
		tick(barrel, 23999);
		assertEquals(0, barrel.timeRatio());
		assertEquals(23999, barrel.age());
		tick(barrel, 1);
		assertEquals(1, barrel.timeRatio());
		assertEquals(0, barrel.age());
		tick(barrel, 72000 + 216000);
		assertEquals(3, barrel.timeRatio());
		assertEquals(0, barrel.age());
	}

	@Test
	void dragonbloodTakes17496000TicksAndNothingPassesFive() {
		BarrelRule barrel = beer(4, 0);
		tick(barrel, 17495999);
		assertEquals(4, barrel.timeRatio());
		tick(barrel, 1);
		assertEquals(5, barrel.timeRatio());
		assertEquals(0, barrel.age());
		tick(barrel, 30000000);
		assertEquals(5, barrel.timeRatio());
		assertEquals(30000000, barrel.age());
	}

	@Test
	void aTreetapOrAnEmptyBarrelStopsTheAgeing() {
		BarrelRule tapped = BarrelRule.restore(BarrelRule.BEER, 10, 0, true, 3, 0, 0, 0, 0, 0);
		assertTrue(tapped.hasTreetap());
		tick(tapped, 30000);
		assertEquals(0, tapped.age());
		BarrelRule onTop = BarrelRule.restore(BarrelRule.BEER, 10, 0, true, 1, 0, 0, 0, 0, 0);
		assertFalse(onTop.hasTreetap());
		tick(onTop, 30000);
		assertEquals(1, onTop.timeRatio());
		BarrelRule empty = new BarrelRule();
		tick(empty, 100);
		assertEquals(0, empty.age());
		BarrelRule rum = BarrelRule.restore(BarrelRule.RUM, 10, 0, true, 0, 0, 0, 0, 0, 0);
		tick(rum, 50000);
		assertEquals(50000, rum.age());
		assertEquals(0, rum.timeRatio());
	}

	private static void tick(BarrelRule barrel, int ticks) {
		for (int i = 0; i < ticks; i++) {
			barrel.tick();
		}
	}
}
