package com.goodoldtimes.buildcraft.gate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.buildcraft.transport.PipeTransport;

/** Gate resolution and the statements a gate offers, against the behaviour doc. */
class GateLogicTest {
	private static final Statements.Trigger T = Statements.MACHINE_ACTIVE;

	/** Slots of a gate: trigger, value it reads, action. */
	private static GateLogic.Result resolve(GateKind kind, Object... slots) {
		Statements.Trigger[] triggers = new Statements.Trigger[GateKind.MAX_SLOTS];
		Statements.Action[] actions = new Statements.Action[GateKind.MAX_SLOTS];
		boolean[] values = new boolean[GateKind.MAX_SLOTS];
		for (int i = 0; i < slots.length / 3; i++) {
			triggers[i] = (Statements.Trigger) slots[3 * i];
			values[i] = (Boolean) slots[3 * i + 1];
			actions[i] = (Statements.Action) slots[3 * i + 2];
		}
		return GateLogic.resolve(kind, triggers, actions, (slot, trigger) -> values[slot]);
	}

	@Test
	void aSingleSlotGivesItsValue() {
		assertTrue(resolve(GateKind.SINGLE, T, true, Statements.REDSTONE).redstone());
		assertFalse(resolve(GateKind.SINGLE, T, false, Statements.REDSTONE).redstone());
	}

	@Test
	void andKindsNeedEveryTriggerOfTheAction() {
		for (GateKind kind : List.of(GateKind.AND_2, GateKind.AND_3, GateKind.AND_4)) {
			assertFalse(resolve(kind, T, true, Statements.REDSTONE, T, false, Statements.REDSTONE).redstone());
			assertFalse(resolve(kind, T, false, Statements.REDSTONE, T, true, Statements.REDSTONE).redstone());
			assertTrue(resolve(kind, T, true, Statements.REDSTONE, T, true, Statements.REDSTONE).redstone());
		}
	}

	@Test
	void orKindsNeedAnyTriggerOfTheAction() {
		for (GateKind kind : List.of(GateKind.SINGLE, GateKind.OR_2, GateKind.OR_3, GateKind.OR_4)) {
			assertTrue(resolve(kind, T, false, Statements.REDSTONE, T, true, Statements.REDSTONE).redstone());
			assertFalse(resolve(kind, T, false, Statements.REDSTONE, T, false, Statements.REDSTONE).redstone());
		}
	}

	@Test
	void eachActionCombinesOnlyItsOwnSlots() {
		GateLogic.Result result = resolve(GateKind.AND_4,
				T, true, Statements.REDSTONE,
				T, false, Statements.RED_SIGNAL,
				T, true, Statements.YELLOW_SIGNAL,
				T, true, Statements.REDSTONE);
		assertTrue(result.redstone());
		assertEquals(Set.of(WireColor.YELLOW), result.signals());
		assertTrue(result.broadcasts(WireColor.YELLOW));
		assertFalse(result.broadcasts(WireColor.RED));
		assertEquals(List.of(), result.actions());
	}

	@Test
	void aSlotMissingAHalfIsSkipped() {
		GateLogic.Result result = resolve(GateKind.AND_2, T, true, Statements.REDSTONE, null, false, Statements.REDSTONE);
		assertTrue(result.redstone());
		assertFalse(resolve(GateKind.SINGLE, T, true, null).redstone());
	}

	@Test
	void otherActionsComeOutInRegistrationOrder() {
		GateLogic.Result result = resolve(GateKind.OR_4,
				T, true, Statements.LOOP,
				T, false, Statements.OFF,
				T, true, Statements.ON,
				T, true, Statements.BLUE_SIGNAL);
		assertEquals(List.of(Statements.ON, Statements.LOOP), result.actions());
		assertEquals(Set.of(WireColor.BLUE), result.signals());
		assertFalse(result.redstone());
	}

	@Test
	void noGateMeansNoOutput() {
		assertSame(GateLogic.Result.NONE, resolve(GateKind.NONE, T, true, Statements.REDSTONE));
	}

