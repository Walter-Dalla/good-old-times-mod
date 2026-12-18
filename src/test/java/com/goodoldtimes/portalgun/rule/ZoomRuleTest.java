package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The zoom; every expected number was stepped in jshell from the original statements. */
class ZoomRuleTest {
	private static ZoomRule zoomedIn() {
		ZoomRule rule = new ZoomRule();
		rule.toggle();
		for (int i = 0; i < 11; i++) {
			rule.tick();
		}
		return rule;
	}

	@Test
	void tenTicksFromOneReachFive() {
		ZoomRule rule = new ZoomRule();
		rule.toggle();
		assertTrue(rule.zooming());
		assertEquals(11, rule.clock());
		rule.tick();
		assertEquals(1.4, rule.stored());
		for (int i = 2; i <= 9; i++) {
			rule.tick();
		}
		assertEquals(4.6, rule.stored());
		rule.tick();
		assertEquals(5.0, rule.stored());
		assertEquals(1, rule.clock());
		rule.tick();
		assertEquals(5.0, rule.stored());
		assertEquals(0, rule.clock());
	}

	@Test
	void theWayBack() {
		ZoomRule rule = zoomedIn();
		rule.toggle();
		assertFalse(rule.zooming());
		rule.tick();
		assertEquals(4.6, rule.stored());
		for (int i = 2; i <= 9; i++) {
			rule.tick();
		}
		assertEquals(1.4, rule.stored());
		rule.tick();
		assertEquals(1.0, rule.stored());
		rule.tick();
		assertEquals(1.0, rule.stored());
		assertEquals(0, rule.clock());
	}

	@Test
	void aFrameInterpolatesFromTheLastStep() {
		ZoomRule rule = new ZoomRule();
		rule.toggle();
		rule.tick();
		rule.tick();
		assertEquals(1.7999999999999998, rule.stored());
		assertEquals(1.5999999999999999, rule.value(0.5F));
		assertEquals(1.5999999999999999, rule.value(0.5F));
		rule.tick();
		assertEquals(2.0, rule.stored());
		assertEquals(1.9000000000000001, rule.value(0.25F));
	}

	@Test
	void aFrameOnTheWayOut() {
		ZoomRule rule = zoomedIn();
		rule.toggle();
		rule.tick();
		assertEquals(4.8, rule.value(0.5F));
	}

	@Test
	void aFrameAtRestLeavesTheValue() {
		ZoomRule rule = new ZoomRule();
		assertEquals(1.0, rule.value(0.5F));
		ZoomRule full = zoomedIn();
		assertEquals(5.0, full.value(0.7F));
	}

	@Test
	void leavingTheHandWhileZoomedStartsTheWayOut() {
		ZoomRule rule = zoomedIn();
		rule.leftHand(true);
		assertFalse(rule.zooming());
		assertTrue(rule.unzooming());
		assertEquals(11, rule.clock());
		for (int i = 0; i < 10; i++) {
			rule.tick();
			rule.leftHand(false);
		}
		assertEquals(1.0, rule.stored());
		assertTrue(rule.unzooming());
		rule.tick();
		rule.leftHand(false);
		assertFalse(rule.unzooming());
	}

	@Test
	void leavingTheHandWithNoZoomChangesNothing() {
		ZoomRule rule = new ZoomRule();
		rule.leftHand(true);
		assertFalse(rule.zooming());
		assertFalse(rule.unzooming());
		assertEquals(0, rule.clock());
	}

	@Test
	void aFrameUnderTheSnapEndsTheWayOut() {
		ZoomRule rule = zoomedIn();
		rule.leftHand(true);
		for (int i = 0; i < 9; i++) {
			rule.tick();
		}
		assertEquals(1.4, rule.stored());
		assertEquals(1.0, rule.value(0.5F));
		assertFalse(rule.unzooming());
	}

	@Test
	void aForcedWayOutFromNine() {
		ZoomRule rule = new ZoomRule();
		rule.forceOut(9.0, 21);
		assertEquals(9.0, rule.stored());
		assertTrue(rule.unzooming());
		assertFalse(rule.zooming());
		rule.tick();
		assertEquals(8.6, rule.stored());
		for (int i = 2; i <= 19; i++) {
			rule.tick();
		}
		assertEquals(1.3999999999999964, rule.stored());
		assertEquals(2, rule.clock());
		rule.tick();
		assertEquals(1.0, rule.stored());
		rule.tick();
		assertEquals(1.0, rule.stored());
		assertEquals(0, rule.clock());
	}

	/** The zoom that was on stays on: once below five, the view goes back up to five, and the way out pulls it down again. */
	@Test
	void aForcedWayOutWithTheZoomOnGoesBackToFive() {
		ZoomRule rule = zoomedIn();
		rule.forceOut(9.0, 21);
		assertTrue(rule.zooming());
		for (int i = 1; i <= 10; i++) {
			rule.tick();
		}
		assertEquals(4.9999999999999964, rule.stored());
		rule.tick();
		assertEquals(5.0, rule.stored());
		rule.tick();
		assertEquals(4.6, rule.stored());
		rule.tick();
		assertEquals(5.0, rule.stored());
		assertEquals(8, rule.clock());
		assertTrue(rule.zooming());
	}

	@Test
	void aNewWorld() {
		ZoomRule rule = zoomedIn();
		rule.reset();
		assertFalse(rule.zooming());
		assertFalse(rule.unzooming());
		assertEquals(1.0, rule.stored());
	}

	@Test
	void theFieldOfView() {
		assertEquals(70.0F, ZoomRule.fov(70.0F, 1.0));
		assertEquals(15.943886F, ZoomRule.fov(70.0F, 5.0));
		assertEquals(35.310066F, ZoomRule.fov(70.0F, 2.2));
	}
}
