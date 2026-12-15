package com.goodoldtimes.buildcraft.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The refinery stepped tick by tick with no game. Expected numbers come from a jshell script that
 * steps the reference statements of the refinery tick, fed 10 MJ before each tick.
 */
class RefineryRuleTest {
	private static final RefineryRecipe<String> FUEL = new RefineryRecipe<>("oil", 1, null, 0, 10, "fuel", 1, 1);

	private static RefineryRule<String> refinery() {
		return new RefineryRule<>(List.of(FUEL));
	}

	private static void feedAndTick(RefineryRule<String> refinery, long from, long to) {
		for (long t = from; t <= to; t++) {
			refinery.store().receive(10, MjSide.UP);
			refinery.tick(t);
		}
	}

	@Test
	void thousandTicksAndTenThousandMjTurnAThousandUnits() {
		RefineryRule<String> refinery = refinery();
		assertEquals(1000, refinery.fill("oil", 1000, true));
		feedAndTick(refinery, 1, 1000);
		assertEquals(0, refinery.slot1().amount());
		assertEquals(1000, refinery.result().amount());
		assertEquals("fuel", refinery.result().fluid());
		assertEquals(0, refinery.store().stored());
		assertEquals(5.099997F, refinery.animationSpeed());
		assertEquals(225, refinery.animationStage());
		assertTrue(refinery.active());
		assertEquals(25, refinery.powerRequest());

		feedAndTick(refinery, 1001, 1003);
		assertEquals(1000, refinery.result().amount());
		assertEquals(30, refinery.store().stored());
		assertEquals(4.7999973F, refinery.animationSpeed());
		assertEquals(238, refinery.animationStage());
		assertFalse(refinery.active());
		assertEquals(0, refinery.powerRequest());
	}

	/** 10 units at 4 a batch: two batches, then the 2 left stay and no MJ is spent, with the recipe still matched. */
	@Test
	void aBatchOfFourLeavesWhatDoesNotMakeOne() {
		RefineryRecipe<String> biofuel = new RefineryRecipe<>("biomass", 4, null, 0, 10, "biofuel", 1, 1);
		RefineryRule<String> refinery = new RefineryRule<>(List.of(FUEL, biofuel));
		refinery.fill("biomass", 10, true);
		feedAndTick(refinery, 1, 5);
		assertEquals("biofuel", refinery.result().fluid());
		assertEquals(2, refinery.result().amount());
		assertEquals(2, refinery.slot1().amount());
		assertEquals(30, refinery.store().stored());
		assertTrue(refinery.active());
	}

	@Test
	void itStopsWhenTheResultIsFull() {
		RefineryRule<String> refinery = refinery();
		refinery.result().set("fuel", 3999);
		refinery.fill("oil", 10, true);
		feedAndTick(refinery, 1, 5);
		assertEquals(4000, refinery.result().amount());
		assertEquals(9, refinery.slot1().amount());
		assertFalse(refinery.active());
	}

	@Test
	void anotherFluidInTheResultStopsIt() {
		RefineryRule<String> refinery = refinery();
		refinery.result().set("water", 10);
		refinery.fill("oil", 10, true);
		feedAndTick(refinery, 1, 5);
		assertEquals(10, refinery.slot1().amount());
		assertFalse(refinery.active());
	}

	@Test
	void oilBesideWaterFindsNoRecipe() {
		RefineryRule<String> refinery = refinery();
		refinery.slot1().set("oil", 100);
		refinery.slot2().set("water", 100);
		feedAndTick(refinery, 1, 5);
		assertEquals(100, refinery.slot1().amount());
		assertEquals(0, refinery.result().amount());
		assertNull(RefineryRecipe.find(List.of(FUEL), "oil", 100, "water", 100));
		assertSame(FUEL, RefineryRecipe.find(List.of(FUEL), "water", 0, "oil", 100));
		assertSame(FUEL, RefineryRecipe.find(List.of(FUEL), "oil", 1, "oil", 5));
	}

	@Test
	void aTwoInputRecipeNeedsBothInEitherSlot() {
		RefineryRecipe<String> mix = new RefineryRecipe<>("oil", 1, "water", 1, 10, "fuel", 1, 1);
		assertSame(mix, RefineryRecipe.find(List.of(mix), "water", 5, "oil", 5));
		assertNull(RefineryRecipe.find(List.of(mix), "oil", 5, "water", 0));
	}

