package com.goodoldtimes.buildcraft.silicon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * The assembly table stepped with no game. Expected numbers come from a jshell script that steps
 * the reference statements of the table (plan, cancel, next recipe, tick, completion) on the same
 * scenarios.
 */
class AssemblyRuleTest {
	private static final Map<String, AssemblyRule.Spec<String>> BOOK = Map.of(
			"chip", new AssemblyRule.Spec<>(List.of("redstone"), 10000),
			"iron_chip", new AssemblyRule.Spec<>(List.of("redstone", "iron"), 20000));

	/** Twelve slots of kinds and counts. */
	private static final class Slots implements AssemblyRule.Slots<String> {
		final String[] kinds = new String[12];
		final int[] counts = new int[12];

		Slots put(int slot, String kind, int count) {
			kinds[slot] = kind;
			counts[slot] = count;
			return this;
		}

		@Override
		public int size() {
			return kinds.length;
		}

		@Override
		public String kind(int slot) {
			return kinds[slot];
		}

		@Override
		public void removeOne(int slot) {
			counts[slot]--;
			if (counts[slot] == 0) {
				kinds[slot] = null;
			}
		}
	}

	private static AssemblyRule<String, String> table() {
		return new AssemblyRule<>(BOOK::get);
	}

	@Test
	void aNewTableHasNoEnergyNoPlanAndNoCurrentRecipe() {
		AssemblyRule<String, String> table = table();
		assertEquals(0.0F, table.energyStored());
		assertTrue(table.planned().isEmpty());
		assertNull(table.current());
		assertEquals(0.0F, table.completionRatio(70));
	}

	@Test
	void aRecipeNeedsEachInputKindButNotItsCount() {
		AssemblyRule<String, String> table = table();
		Slots slots = new Slots().put(7, "redstone", 1);
		assertTrue(table.canBeDone("chip", slots));
		assertFalse(table.canBeDone("iron_chip", slots));
		assertFalse(table.canBeDone("unknown", slots));
		slots.put(2, "iron", 1);
		assertEquals(List.of("chip", "iron_chip"), table.potentialOutputs(List.of("chip", "iron_chip", "unknown"), slots));
	}

	@Test
	void plannedRecipesAreMadeInTurnAndTheSurplusIsLost() {
		AssemblyRule<String, String> table = table();
		Slots slots = new Slots().put(0, "redstone", 2).put(3, "iron", 1);
		List<String> made = new ArrayList<>();
		table.planOutput("iron_chip");
		table.planOutput("chip");
		assertEquals("iron_chip", table.current());

		table.receiveLaserEnergy(19999.5F);
		table.tick(slots, made::add);
		assertTrue(made.isEmpty());
		assertEquals(19999.5F, table.energyStored());
		assertEquals(69.99825F, table.completionRatio(70));

		table.receiveLaserEnergy(5000.5F);
		table.tick(slots, made::add);
		assertEquals(List.of("iron_chip"), made);
		assertEquals(0.0F, table.energyStored());
		assertEquals("[1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0]", Arrays.toString(slots.counts));
		assertEquals("chip", table.current());

		table.receiveLaserEnergy(4000);
		assertEquals(28.0F, table.completionRatio(70));
		table.receiveLaserEnergy(6000);
		table.tick(slots, made::add);
		assertEquals(List.of("iron_chip", "chip"), made);
		assertEquals("[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0]", Arrays.toString(slots.counts));
		assertNull(table.current());
		assertEquals(List.of("iron_chip", "chip"), table.planned());

		table.receiveLaserEnergy(123);
		table.tick(slots, made::add);
		assertEquals(123.0F, table.energyStored());
	}

	@Test
	void aCurrentRecipeThatCannotBeDoneGivesWayToTheNext() {
		AssemblyRule<String, String> table = table();
		Slots slots = new Slots().put(5, "redstone", 1);
		table.planOutput("iron_chip");
		table.planOutput("chip");
		assertEquals("iron_chip", table.current());
		table.tick(slots, made -> { });
		assertEquals("chip", table.current());
	}

	@Test
	void cancellingMakesTheFirstPlannedRecipeCurrent() {
		AssemblyRule<String, String> table = table();
		table.planOutput("chip");
		table.planOutput("iron_chip");
		table.cancelPlanOutput("iron_chip");
		assertEquals("chip", table.current());

		table.planOutput("iron_chip");
		table.cancelPlanOutput("chip");
		assertEquals("iron_chip", table.current());
		assertEquals(List.of("iron_chip"), table.planned());

		table.cancelPlanOutput("iron_chip");
		assertNull(table.current());
		assertTrue(table.planned().isEmpty());
	}

	@Test
	void aSetSlotStartsThePlanOnlyWhenNothingIsCurrent() {
		AssemblyRule<String, String> table = table();
		Slots slots = new Slots();
		table.planOutput("chip");
		table.tick(slots, made -> { });
		assertNull(table.current());
		slots.put(0, "redstone", 1);
		table.slotSet(slots);
		assertEquals("chip", table.current());
	}

	@Test
	void loadKeepsTheCurrentRecipeOnlyWhenPlanned() {
		AssemblyRule<String, String> table = table();
		table.load(42.5F, List.of("chip", "iron_chip", "chip"), "iron_chip");
		assertEquals(42.5F, table.energyStored());
		assertEquals(List.of("chip", "iron_chip"), table.planned());
		assertEquals("iron_chip", table.current());

		table.load(0, List.of("chip"), "iron_chip");
		assertNull(table.current());
	}
}
