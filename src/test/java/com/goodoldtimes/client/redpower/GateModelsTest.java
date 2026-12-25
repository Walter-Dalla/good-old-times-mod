package com.goodoldtimes.client.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.redpower.logic.GateParts;
import com.goodoldtimes.redpower.logic.GateState;

import org.junit.jupiter.api.Test;

/** The models, the pointers, the items and the red dust of the gates. The whole drawing is compared by {@code tools/oracle}. */
class GateModelsTest {
	@Test
	void aPuffComesOnlyFromALitTorchChosenAmongAll() {
		assertEquals(2, GateParts.torchCount(GateKind.OR, 0));
		assertNull(GateParts.puff(GateKind.OR, 0, 0b10, 0));
		GateParts.Spot puff = GateParts.puff(GateKind.OR, 0, 0b10, 1);
		assertNotNull(puff);
		// The original's torch at 0.28, -0.15, 0, from the middle of the block.
		assertSpot(0.28, -0.15, 0, puff);
		// On the east wall FRONT is up, and the plate looks west.
		assertSpot(0.15, 0.28, 0, puff.turned(5, 0));
		assertNull(GateParts.puff(GateKind.OR, 0, 0, 1));
		// The clocks and the counter too.
		assertNotNull(GateParts.puff(GateKind.TIMER, 0, GateParts.lit(GateKind.TIMER, 0, 0, 0, 0, 0, 0), 0));
		assertNull(GateParts.puff(GateKind.TIMER, 0, GateParts.lit(GateKind.TIMER, 0, 0, GateState.DISABLED, 0, 0, 0), 0));
		assertNotNull(GateParts.puff(GateKind.COUNTER, 0, GateParts.lit(GateKind.COUNTER, 0, 0, 0, 0, 0, 10), 2));
		assertEquals(0, GateParts.torchCount(GateKind.RANDOMIZER, 0));
	}

	private static void assertSpot(double x, double y, double z, GateParts.Spot spot) {
		assertEquals(x, spot.x(), 1.0E-3);
		assertEquals(y, spot.y(), 1.0E-3);
		assertEquals(z, spot.z(), 1.0E-3);
	}
}
