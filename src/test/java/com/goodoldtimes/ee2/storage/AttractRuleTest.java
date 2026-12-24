package com.goodoldtimes.ee2.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.goodoldtimes.ee2.storage.AttractRule.Params;
import com.goodoldtimes.ee2.storage.AttractRule.Piece;
import com.goodoldtimes.ee2.storage.AttractRule.Vec;
import com.goodoldtimes.ee2.storage.StorageEffects.Slot;

import org.junit.jupiter.api.Test;

/** Points are relative to the corner of the storage's block; the pull goes to 0.5 on each axis. */
class AttractRuleTest {
	private static final Piece PIECE = new Piece("minecraft:cobblestone", 10, 64);

	private static Slot cobblestone(int count) {
		return new Slot("minecraft:cobblestone", "minecraft:cobblestone", count, 1, 0, 0, false);
	}

	private static void assertPull(double x, double y, double z, Vec pull) {
		assertNotNull(pull);
		assertEquals(x, pull.x(), 1e-12);
		assertEquals(y, pull.y(), 1e-12);
		assertEquals(z, pull.z(), 1e-12);
	}

	@Test
	void threeBlocksEastIsPulledWestAtTheLimit() {
		assertPull(-0.12, 0, 0, AttractRule.CHEST.pull(3.5, 0.5, 0.5));
		assertPull(0.12, 0, 0, AttractRule.CHEST.pull(-2.5, 0.5, 0.5));
	}

	@Test
	void furtherAwayThePullIsWeakerAndSplitByAxis() {
		// Numbers of the formula, worked out in jshell.
		assertPull(-0.04147199907302856, 0, 0, AttractRule.CHEST.pull(5.5, 0.5, 0.5));
		assertPull(0.01175510177806932, 0.02351020355613864, -0.04702040711227728, AttractRule.CHEST.pull(-0.5, -1.5, 4.5));
	}

	@Test
	void theReachIsSixBlocksShorterThanTheSearchBox() {
		assertPull(0, -0.023999999463558196, 0, AttractRule.CHEST.pull(0.5, 6.5, 0.5));
		assertNull(AttractRule.CHEST.pull(7, 0.5, 0.5));
		assertTrue(7 < Params.SEARCH_MAX);
	}

	@Test
	void anEntityAtTheCentreIsNotMoved() {
		assertPull(0, 0, 0, AttractRule.CHEST.pull(0.5, 0.5, 0.5));
	}

	@Test
	void theBagPullsAsTheChest() {
		assertEquals(AttractRule.CHEST.pull(5.5, 1, 2), AttractRule.BAG.pull(5.5, 1, 2));
	}

	@Test
	void anItemIsGrabbedWhenItsBoxOverlapsTheGrabBox() {
		assertGrabs(AttractRule.CHEST, -0.625, 1.375);
		assertGrabs(AttractRule.BAG, -0.675, 0.675);
	}

	/** The limits are those of the centre of an item, whose box is 0.25 wide and high. */
	private static void assertGrabs(Params params, double min, double max) {
		double inside = (min + max) / 2;
		for (double edge : new double[] {min, max}) {
			double within = edge + Math.signum(inside - edge) * 0.001;
			assertTrue(grabsItem(params, within, within, within));
			assertFalse(grabsItem(params, edge, inside, inside));
			assertFalse(grabsItem(params, inside, edge, inside));
			assertFalse(grabsItem(params, inside, inside, edge));
		}
	}

	private static boolean grabsItem(Params params, double dx, double dy, double dz) {
		return params.grabs(dx, dy, dz, 0.125, 0.125);
	}

	@Test
	void theHeightOfTheEntityCountsOnlyUpAndDown() {
		assertTrue(AttractRule.CHEST.grabs(0.5, 2, 0.5, 0.125, 1));
		assertFalse(AttractRule.CHEST.grabs(2, 0.5, 0.5, 0.125, 1));
	}

	@Test
	void aChestPullsALootBallTwiceAndABagOnce() {
		assertEquals(2, AttractRule.CHEST.lootBallPulls());
		assertEquals(1, AttractRule.BAG.lootBallPulls());
	}

	@Test
	void theFirstSlotThatTakesTheWholeStackWins() {
		assertEquals(0, AttractRule.fit(List.of(Slot.EMPTY, cobblestone(5)), PIECE, 2));
		assertEquals(0, AttractRule.fit(List.of(cobblestone(54), Slot.EMPTY), PIECE, 2));
		assertEquals(1, AttractRule.fit(List.of(cobblestone(55), cobblestone(54)), PIECE, 2));
		assertEquals(1, AttractRule.fit(List.of(new Slot("minecraft:dirt", "minecraft:dirt", 1, 1, 0, 0, false), Slot.EMPTY), PIECE, 2));
	}

	@Test
	void aNamedStackDoesNotMergeWithAPlainOne() {
		Slot named = new Slot("minecraft:cobblestone", "minecraft:cobblestone#named", 5, 1, 0, 0, false);
		assertEquals(1, AttractRule.fit(List.of(named, cobblestone(5)), PIECE, 2));
		assertEquals(-1, AttractRule.fit(List.of(named), PIECE, 1));
	}

	@Test
	void aFullStorageTakesNothing() {
		List<Slot> slots = List.of(cobblestone(55), new Slot("minecraft:dirt", "minecraft:dirt", 1, 1, 0, 0, false), Slot.EMPTY);
		assertEquals(-1, AttractRule.fit(slots, PIECE, 2));
	}
}
