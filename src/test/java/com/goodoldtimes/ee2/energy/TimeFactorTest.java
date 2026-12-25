package com.goodoldtimes.ee2.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

import com.goodoldtimes.ee2.energy.PedestalSlots.Place;

import org.junit.jupiter.api.Test;

/** The pedestals' places and the arithmetic of the time factor. Numbers stepped in jshell from the original's loop. */
class TimeFactorTest {
	private static final Place A = new Place(0, 64, 0);
	private static final Place B = new Place(5, 64, 0);
	private static final Place C = new Place(9, 64, 0);

	private final PedestalSlots pedestals = new PedestalSlots();
	private final Set<Place> on = new HashSet<>();
	private final Predicate<Place> active = on::contains;

	private void switchOn(Place place) {
		on.add(place);
		add(place);
	}

	private void add(Place place) {
		pedestals.add(place.x(), place.y(), place.z(), active);
	}

	/** Leaves B on, past the number of entries. */
	private void onlyBPastTheEnd() {
		switchOn(A);
		switchOn(B);
		on.remove(A);
		pedestals.validate(active);
	}

	@Test
	void eachPedestalCountsNineTenths() {
		assertEquals(1.0F, pedestals.factor(active));
		switchOn(A);
		assertEquals(0.9F, pedestals.factor(active));
		switchOn(B);
		assertEquals(0.81F, pedestals.factor(active));
	}

	@Test
	void aPedestalPastTheGapDoesNotCountUntilAnotherFillsIt() {
		switchOn(A);
		switchOn(B);
		on.remove(A);
		assertEquals(1.0F, pedestals.factor(active));
		switchOn(C);
		assertEquals(0.81F, pedestals.factor(active));
	}

	@Test
	void switchingTheLastOneOffLeavesTheFirstCounting() {
		switchOn(A);
		switchOn(B);
		on.remove(B);
		assertEquals(0.9F, pedestals.factor(active));
	}

	@Test
	void theWalkEndsSoonerWhenEntriesGo() {
		switchOn(A);
		switchOn(B);
		switchOn(C);
		on.clear();
		pedestals.validate(active);
		// The first and the second went, and the third was past the end: on again, it is still there.
		on.add(C);
		switchOn(A);
		assertEquals(0.9F, pedestals.factor(active));
		switchOn(B);
		assertEquals(0.729F, pedestals.factor(active));
	}

	@Test
	void theFloorIsATenth() {
		for (int x = 0; x < 25; x++) {
			switchOn(new Place(x, 70, 0));
		}
		assertEquals(0.1F, pedestals.factor(active));
	}

	@Test
	void aPedestalThatAddsItselfAgainCountsOnce() {
		switchOn(A);
		add(A);
		assertEquals(0.9F, pedestals.factor(active));
	}

	@Test
	void aPedestalReloadedWithItsChunkTakesTheGapAndCounts() {
		onlyBPastTheEnd();
		assertEquals(1.0F, pedestals.factor(active));
		add(B);
		assertEquals(0.9F, pedestals.factor(active));
		// Its old entry is gone: the next one takes number 1.
		switchOn(C);
		assertEquals(0.81F, pedestals.factor(active));
	}

	@Test
	void afterARestartTheMapFillsAsThePedestalsLoad() {
		onlyBPastTheEnd();
		switchOn(C);
		PedestalSlots restarted = new PedestalSlots();
		assertEquals(1.0F, restarted.factor(active));
		restarted.add(C.x(), C.y(), C.z(), active);
		assertEquals(0.9F, restarted.factor(active));
		restarted.add(B.x(), B.y(), B.z(), active);
		assertEquals(0.81F, restarted.factor(active));
	}

	@Test
	void theWatchesHaveNoFloor() {
		assertEquals(1.0F, TimeFactorRule.watchFactor(0));
		assertEquals(0.59049F, TimeFactorRule.watchFactor(5));
		assertEquals(0.0717898F, TimeFactorRule.watchFactor(25));
	}

	@Test
	void theMachinesMultiplyByTheReciprocal() {
		assertEquals(1.0F, TimeFactorRule.reciprocal(1.0F));
		assertEquals(17, (int) (16 * TimeFactorRule.reciprocal(TimeFactorRule.watchFactor(1))));
		assertEquals(71, (int) (64 * TimeFactorRule.reciprocal(TimeFactorRule.watchFactor(1))));
		assertEquals(1677, (int) (64 * TimeFactorRule.reciprocal(TimeFactorRule.watchFactor(31))));
	}

	@Test
	void aNodeHasNoBonusUnlessItSaysSo() {
		EmcNode node = (scaled, commit) -> true;
		assertEquals(0, node.relayBonus());
		assertEquals(false, node.isRelay());
	}

	@Test
	void theNeighboursKeepTheOrderOfTheSides() {
		EmcNode up = (scaled, commit) -> true;
		EmcNode west = (scaled, commit) -> false;
		Neighbours neighbours = Neighbours.of(up, null, null, null, null, west);
		assertEquals(up, neighbours.at(0));
		assertEquals(null, neighbours.at(1));
		assertEquals(west, neighbours.at(5));
	}
}