	@Test
	void withNoFilterTheFirstSlotFillsThenTheSecond() {
		RefineryRule<String> refinery = refinery();
		assertEquals(5000, refinery.fill("oil", 5000, true));
		assertEquals(4000, refinery.slot1().amount());
		assertEquals(1000, refinery.slot2().amount());
		assertEquals(0, refinery.fill("water", 1000, true));
	}

	@Test
	void filtersRouteTheFill() {
		RefineryRule<String> refinery = refinery();
		refinery.setFilter(1, "oil");
		assertEquals(0, refinery.fill("water", 1000, true));
		assertEquals(1000, refinery.fill("oil", 1000, true));
		assertEquals(0, refinery.slot1().amount());
		assertEquals(1000, refinery.slot2().amount());
	}

	@Test
	void simulatedFillAndEmptyChangeNothing() {
		RefineryRule<String> refinery = refinery();
		assertEquals(1000, refinery.fill("oil", 1000, false));
		assertEquals(0, refinery.slot1().amount());
		refinery.result().set("fuel", 500);
		assertEquals(new RefineryRule.Drained<>("fuel", 300), refinery.empty(300, false));
		assertEquals(500, refinery.result().amount());
	}

	@Test
	void onlyTheResultIsExtracted() {
		RefineryRule<String> refinery = refinery();
		refinery.fill("oil", 1000, true);
		assertEquals(new RefineryRule.Drained<String>(null, 0), refinery.empty(1000, true));
		refinery.result().set("fuel", 500);
		assertEquals(new RefineryRule.Drained<>("fuel", 500), refinery.empty(1000, true));
		assertEquals(0, refinery.result().amount());
	}

	@Test
	void nothingHappensBelowTenMj() {
		RefineryRule<String> refinery = refinery();
		refinery.fill("oil", 100, true);
		refinery.store().receive(9.5F, MjSide.UP);
		for (long t = 1; t <= 5; t++) {
			refinery.tick(t);
		}
		assertEquals(0, refinery.result().amount());
		assertEquals(9.5F, refinery.store().stored());
		assertEquals(0.9F, refinery.animationSpeed());
		assertEquals(0, refinery.animationStage());
		assertTrue(refinery.active());
	}

	@Test
	void animationSequence() {
		RefineryRule<String> refinery = refinery();
		float[] speeds = {2.0F, 2.1F, 2.1999998F, 2.2999997F, 2.3999996F, 2.4999995F};
		for (int i = 0; i < 6; i++) {
			refinery.increaseAnimation();
			assertEquals(speeds[i], refinery.animationSpeed());
			assertEquals(2 * (i + 1), refinery.animationStage());
		}
		float[] down = {2.3999996F, 2.2999997F, 2.1999998F, 2.1F, 1.9999999F, 1.8999999F};
		int[] stages = {14, 16, 18, 20, 22, 23};
		for (int i = 0; i < 6; i++) {
			refinery.decreaseAnimation();
			assertEquals(down[i], refinery.animationSpeed());
			assertEquals(stages[i], refinery.animationStage());
		}
	}

	@Test
	void speedStopsGrowingPastFiveAndTheStageWraps() {
		RefineryRule<String> refinery = refinery();
		refinery.setAnimation(5.0F, 0);
		refinery.increaseAnimation();
		refinery.increaseAnimation();
		assertEquals(5.1F, refinery.animationSpeed());
		assertEquals(10, refinery.animationStage());
		refinery.setAnimation(3.0F, 299);
		refinery.increaseAnimation();
		assertEquals(3.1F, refinery.animationSpeed());
		assertEquals(100, refinery.animationStage());
	}

	@Test
	void theClientStepRunsDownToZeroWhenSlow() {
		RefineryRule<String> refinery = refinery();
		refinery.setAnimation(1.0F, 2);
		refinery.simpleAnimationIterate();
		refinery.simpleAnimationIterate();
		refinery.simpleAnimationIterate();
		assertEquals(0, refinery.animationStage());
		refinery.setAnimation(2.5F, 10);
		refinery.simpleAnimationIterate();
		assertEquals(12, refinery.animationStage());
	}
}
