package com.goodoldtimes.forestry.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The electrical engine, stepped tick by tick with no game; numbers stepped in jshell. */
class ElectricalEngineRuleTest {
	private static ElectricalEngineRule engine(int eu) {
		ElectricalEngineRule engine = new ElectricalEngineRule();
		engine.setEu(eu);
		return engine;
	}

	@Test
	void theNumbersOfTheKind() {
		ElectricalEngineRule engine = engine(0);
		assertEquals(10000, engine.maxEnergy());
		assertEquals(200, engine.maxExtracted());
		assertEquals(3000, engine.maxHeat());
	}

	@Test
	void sixEuBecomeTwoMj() {
		ElectricalEngineRule engine = engine(13);
		assertTrue(engine.burning());
		engine.tick(false, 0, null);
		assertEquals(2, engine.energy());
		assertEquals(7, engine.eu());
		engine.tick(true, 1, null);
		assertEquals(4, engine.energy());
		assertEquals(1, engine.eu());
		assertFalse(engine.burning());
		engine.tick(true, 2, null);
		assertEquals(4, engine.energy());
		assertEquals(1, engine.eu());
	}

	@Test
	void energyCapsAtTheMaximum() {
		ElectricalEngineRule engine = engine(60);
		engine.setEnergy(9999);
		engine.tick(false, 0, null);
		assertEquals(10000, engine.energy());
		assertEquals(54, engine.eu());
	}

	@Test
	void heatNeverChanges() {
		// 600 EU over 150 ticks: 100 burns, 200 MJ (jshell); heat stays 0, always COOL.
		ElectricalEngineRule engine = engine(600);
		for (int t = 0; t < 150; t++) {
			engine.tick(true, t, null);
		}
		assertEquals(200, engine.energy());
		assertEquals(0, engine.eu());
		assertEquals(0, engine.heat());
		assertEquals(HeatStage.COOL, engine.stage());
		assertEquals(0.03F, engine.pistonSpeed());
	}

	@Test
	void netGivesNothingWithoutRedstone() {
		ElectricalEngineRule engine = engine(0);
		assertEquals(512, engine.inject(512, false));
		assertEquals(0, engine.eu());
		assertFalse(engine.demands(false));
	}

	@ParameterizedTest
	@CsvSource({
		// store, packet, store after, returned (jshell)
		"0, 5, 5, 0",
		"0, 12, 12, 0",
		"0, 512, 12, 500",
		"10, 1, 11, 0",
		"10, 2, 12, 0",
		"100, 32, 12, 120"})
	void netFillsOnlyToTwelve(int store, int packet, int after, int back) {
		ElectricalEngineRule engine = engine(store);
		assertEquals(back, engine.inject(packet, true));
		assertEquals(after, engine.eu());
	}

	@ParameterizedTest
	@CsvSource({"0, true", "10, true", "11, false", "12, false"})
	void demandsBelowEleven(int store, boolean demands) {
		assertEquals(demands, engine(store).demands(true));
	}

	@Test
	void batteryFillsUpToSixtyThousand() {
		List<Integer> asked = new ArrayList<>();
		ElectricalEngineRule engine = engine(0);
		engine.drainBattery(space -> {
			asked.add(space);
			return 40000;
		});
		assertEquals(40000, engine.eu());
		engine.drainBattery(space -> {
			asked.add(space);
			return space;
		});
		assertEquals(60000, engine.eu());
		engine.drainBattery(space -> {
			asked.add(space);
			return space;
		});
		assertEquals(List.of(60000, 20000), asked);
		assertEquals(60000, engine.eu());
		// The net does not ask a full store; the battery store burns down without redstone.
		assertFalse(engine.demands(true));
		engine.tick(false, 0, null);
		assertEquals(59994, engine.eu());
	}

	@Test
	void batteryAskedForTheSpaceLeft() {
		List<Integer> asked = new ArrayList<>();
		ElectricalEngineRule engine = engine(59990);
		engine.drainBattery(space -> {
			asked.add(space);
			return 10;
		});
		assertEquals(List.of(10), asked);
		assertEquals(60000, engine.eu());
	}
}
