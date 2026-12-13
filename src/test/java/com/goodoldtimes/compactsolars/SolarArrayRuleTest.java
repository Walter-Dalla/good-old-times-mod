package com.goodoldtimes.compactsolars;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/** The solar array's rule, with a scripted sky and no game. */
class SolarArrayRuleTest {
	private static final IntUnaryOperator NO_ITEM = production -> 0;

	private boolean sky;
	private final List<Integer> packets = new ArrayList<>();
	private final IntUnaryOperator network = amount -> {
		packets.add(amount);
		return amount;
	};

	@Test
	void theKindsTable() {
		assertEquals("lv_solar_array", SolarArrayKind.LV.id());
		assertEquals("mv_solar_array", SolarArrayKind.MV.id());
		assertEquals("hv_solar_array", SolarArrayKind.HV.id());
		assertEquals(8, SolarArrayKind.LV.output());
		assertEquals(64, SolarArrayKind.MV.output());
		assertEquals(512, SolarArrayKind.HV.output());
		assertEquals(1, SolarArrayKind.LV.tier());
		assertEquals(2, SolarArrayKind.MV.tier());
		assertEquals(3, SolarArrayKind.HV.tier());
	}

	/** Stepped in jshell from the original counter: phase 0 looks at 1, 66, 131…; 5 at 6, 71…; 63 at 64, 129… */
	@ParameterizedTest
	@ValueSource(ints = {0, 5, 63})
	void theFirstLookIsAtTickPhasePlusOneAndThenEvery65(int phase) {
		List<Integer> looks = new ArrayList<>();
		int[] tick = {0};
		SolarArrayRule rule = new SolarArrayRule(SolarArrayKind.LV, phase, () -> {
			looks.add(tick[0]);
			return true;
		});
		for (tick[0] = 1; tick[0] <= 300; tick[0]++) {
			rule.tick(NO_ITEM, network);
		}
		assertEquals(phase + 1, looks.get(0));
		for (int i = 1; i < looks.size(); i++) {
			assertEquals(65, looks.get(i) - looks.get(i - 1));
		}
		assertTrue(looks.size() >= 4);
	}

	@Test
	void nothingBeforeTheFirstLook() {
		sky = true;
		SolarArrayRule rule = new SolarArrayRule(SolarArrayKind.HV, 40, () -> sky);
		for (int i = 0; i < 40; i++) {
			rule.tick(NO_ITEM, network);
			assertFalse(rule.sun());
		}
		assertTrue(packets.isEmpty());
		rule.tick(NO_ITEM, network);
		assertTrue(rule.sun());
		assertEquals(List.of(512), packets);
	}

	@ParameterizedTest
	@EnumSource(SolarArrayKind.class)
	void withSunOneWholePacketPerTick(SolarArrayKind kind) {
		sky = true;
		SolarArrayRule rule = new SolarArrayRule(kind, 0, () -> sky);
		for (int i = 0; i < 200; i++) {
			rule.tick(NO_ITEM, network);
		}
		assertEquals(200, packets.size());
		packets.forEach(p -> assertEquals(kind.output(), p));
	}

	@Test
	void anItemTakingPartShrinksThePacketByThatMuch() {
		sky = true;
		SolarArrayRule rule = new SolarArrayRule(SolarArrayKind.MV, 0, () -> sky);
		int[] offered = {0};
		rule.tick(production -> {
			offered[0] = production;
			return 24;
		}, network);
		assertEquals(64, offered[0]);
		assertEquals(List.of(40), packets);
	}

	@Test
	void anItemTakingAllSendsNothing() {
		sky = true;
		SolarArrayRule rule = new SolarArrayRule(SolarArrayKind.LV, 0, () -> sky);
		for (int i = 0; i < 10; i++) {
			rule.tick(production -> production, network);
		}
		assertTrue(packets.isEmpty());
		assertTrue(rule.sun());
	}

	@Test
	void whatTheNetworkRefusesIsNotKept() {
		sky = true;
		SolarArrayRule rule = new SolarArrayRule(SolarArrayKind.LV, 0, () -> sky);
		List<Integer> offered = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			rule.tick(NO_ITEM, amount -> {
				offered.add(amount);
				return amount;
			});
		}
		assertEquals(List.of(8, 8, 8, 8, 8), offered);
	}

	/** Phase 0 looks at ticks 1 and 66: the sun going after tick 10 still produces up to tick 65. */
	@Test
	void theSunGoingIsNoticedAtTheNextLook() {
		sky = true;
		SolarArrayRule rule = new SolarArrayRule(SolarArrayKind.LV, 0, () -> sky);
		for (int t = 1; t <= 10; t++) {
			rule.tick(NO_ITEM, network);
		}
		sky = false;
		for (int t = 11; t <= 65; t++) {
			rule.tick(NO_ITEM, network);
		}
		assertEquals(65, packets.size());
		assertTrue(rule.sun());
		rule.tick(NO_ITEM, network);
		assertFalse(rule.sun());
		for (int t = 67; t <= 300; t++) {
			rule.tick(NO_ITEM, network);
		}
		assertEquals(65, packets.size());
	}
}
