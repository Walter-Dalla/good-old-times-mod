package com.goodoldtimes.forestry.cultivation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.IntUnaryOperator;
import org.junit.jupiter.api.Test;

/** The wear of humus, with no game: which plant of the layer above decides, the 1-in-70 draw, the sand. */
class HumusRuleTest {
	private static final IntUnaryOperator ZERO = bound -> 0;

	@Test
	void plantRightAboveNeverDegrades() {
		assertFalse(HumusRule.decide((dx, dz) -> dx == 0 && dz == 0, ZERO));
	}

	@Test
	void plantOnAnyOtherCellMayDegrade() {
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				int px = x;
				int pz = z;
				assertEquals(x != 0 || z != 0, HumusRule.decide((dx, dz) -> dx == px && dz == pz, ZERO), x + ", " + z);
			}
		}
	}

	@Test
	void firstPlantMetDecides() {
		assertTrue(HumusRule.decide((dx, dz) -> dx == -1 && dz == -1 || dx == 0 && dz == 0, ZERO),
				"the north-west one is met before the one right above");
		assertTrue(HumusRule.decide((dx, dz) -> dx == 0 && dz <= 0, ZERO), "so is the north one");
		assertFalse(HumusRule.decide((dx, dz) -> dx == 0 && dz >= 0, ZERO), "the south one is met after it");
		assertFalse(HumusRule.decide((dx, dz) -> dx == 1 || dx == 0 && dz == 0, ZERO), "so are the east ones");
	}

	@Test
	void oneInSeventy() {
		int degraded = 0;
		for (int roll = 0; roll < 70; roll++) {
			int drawn = roll;
			if (HumusRule.decide((dx, dz) -> dx == 1, bound -> {
				assertEquals(70, bound);
				return drawn;
			})) {
				degraded++;
			}
		}
		assertEquals(1, degraded);
	}

	@Test
	void thirdDegradationIsSand() {
		assertFalse(HumusRule.becomesSand(0));
		assertFalse(HumusRule.becomesSand(1));
		assertTrue(HumusRule.becomesSand(2));
	}

	@Test
	void noPlantNoChange() {
		assertFalse(HumusRule.decide((dx, dz) -> false, ZERO));
	}
}