	@Test
	void theTriggerSeesItsSlotAndIsNotReadOnceDecided() {
		Statements.Trigger[] triggers = { T, Statements.REDSTONE_ACTIVE, T };
		Statements.Action[] actions = { Statements.REDSTONE, Statements.REDSTONE, Statements.REDSTONE };
		List<Integer> read = new ArrayList<>();
		GateLogic.resolve(GateKind.OR_3, triggers, actions, (slot, trigger) -> {
			read.add(slot);
			assertSame(triggers[slot], trigger);
			return slot == 0;
		});
		assertEquals(List.of(0), read);
		read.clear();
		GateLogic.resolve(GateKind.AND_3, triggers, actions, (slot, trigger) -> {
			read.add(slot);
			return slot != 1;
		});
		assertEquals(List.of(0, 1), read);
	}

	@Test
	void offeredActionsFollowWiresAndTier() {
		Set<WireColor> all = EnumSet.allOf(WireColor.class);
		assertEquals(List.of(), GateLogic.offeredActions(GateKind.NONE, all, true));
		assertEquals(List.of(Statements.REDSTONE), GateLogic.offeredActions(GateKind.SINGLE, all, false));
		assertEquals(List.of(Statements.RED_SIGNAL, Statements.REDSTONE), GateLogic.offeredActions(GateKind.OR_2, all, false));
		assertEquals(List.of(Statements.RED_SIGNAL, Statements.BLUE_SIGNAL, Statements.REDSTONE),
				GateLogic.offeredActions(GateKind.AND_3, all, false));
		assertEquals(List.of(Statements.RED_SIGNAL, Statements.BLUE_SIGNAL, Statements.GREEN_SIGNAL, Statements.YELLOW_SIGNAL,
				Statements.REDSTONE, Statements.ON, Statements.OFF, Statements.LOOP),
				GateLogic.offeredActions(GateKind.OR_4, all, true));
		assertEquals(List.of(Statements.YELLOW_SIGNAL, Statements.REDSTONE),
				GateLogic.offeredActions(GateKind.AND_4, Set.of(WireColor.YELLOW), false));
		assertEquals(List.of(Statements.REDSTONE), GateLogic.offeredActions(GateKind.AND_3, Set.of(WireColor.GREEN), false));
	}

	@Test
	void pipeTriggersFollowWiresTierAndTransport() {
		Set<WireColor> all = EnumSet.allOf(WireColor.class);
		assertEquals(List.of(), GateLogic.pipeTriggers(GateKind.NONE, all, PipeTransport.ITEMS));
		assertEquals(List.of(Statements.PIPE_EMPTY, Statements.PIPE_ITEMS, Statements.REDSTONE_ACTIVE, Statements.REDSTONE_INACTIVE),
				GateLogic.pipeTriggers(GateKind.SINGLE, all, PipeTransport.ITEMS));
		assertEquals(List.of(Statements.RED_SIGNAL_ACTIVE, Statements.RED_SIGNAL_INACTIVE,
				Statements.PIPE_EMPTY, Statements.PIPE_LIQUIDS, Statements.REDSTONE_ACTIVE, Statements.REDSTONE_INACTIVE),
				GateLogic.pipeTriggers(GateKind.AND_2, all, PipeTransport.FLUIDS));
		assertEquals(List.of(Statements.BLUE_SIGNAL_ACTIVE, Statements.BLUE_SIGNAL_INACTIVE,
				Statements.PIPE_EMPTY, Statements.PIPE_ENERGY, Statements.REDSTONE_ACTIVE, Statements.REDSTONE_INACTIVE),
				GateLogic.pipeTriggers(GateKind.OR_3, Set.of(WireColor.BLUE, WireColor.GREEN), PipeTransport.POWER));
		assertEquals(List.of(Statements.RED_SIGNAL_ACTIVE, Statements.RED_SIGNAL_INACTIVE,
				Statements.BLUE_SIGNAL_ACTIVE, Statements.BLUE_SIGNAL_INACTIVE,
				Statements.GREEN_SIGNAL_ACTIVE, Statements.GREEN_SIGNAL_INACTIVE,
				Statements.YELLOW_SIGNAL_ACTIVE, Statements.YELLOW_SIGNAL_INACTIVE,
				Statements.REDSTONE_ACTIVE, Statements.REDSTONE_INACTIVE),
				GateLogic.pipeTriggers(GateKind.AND_4, all, PipeTransport.STRUCTURE));
	}

	@Test
	void theGateRunsEveryTenTicks() {
		assertEquals(10, GateLogic.PERIOD);
	}
}
