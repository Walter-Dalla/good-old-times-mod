package com.goodoldtimes.ee2.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.ee2.storage.StorageEffects.Slot;

import org.junit.jupiter.api.Test;

class RepairRuleTest {
	private static final int VISIBLE = 104;

	private static Slot item(String id) {
		return new Slot(id, id, 1, 0, 0, 0, false);
	}

	private static Slot tool(int damage, int maxDamage, boolean excluded) {
		return new Slot("minecraft:iron_pickaxe", "minecraft:iron_pickaxe#" + damage, 1, 768, damage, maxDamage, excluded);
	}

	/** The ticks, counted from 1, in which the storage repairs. */
	private static List<Integer> repairs(RepairRule rule, int ticks) {
		List<Integer> due = new ArrayList<>();
		for (int tick = 1; tick <= ticks; tick++) {
			if (rule.tick(true)) {
				due.add(tick);
			}
		}
		return due;
	}

	@Test
	void repairsOnTheTwentyFirstTickAndThenEveryTwenty() {
		assertEquals(List.of(21, 41, 61), repairs(new RepairRule(), 80));
	}

	@Test
	void theCounterStandsStillWhileTheEffectIsOff() {
		RepairRule rule = new RepairRule();
		assertEquals(List.of(), repairs(rule, 15));
		for (int tick = 0; tick < 100; tick++) {
			assertFalse(rule.tick(false));
		}
		assertEquals(List.of(6), repairs(rule, 20));
	}

	@Test
	void repairsEveryDamagedSlotAndNoOther() {
		List<Slot> slots = List.of(
				tool(1, 250, false),
				tool(0, 250, false),
				Slot.EMPTY,
				new Slot("minecraft:cobblestone", "minecraft:cobblestone", 64, 1, 0, 0, false),
				tool(200, 1001, true),
				tool(249, 250, false));
		assertEquals(List.of(0, 5), RepairRule.repaired(slots, VISIBLE));
	}

	@Test
	void aSlotBeyondTheVisibleOnesIsNotRepaired() {
		assertEquals(List.of(0), RepairRule.repaired(List.of(tool(5, 250, false), tool(5, 250, false)), 1));
	}

	@Test
	void anEmptyStorageHasNoEffect() {
		assertEquals(new StorageEffects(false, false, false, -1, List.of()),
				StorageEffects.of(List.of(Slot.EMPTY, item("minecraft:diamond")), VISIBLE));
	}

	@Test
	void eachItemSwitchesOnItsEffects() {
		assertEquals(new StorageEffects(true, false, false, -1, List.of()),
				StorageEffects.of(List.of(item("good-old-times:talisman_of_repair")), VISIBLE));
		assertEquals(new StorageEffects(false, true, false, 0, List.of(0)),
				StorageEffects.of(List.of(item("good-old-times:gem_of_eternal_density")), VISIBLE));
		assertEquals(new StorageEffects(false, false, true, -1, List.of(0)),
				StorageEffects.of(List.of(item("good-old-times:black_hole_band")), VISIBLE));
		assertEquals(new StorageEffects(false, true, true, 0, List.of(0)),
				StorageEffects.of(List.of(item("good-old-times:void_ring")), VISIBLE));
	}

	@Test
	void aNamedGemOrOneThatKeepsEmcStillWorks() {
		Slot gem = new Slot("good-old-times:gem_of_eternal_density", "good-old-times:gem_of_eternal_density#1", 1, 0, 0, 0, false);
		assertEquals(new StorageEffects(false, true, false, 0, List.of(0)), StorageEffects.of(List.of(gem), VISIBLE));
	}

	@Test
	void theLastGemOrRingKeepsTheEmcAndAllAreSwitchedOn() {
		Slot gem = item("good-old-times:gem_of_eternal_density");
		Slot ring = item("good-old-times:void_ring");
		Slot band = item("good-old-times:black_hole_band");
		assertEquals(new StorageEffects(false, true, true, 2, List.of(0, 2, 3)),
				StorageEffects.of(List.of(gem, Slot.EMPTY, ring, band), VISIBLE));
		assertEquals(new StorageEffects(false, true, true, 1, List.of(0, 1)),
				StorageEffects.of(List.of(ring, gem), VISIBLE));
	}

	@Test
	void anItemBeyondTheVisibleSlotsSwitchesNothingOn() {
		assertEquals(new StorageEffects(false, false, false, -1, List.of()),
				StorageEffects.of(List.of(Slot.EMPTY, item("good-old-times:void_ring")), 1));
	}
}
