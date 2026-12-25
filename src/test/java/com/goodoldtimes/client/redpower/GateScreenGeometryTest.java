package com.goodoldtimes.client.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Locale;

import com.goodoldtimes.client.redpower.GateScreenGeometry.Box;
import com.goodoldtimes.client.redpower.GateScreenGeometry.Layout;
import com.goodoldtimes.client.redpower.GateScreenGeometry.Row;
import com.goodoldtimes.client.redpower.GateScreenGeometry.Step;

import org.junit.jupiter.api.Test;

/** The places, the steps and the numbers of the gate screen, against the 1.2.5 screens. */
class GateScreenGeometryTest {
	/** Left edges of the six buttons, from the original's expression 10 + 208 * i / 6. */
	private static final int[] LEFTS = {10, 44, 79, 114, 148, 183};

	@Test
	void theIntervalHasOneRow() {
		assertEquals(82, GateScreenGeometry.INTERVAL.height());
		assertEquals(List.of(new Row(10, 50)), GateScreenGeometry.INTERVAL.rows());
		assertButtons(GateScreenGeometry.INTERVAL, 0, 50);
	}

	@Test
	void theCounterHasThreeRows() {
		assertEquals(117, GateScreenGeometry.COUNTER.height());
		assertEquals(List.of(new Row(10, 20), new Row(45, 55), new Row(80, 90)), GateScreenGeometry.COUNTER.rows());
		assertButtons(GateScreenGeometry.COUNTER, 0, 20);
		assertButtons(GateScreenGeometry.COUNTER, 1, 55);
		assertButtons(GateScreenGeometry.COUNTER, 2, 90);
	}

	private static void assertButtons(Layout layout, int row, int y) {
		for (int step = 0; step < LEFTS.length; step++) {
			assertEquals(new Box(LEFTS[step], y, 34, 20), layout.button(row, step), "button " + step);
		}
	}

	@Test
	void eachButtonAddsWhatItSays() {
		assertEquals(List.of(new Step(-200, "-10s"), new Step(-20, "-1s"), new Step(-1, "-50ms"), new Step(1, "+50ms"), new Step(20, "+1s"),
				new Step(200, "+10s")), GateScreenGeometry.INTERVAL.steps());
		assertEquals(List.of(new Step(-25, "-25"), new Step(-5, "-5"), new Step(-1, "-1"), new Step(1, "+1"), new Step(5, "+5"),
				new Step(25, "+25")), GateScreenGeometry.COUNTER.steps());
	}

	@Test
	void theNumberOfValuesPicksTheScreen() {
		assertSame(GateScreenGeometry.INTERVAL, GateScreenGeometry.layout(1));
		assertSame(GateScreenGeometry.COUNTER, GateScreenGeometry.layout(3));
	}

	@Test
	void thePanelIsCentred() {
		assertEquals(99, GateScreenGeometry.start(427, 228));
		assertEquals(79, GateScreenGeometry.start(240, 82));
		assertEquals(61, GateScreenGeometry.start(240, 117));
		assertEquals(114, GateScreenGeometry.CENTRE_X);
	}

	@Test
	void theIntervalReadsInSeconds() {
		assertEquals("2.000", GateScreenGeometry.seconds(40, Locale.ROOT));
		assertEquals("0.200", GateScreenGeometry.seconds(4, Locale.ROOT));
		assertEquals("0.250", GateScreenGeometry.seconds(5, Locale.ROOT));
		assertEquals("300.050", GateScreenGeometry.seconds(6001, Locale.ROOT));
		assertEquals("2,000", GateScreenGeometry.seconds(40, Locale.forLanguageTag("pt-BR")));
	}
}
