package com.goodoldtimes.wirelessredstone.ether;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.wirelessredstone.ether.TrackerRule.Harm;
import com.goodoldtimes.wirelessredstone.ether.TrackerRule.Hold;
import com.goodoldtimes.wirelessredstone.ether.TrackerRule.State;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The tracker's life, tick by tick. */
class TrackerRuleTest {
	private static final UUID PIG = new UUID(1L, 1L);
	private static final UUID PLAYER = new UUID(2L, 2L);
	private static final float PIG_WIDTH = 0.9F;

	/** The state after some quiet ticks: no fire, and the target there. */
	private static State after(State state, int ticks) {
		State now = state;
		for (int i = 0; i < ticks; i++) {
			now = now.ticked(false, true);
		}
		return now;
	}

	@Test
	void itHoldsOnAfterTwoTicksToWhatIsWideEnough() {
		assertFalse(State.THROWN.canAttachTo(PIG_WIDTH));
		assertFalse(after(State.THROWN, 1).canAttachTo(PIG_WIDTH));
		State ready = after(State.THROWN, 2);
		assertTrue(ready.canAttachTo(PIG_WIDTH));
		assertTrue(ready.canAttachTo(0.3F));
		assertFalse(ready.canAttachTo(0.25F));
		State attached = ready.attachedTo(PIG);
		assertTrue(attached.isAttached());
		assertTrue(attached.isTarget(PIG));
		assertFalse(attached.isTarget(PLAYER));
		assertFalse(attached.canAttachTo(PIG_WIDTH));
	}

	@Test
	void aLooseOneDisappears6000TicksAfterItsClockEnds() {
		assertFalse(after(State.THROWN, 2 + 6000).isOver());
		assertTrue(after(State.THROWN, 2 + 6001).isOver());
		assertFalse(after(State.THROWN.attachedTo(PIG), 50_000).isOver(), "an attached one never does");
	}

	@Test
	void itLetsGoOfWhatBurnsDiesOrIsPulled() {
		assertEquals(Hold.KEEP, TrackerRule.hold(false, false, false, false));
		assertEquals(Hold.DROP, TrackerRule.hold(false, false, true, false));
		assertEquals(Hold.DROP, TrackerRule.hold(false, true, true, false), "a burning player too");
		assertEquals(Hold.DROP, TrackerRule.hold(true, false, false, false));
		assertEquals(Hold.DROP, TrackerRule.hold(false, true, false, true));
		assertEquals(Hold.WAIT, TrackerRule.hold(true, true, true, false), "a player already gone is waited for; one that burned while alive had lost the tracker before");
	}

	@Test
	void afterLettingGoItStartsOver() {
		State detached = after(State.THROWN.attachedTo(PIG), 9000).detached();
		assertFalse(detached.isAttached());
		assertFalse(after(detached, 4).canAttachTo(PIG_WIDTH));
		assertTrue(after(detached, 5).canAttachTo(PIG_WIDTH));
		assertFalse(after(detached, 5 + 6000).isOver());
	}

	@Test
	void itWaitsForThePlayerSilentAndForAsLongAsItTakes() {
		State waiting = after(State.THROWN, 2).attachedTo(PLAYER);
		for (int i = 0; i < 10_000; i++) {
			waiting = waiting.ticked(false, false);
		}
		assertFalse(waiting.transmits(false));
		assertFalse(waiting.isOver());
		assertTrue(waiting.isTarget(PLAYER));
		assertTrue(waiting.transmits(true), "back again");
	}

	@Test
	void aLooseOneTransmitsToo() {
		assertTrue(State.THROWN.transmits(false));
		assertTrue(State.THROWN.ticked(true, false).transmits(false), "and so does the item");
	}

	@Test
	void fireMakesItAnItemFor1200Ticks() {
		State burnt = after(State.THROWN, 10).ticked(true, false);
		assertTrue(burnt.item());
		assertFalse(burnt.canAttachTo(PIG_WIDTH));
		assertTrue(after(burnt, 1199).item());
		State again = after(burnt, 1200);
		assertFalse(again.item());
		assertTrue(again.canAttachTo(PIG_WIDTH));
		assertFalse(after(burnt, 1199 + 6000).isOver(), "the loose time counts from the end of the item");
		assertTrue(after(burnt, 1200 + 6000).isOver());
	}

	@Test
	void onlyLavaAndTheVoidDestroyIt() {
		assertTrue(Harm.LAVA.destroys());
		assertTrue(Harm.VOID.destroys());
		assertFalse(Harm.FIRE.destroys());
		assertFalse(Harm.OTHER.destroys());
	}

	@Test
	void aPistonTwoCellsAwayPullsItWhenItFacesIt() {
		assertTrue(TrackerRule.isPulledBy(0, 2, 0, 0, -1, 0), "above, facing down");
		assertTrue(TrackerRule.isPulledBy(-2, 0, 0, 1, 0, 0), "to the west, facing east");
		assertTrue(TrackerRule.isPulledBy(0, 0, 2, 0, 0, -1), "to the south, facing north");
		assertFalse(TrackerRule.isPulledBy(0, 2, 0, 0, 1, 0), "facing away");
		assertFalse(TrackerRule.isPulledBy(0, 1, 0, 0, -1, 0), "too near");
		assertFalse(TrackerRule.isPulledBy(2, 2, 0, 0, -1, 0), "not in line");
		assertFalse(TrackerRule.isPulledBy(0, 0, 0, 0, 0, 0));
	}

	@Test
	void aWallTurnsItsSpeedRound() {
		assertEquals(-1.3, TrackerRule.bounced(1.3, true));
		assertEquals(1.3, TrackerRule.bounced(1.3, false));
	}

	@Test
	void itIsNotThrownOnFrequencyZero() {
		assertFalse(TrackerRule.isThrown(0));
		assertTrue(TrackerRule.isThrown(1));
	}
}
