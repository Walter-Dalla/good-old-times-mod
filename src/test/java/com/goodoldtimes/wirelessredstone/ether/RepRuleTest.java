package com.goodoldtimes.wirelessredstone.ether;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.wirelessredstone.ether.RepRule.Use;
import com.goodoldtimes.wirelessredstone.ether.RepRule.Volley;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** The pulse: when it goes off and how many bolts it lets out. */
class RepRuleTest {
	@Test
	void theSecondUseSetsItOff() {
		assertEquals(Use.THROW, RepRule.use(false, 0));
		assertEquals(Use.DETONATE, RepRule.use(true, 39), "at any time while it flies");
		assertEquals(Use.NOTHING, RepRule.use(false, 1));
		assertEquals(40, RepRule.THROW_DELAY);
		assertEquals(16, RepRule.STACK);
	}

	@Test
	void creaturesTakeTwoBoltsBlocksOneAndTheRestIsStray() {
		assertEquals(new Volley(0, 0, 16), RepRule.volley(0, 0));
		assertEquals(new Volley(3, 4, 16), RepRule.volley(3, 4));
		assertEquals(26, RepRule.volley(3, 4).bolts());
	}

	@Test
	void theLimitIsPassedByTheLastTarget() {
		assertEquals(new Volley(26, 0, 0), RepRule.volley(40, 10));
		assertEquals(52, RepRule.volley(40, 10).bolts());
		assertEquals(new Volley(25, 1, 0), RepRule.volley(25, 10), "50 is not over the limit yet");
		assertEquals(new Volley(0, 51, 0), RepRule.volley(0, 60));
		assertEquals(new Volley(20, 5, 6), RepRule.volley(20, 5));
	}

	@Test
	void aCreatureAtTenBlocksIsReached() {
		assertTrue(RepRule.reachesCreature(100.0));
		assertFalse(RepRule.reachesCreature(100.001));
		assertFalse(JamRule.isInRange(100.0), "a block there is not");
	}

	@Test
	void strayBoltsFallWithinTenBlocks() {
		Random random = new Random(1L);
		for (int i = 0; i < 1000; i++) {
			double stray = RepRule.stray(random);
			assertTrue(stray >= -10.0 && stray < 10.0);
		}
	}
}
