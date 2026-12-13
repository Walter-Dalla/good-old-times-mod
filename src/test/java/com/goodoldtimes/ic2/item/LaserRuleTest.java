package com.goodoldtimes.ic2.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.ic2.item.LaserRule.Beam;
import com.goodoldtimes.ic2.item.LaserRule.BlockHit;
import com.goodoldtimes.ic2.item.LaserRule.Mode;
import com.goodoldtimes.ic2.item.LaserRule.Offset;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The mining laser's modes and beam. */
class LaserRuleTest {
	private static final float STONE = 6.0f;

	@Test
	void theSevenModesInOrderWithTheirCosts() {
		Mode[] modes = Mode.values();
		int[] costs = {1250, 100, 5000, 3000, 2500, 10000, 5000};
		assertEquals(7, modes.length);
		for (int i = 0; i < 7; i++) {
			assertEquals(costs[i], modes[i].cost(), modes[i].name());
		}
		assertEquals(List.of(Mode.MINING, Mode.LOW_FOCUS, Mode.LONG_RANGE, Mode.HORIZONTAL, Mode.SUPER_HEAT,
				Mode.SCATTER, Mode.EXPLOSIVE), List.of(modes));
		assertEquals(200000, LaserRule.CAPACITY);
		assertEquals(120, LaserRule.LIMIT);
		assertEquals(2, LaserRule.TIER);
	}

	@Test
	void rangePowerAndBlocksOfEachMode() {
		assertEquals(4.0f, Mode.LOW_FOCUS.range());
		assertEquals(1, Mode.LOW_FOCUS.blockBreaks());
		for (Mode mode : Mode.values()) {
			if (mode != Mode.LOW_FOCUS) {
				assertEquals(Float.POSITIVE_INFINITY, mode.range(), mode.name());
				assertEquals(Integer.MAX_VALUE, mode.blockBreaks(), mode.name());
			}
		}
		assertEquals(5.0f, Mode.MINING.power());
		assertEquals(5.0f, Mode.LOW_FOCUS.power());
		assertEquals(20.0f, Mode.LONG_RANGE.power());
		assertEquals(5.0f, Mode.HORIZONTAL.power());
		assertEquals(8.0f, Mode.SUPER_HEAT.power());
		assertEquals(12.0f, Mode.SCATTER.power());
		assertEquals(12.0f, Mode.EXPLOSIVE.power());
		for (Mode mode : Mode.values()) {
			assertEquals(mode == Mode.SUPER_HEAT, mode.smelts(), mode.name());
			assertEquals(mode == Mode.EXPLOSIVE, mode.explosive(), mode.name());
		}
	}

	@Test
	void theModeSwitchWalksTheSevenAndWrapsAround() {
		Mode mode = Mode.MINING;
		for (int i = 0; i < 6; i++) {
			mode = mode.next();
		}
		assertEquals(Mode.EXPLOSIVE, mode);
		assertEquals(Mode.MINING, mode.next());
	}

	@Test
	void scatterFiresTwentyFiveBeamsFromMinusFortyToForty() {
		List<Offset> offsets = Mode.SCATTER.offsets();
		assertEquals(25, offsets.size());
		assertEquals(25, new HashSet<>(offsets).size());
		assertEquals(new Offset(-40, -40), offsets.get(0));
		assertEquals(new Offset(-40, -20), offsets.get(1));
		assertEquals(new Offset(0, 0), offsets.get(12));
		assertEquals(new Offset(40, 40), offsets.get(24));
		assertEquals(List.of(new Offset(0, 0)), Mode.MINING.offsets());
		assertEquals(List.of(new Offset(0, 0)), Mode.EXPLOSIVE.offsets());
	}

	@Test
	void aBlockCostsItsResistancePlusAThirdOverTen() {
		assertEquals(0.63f, LaserRule.blockCost(STONE));
		assertEquals(0.03f, LaserRule.blockCost(0.0f), 1e-7f);
	}

