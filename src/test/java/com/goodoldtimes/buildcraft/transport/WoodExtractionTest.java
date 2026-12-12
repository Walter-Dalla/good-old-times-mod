package com.goodoldtimes.buildcraft.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjSide;
import org.junit.jupiter.api.Test;

class WoodExtractionTest {
	/** A source whose first non-empty slot holds {@code count} items; take returns the count taken. */
	private static final class Slot implements WoodExtraction.Source<Integer> {
		int count;

		Slot(int count) {
			this.count = count;
		}

		@Override
		public int firstStack() {
			return count;
		}

		@Override
		public Integer take(int n) {
			count -= n;
			return n;
		}
	}

	private static MjBuffer storeWith(float mj) {
		MjBuffer store = PipeKind.WOODEN_TRANSPORT_PIPE.newBuffer();
		store.receive(mj, MjSide.UP);
		return store;
	}

	/** World time 1: the first tick at which a store with a loss period of 1 loses. */
	private static final long TIME = 1;

	@Test
	void oneMjPullsOneItemAndTheStoreEmpties() {
		MjBuffer store = storeWith(1);
		Slot slot = new Slot(64);

		Integer taken = WoodExtraction.tick(store, TIME, slot);

		// Stepped in jshell from the reference work and loss.
		assertEquals(1, taken);
		assertEquals(63, slot.count);
		assertEquals(0, store.stored());
	}

	@Test
	void eightMjPullEightItems() {
		MjBuffer store = storeWith(8);
		Slot slot = new Slot(64);

		assertEquals(8, WoodExtraction.tick(store, TIME, slot));
		assertEquals(56, slot.count);
		assertEquals(0, store.stored());
	}

	@Test
	void eightMjAndAStackOfThreePullThree() {
		MjBuffer store = storeWith(8);
		Slot slot = new Slot(3);

		assertEquals(3, WoodExtraction.work(store, slot));
		// The work used 3 MJ and left 5; the loss of the tick takes them.
		assertEquals(5, store.stored());

		MjBuffer ticked = storeWith(8);
		assertEquals(3, WoodExtraction.tick(ticked, TIME, new Slot(3)));
		assertEquals(0, ticked.stored());
	}

	@Test
	void aFractionOfMjAboveWholeItemsIsUsedToo() {
		MjBuffer store = storeWith(8.5F);

		assertEquals(8, WoodExtraction.work(store, new Slot(64)));
		assertEquals(0, store.stored());
	}

	@Test
	void anEmptySourceUsesNoMjAndTheLossEmptiesTheStore() {
		MjBuffer store = storeWith(8);
		Slot empty = new Slot(0);

		assertNull(WoodExtraction.work(store, empty));
		assertEquals(8, store.stored());

		assertNull(WoodExtraction.tick(store, TIME, empty));
		assertEquals(0, store.stored());
	}

	@Test
	void belowOneMjNothingHappens() {
		MjBuffer store = storeWith(0.5F);
		Slot slot = new Slot(64);

		assertNull(WoodExtraction.tick(store, TIME, slot));
		assertEquals(64, slot.count);
		assertEquals(0, store.stored());
	}

	@Test
	void pointingAtNothingOnlyLoses() {
		MjBuffer store = storeWith(8);

		assertNull(WoodExtraction.tick(store, TIME, null));
		assertEquals(0, store.stored());
	}
}
