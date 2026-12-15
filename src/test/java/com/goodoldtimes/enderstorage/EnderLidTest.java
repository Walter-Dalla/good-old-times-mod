package com.goodoldtimes.enderstorage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Expected sequences stepped from the reference statements in jshell. */
class EnderLidTest {
	private static final float[] OPENING = {0.1F, 0.2F, 0.3F, 0.4F, 0.5F, 0.6F, 0.70000005F, 0.8000001F, 0.9000001F, 1.0F};
	private static final float[] CLOSING = {0.9F, 0.79999995F, 0.6999999F, 0.5999999F, 0.4999999F, 0.39999992F,
		0.29999992F, 0.19999993F, 0.09999993F, 0.0F};

	@Test
	void openingTakesTenStepsWithOneOpenSound() {
		float angle = 0.0F;
		int openSounds = 0;
		for (int i = 0; i < OPENING.length; i++) {
			EnderLid.Step step = EnderLid.step(angle, 1);
			assertEquals(OPENING[i], step.angle(), "tick " + (i + 1));
			assertEquals(i == 0, step.openSound(), "tick " + (i + 1));
			assertFalse(step.closeSound());
			openSounds += step.openSound() ? 1 : 0;
			angle = step.angle();
		}
		assertEquals(1, openSounds);
		EnderLid.Step stay = EnderLid.step(angle, 2);
		assertEquals(new EnderLid.Step(1.0F, false, false), stay);
	}

	@Test
	void closingGivesOneCloseSoundAtTheFifthTick() {
		float angle = 1.0F;
		int closeSounds = 0;
		for (int i = 0; i < CLOSING.length; i++) {
			EnderLid.Step step = EnderLid.step(angle, 0);
			assertEquals(CLOSING[i], step.angle(), "tick " + (i + 1));
			assertEquals(i == 4, step.closeSound(), "tick " + (i + 1));
			assertFalse(step.openSound());
			closeSounds += step.closeSound() ? 1 : 0;
			angle = step.angle();
		}
		assertEquals(1, closeSounds);
		assertEquals(new EnderLid.Step(0.0F, false, false), EnderLid.step(angle, 0));
	}

	@Test
	void reopeningMidwayPlaysNoOpenSound() {
		EnderLid.Step step = EnderLid.step(0.4F, 1);
		assertFalse(step.openSound());
		assertTrue(step.angle() > 0.4F);
	}

	@Test
	void radians() {
		assertEquals(0.0, EnderLid.radians(0.0F), 0.0);
		assertEquals(-1.5707965, EnderLid.radians(1.0F), 1e-9);
		assertEquals(-1.3744469375, EnderLid.radians(0.5F), 1e-9);
	}

	@Test
	void syncDue() {
		assertTrue(EnderLid.syncDue(20, 0, 0));
		assertTrue(EnderLid.syncDue(40, 3, 3));
		assertFalse(EnderLid.syncDue(19, 0, 0));
		assertFalse(EnderLid.syncDue(21, 2, 2));
		assertTrue(EnderLid.syncDue(21, 0, 1));
		assertTrue(EnderLid.syncDue(1, 1, 0));
	}
}