	@Test
	void aMiningBeamBreaksSevenStones() {
		// Stepped in jshell from the original: 5 - 7 * 0.63 = 0.58999956, the eighth goes below 0.
		Beam beam = Mode.MINING.beam();
		int broken = 0;
		while (beam.alive()) {
			BlockHit hit = beam.hit(STONE);
			if (hit.breaks()) {
				broken++;
			}
			beam = hit.beam().moved(LaserRule.SPEED);
		}
		assertEquals(7, broken);
		assertTrue(beam.power() < 0.0f);
	}

	@Test
	void theBlockThatTakesThePowerBelowZeroStays() {
		BlockHit hit = new Beam(Float.POSITIVE_INFINITY, 0.5f, 3).hit(STONE);
		assertFalse(hit.breaks());
		assertEquals(3, hit.beam().blockBreaks());
		assertTrue(hit.beam().power() < 0.0f);
		BlockHit exact = new Beam(Float.POSITIVE_INFINITY, 0.63f, 3).hit(STONE);
		assertTrue(exact.breaks());
		assertEquals(2, exact.beam().blockBreaks());
		assertFalse(exact.beam().alive());
	}

	@Test
	void lowFocusBreaksOneBlockAndReachesFour() {
		BlockHit hit = Mode.LOW_FOCUS.beam().hit(STONE);
		assertTrue(hit.breaks());
		assertFalse(hit.beam().alive());
		Beam beam = Mode.LOW_FOCUS.beam();
		int steps = 0;
		while (beam.alive()) {
			beam = beam.miss().moved(LaserRule.SPEED);
			steps++;
		}
		assertEquals(4, steps);
	}

	@Test
	void aBeamInTheAirLosesHalfAPowerPerStep() {
		Beam beam = Mode.MINING.beam();
		int steps = 0;
		while (beam.alive()) {
			beam = beam.miss().moved(LaserRule.SPEED);
			steps++;
		}
		assertEquals(10, steps);
		assertEquals(0.0f, beam.power());
	}

	@Test
	void superHeatSpendsThePower() {
		Beam beam = Mode.SUPER_HEAT.beam().hit(STONE).beam().spent();
		assertEquals(0.0f, beam.power());
		assertFalse(beam.alive());
	}

	@Test
	void constantsOfTheBeam() {
		assertEquals(0.1, LaserRule.EYE_DROP);
		assertEquals(1.5, LaserRule.HORIZONTAL_MAX_GAP);
		assertEquals(1.0, LaserRule.SPEED);
		assertEquals(5, LaserRule.OWNER_GRACE_TICKS);
		assertEquals(0.3, LaserRule.ENTITY_MARGIN);
		assertEquals(0.5f, LaserRule.MISS_LOSS);
		assertEquals(0.9f, LaserRule.DROP_CHANCE);
		assertEquals(10, LaserRule.FIRE_ONE_IN);
		assertEquals(5.0f, LaserRule.EXPLOSION_POWER);
		assertEquals(0.85f, LaserRule.EXPLOSION_DROP_RATE);
	}

	@Test
	void horizontalModeFiresOnlyWithTheEyesNearTheBlockCentre() {
		// Block at y = 64: centre 64.5; eyes less 0.1 must be within (63.0, 66.0).
		assertTrue(LaserRule.horizontalAimOk(64.6, 64));
		assertTrue(LaserRule.horizontalAimOk(66.05, 64));
		assertFalse(LaserRule.horizontalAimOk(66.2, 64));
		assertFalse(LaserRule.horizontalAimOk(63.0, 64));
		assertTrue(LaserRule.horizontalAimOk(63.15, 64));
		assertFalse(LaserRule.horizontalAimOk(70.0, 64));
	}

	@Test
	void anEntityTakesTheWholePartOfThePower() {
		assertEquals(5, Mode.MINING.beam().entityDamage());
		assertEquals(4, new Beam(1.0f, 4.99f, 1).entityDamage());
		assertEquals(0, new Beam(1.0f, 0.5f, 1).entityDamage());
		assertEquals(0, new Beam(1.0f, -0.2f, 1).entityDamage());
	}
}
