package com.goodoldtimes.buildcraft.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjSide;
import org.junit.jupiter.api.Test;

class ObsidianSuctionTest {
	private static MjBuffer storeWith(float mj) {
		MjBuffer store = PipeKind.OBSIDIAN_TRANSPORT_PIPE.newBuffer();
		store.setStored(mj);
		return store;
	}

	private static ObsidianSuction.Box box(double... c) {
		return new ObsidianSuction.Box(c[0], c[1], c[2], c[3], c[4], c[5]);
	}

	@Test
	void theBoxAtDistanceOneForEachFace() {
		// Corners stepped in jshell from the reference box, pipe at the origin.
		assertEquals(box(-1, -1, -1, 2, 0, 2), ObsidianSuction.box(MjSide.DOWN, 1));
		assertEquals(box(-1, 1, -1, 2, 2, 2), ObsidianSuction.box(MjSide.UP, 1));
		assertEquals(box(-1, -1, -1, 2, 2, 0), ObsidianSuction.box(MjSide.NORTH, 1));
		assertEquals(box(-1, -1, 1, 2, 2, 2), ObsidianSuction.box(MjSide.SOUTH, 1));
		assertEquals(box(-1, -1, -1, 0, 2, 2), ObsidianSuction.box(MjSide.WEST, 1));
		assertEquals(box(1, -1, -1, 2, 2, 2), ObsidianSuction.box(MjSide.EAST, 1));
	}

	@Test
	void theBoxFartherOut() {
		assertEquals(box(2, -2, -2, 3, 3, 3), ObsidianSuction.box(MjSide.EAST, 2));
		assertEquals(box(3, -3, -3, 4, 4, 4), ObsidianSuction.box(MjSide.EAST, 3));
		assertEquals(box(4, -4, -4, 5, 5, 5), ObsidianSuction.box(MjSide.EAST, 4));
	}

	@Test
	void theOpenFaceIsOppositeTheOnlyConnection() {
		assertEquals(MjSide.EAST, ObsidianSuction.openFace(side -> side == MjSide.WEST));
		assertNull(ObsidianSuction.openFace(side -> false));
		assertNull(ObsidianSuction.openFace(side -> side == MjSide.WEST || side == MjSide.UP));
	}

	@Test
	void aWholeStackCostsItsCountTimesTheDistance() {
		// Stepped in jshell: 64 MJ, 10 items at distance 1 use 10; at distance 4 use 40.
		MjBuffer near = storeWith(64);
		assertEquals(10, ObsidianSuction.suck(near, 10, 1));
		assertEquals(54, near.stored());

		MjBuffer far = storeWith(64);
		assertEquals(10, ObsidianSuction.suck(far, 10, 4));
		assertEquals(24, far.stored());

		MjBuffer exact = storeWith(12);
		assertEquals(3, ObsidianSuction.suck(exact, 3, 4));
		assertEquals(0, exact.stored());
	}

	@Test
	void aStackThePipeCannotPayIsTakenInPart() {
		// Stepped in jshell: 5 MJ at distance 2 take 2 items and use all 5 MJ.
		MjBuffer store = storeWith(5);
		assertEquals(2, ObsidianSuction.suck(store, 64, 2));
		assertEquals(0, store.stored());

		MjBuffer seven = storeWith(7);
		assertEquals(2, ObsidianSuction.suck(seven, 3, 3));
		assertEquals(0, seven.stored());
	}

	@Test
	void lessMjThanTheDistanceCatchesNothing() {
		MjBuffer store = storeWith(1.5F);
		assertFalse(ObsidianSuction.canSuck(store, 2));
		assertEquals(0, ObsidianSuction.suck(store, 64, 2));
		assertEquals(1.5F, store.stored());
	}

	@Test
	void anEntityTouchingThePipeEntersForFree() {
		MjBuffer store = storeWith(0.5F);
		assertTrue(ObsidianSuction.canSuck(store, 0));
		assertEquals(64, ObsidianSuction.suck(store, 64, 0));
		assertEquals(0.5F, store.stored());
	}

	@Test
	void anArrowCostsTheDistance() {
		MjBuffer store = storeWith(10);
		assertTrue(ObsidianSuction.suckArrow(store, 3));
		assertEquals(7, store.stored());
		assertFalse(ObsidianSuction.suckArrow(storeWith(2), 3));
	}

	@Test
	void aWorkThatCatchesNothingUsesOneMj() {
		MjBuffer store = storeWith(10);
		ObsidianSuction.idle(store);
		assertEquals(9, store.stored());
	}

	@Test
	void theEntrySpeedComesFromTheFlight() {
		// Stepped in jshell: still gives 0.01, a flight at 0.5 gives 0.2.
		assertEquals(0.01F, ObsidianSuction.entrySpeed(0, 0, 0));
		assertEquals(0.2F, ObsidianSuction.entrySpeed(0.3, 0, 0.4));
	}

	@Test
	void theThirtyThirdRememberedItemPushesTheFirstOut() {
		ObsidianSuction.Memory<Integer> memory = new ObsidianSuction.Memory<>();
		for (int id = 1; id <= 32; id++) {
			memory.remember(id);
		}
		assertTrue(memory.remembers(1));
		assertTrue(memory.remembers(32));

		memory.remember(33);

		assertFalse(memory.remembers(1));
		assertTrue(memory.remembers(2));
		assertTrue(memory.remembers(33));
	}
}
