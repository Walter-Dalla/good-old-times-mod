package com.goodoldtimes.buildcraft.gate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

/** Gate kinds, wire colours and the statement ids saved in worlds, against the behaviour doc. */
class StatementsTest {
	@Test
	void theTriggerIdsAreTheTableInOrder() {
		assertEquals(List.of(
				"redstone_active", "redstone_inactive",
				"machine_active", "machine_inactive",
				"inventory_empty", "inventory_contains", "inventory_space", "inventory_full",
				"liquid_empty", "liquid_contains", "liquid_space", "liquid_full",
				"pipe_empty", "pipe_items", "pipe_liquids", "pipe_energy",
				"red_signal_active", "red_signal_inactive",
				"blue_signal_active", "blue_signal_inactive",
				"green_signal_active", "green_signal_inactive",
				"yellow_signal_active", "yellow_signal_inactive",
				"engine_blue", "engine_green", "engine_yellow", "engine_red"),
				Statements.BUILDCRAFT_TRIGGERS.stream().map(Statements.Trigger::id).toList());
	}

	@Test
	void theActionIdsAreTheTableInOrder() {
		assertEquals(List.of("redstone", "red_signal", "blue_signal", "green_signal", "yellow_signal", "on", "off", "loop"),
				Statements.BUILDCRAFT_ACTIONS.stream().map(Statements.Action::id).toList());
	}

	@Test
	void theRegistriesStartWithTheBuildCraftStatements() {
		List<Statements.Trigger> triggers = Statements.TRIGGERS.values();
		List<Statements.Action> actions = Statements.ACTIONS.values();
		assertEquals(Statements.BUILDCRAFT_TRIGGERS, triggers.subList(0, 28));
		assertEquals(Statements.BUILDCRAFT_ACTIONS, actions.subList(0, 8));
		assertSame(Statements.PIPE_ITEMS, Statements.TRIGGERS.get("pipe_items"));
		assertSame(Statements.LOOP, Statements.ACTIONS.get("loop"));
		assertNull(Statements.TRIGGERS.get("no_such_trigger"));
	}

	@Test
	void onlyContainsSpaceAndPipeContentTriggersTakeAParameter() {
		Set<String> withParameter = Statements.BUILDCRAFT_TRIGGERS.stream()
				.filter(Statements.Trigger::parameter).map(Statements.Trigger::id).collect(Collectors.toSet());
		assertEquals(Set.of("inventory_contains", "inventory_space", "liquid_contains", "liquid_space", "pipe_items", "pipe_liquids"),
				withParameter);
	}

	@Test
	void aSecondRegistrationOfAnIdThrows() {
		assertThrows(IllegalArgumentException.class, () -> Statements.trigger("redstone_active", false));
		assertThrows(IllegalArgumentException.class, () -> Statements.action("on"));
		assertEquals(1, Statements.TRIGGERS.values().stream().filter(t -> t.id().equals("redstone_active")).count());
	}

	@Test
	void aRegistryKeepsInsertionOrder() {
		Statements.Registry<Statements.Action> registry = new Statements.Registry<>();
		registry.register(new Statements.Action("zeta"));
		registry.register(new Statements.Action("alpha"));
		registry.register(new Statements.Action("mid"));
		assertEquals(List.of("zeta", "alpha", "mid"), registry.values().stream().map(Statements.Action::id).toList());
		assertEquals(1, registry.indexOf(new Statements.Action("alpha")));
		assertThrows(IllegalArgumentException.class, () -> registry.register(new Statements.Action("alpha")));
	}

	@Test
	void signalStatementsFollowTheColour() {
		for (WireColor color : WireColor.values()) {
			assertEquals(color.id() + "_signal_active", Statements.signalActive(color).id());
			assertEquals(color.id() + "_signal_inactive", Statements.signalInactive(color).id());
			assertEquals(color.id() + "_signal", Statements.signal(color).id());
			assertSame(color, Statements.signalColor(Statements.signal(color)));
		}
		assertNull(Statements.signalColor(Statements.REDSTONE));
	}

	@Test
	void wireColoursAreInTheOriginalOrder() {
		assertEquals(List.of("red", "blue", "green", "yellow"), Arrays.stream(WireColor.values()).map(WireColor::id).toList());
	}

	@Test
	void gateKindsHaveTheirSlotsAndCombination() {
		assertEquals(List.of(GateKind.NONE, GateKind.SINGLE, GateKind.AND_2, GateKind.OR_2, GateKind.AND_3, GateKind.OR_3,
				GateKind.AND_4, GateKind.OR_4), List.of(GateKind.values()));
		assertEquals(List.of(0, 1, 2, 2, 4, 4, 8, 8), Arrays.stream(GateKind.values()).map(GateKind::slots).toList());
		assertEquals(List.of(false, false, true, false, true, false, true, false),
				Arrays.stream(GateKind.values()).map(GateKind::and).toList());
		assertEquals(List.of(false, false, false, false, true, true, true, true),
				Arrays.stream(GateKind.values()).map(GateKind::parameterSlots).toList());
	}

	@Test
	void wiresUnlockByTier() {
		assertEquals(List.of(false, false, true, true, true, true, true, true), unlocked(WireColor.RED));
		assertEquals(List.of(false, false, false, false, true, true, true, true), unlocked(WireColor.BLUE));
		assertEquals(List.of(false, false, false, false, false, false, true, true), unlocked(WireColor.GREEN));
		assertEquals(List.of(false, false, false, false, false, false, true, true), unlocked(WireColor.YELLOW));
	}

	@Test
	void aMachineByDefaultRefusesActions() {
		GateMachine machine = () -> true;
		assertTrue(machine.gateActive());
		assertFalse(machine.allowsGateActions());
		machine.gateAction(Statements.ON);
	}

	private static List<Boolean> unlocked(WireColor color) {
		return Arrays.stream(GateKind.values()).map(kind -> kind.unlocks(color)).toList();
	}
}
