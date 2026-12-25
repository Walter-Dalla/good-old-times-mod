package com.goodoldtimes.ee2.energy;

import static com.goodoldtimes.ee2.energy.MachineBench.HUGE;
import static com.goodoldtimes.ee2.energy.MachineBench.OIL_BUCKET;
import static com.goodoldtimes.ee2.energy.MachineBench.around;
import static com.goodoldtimes.ee2.energy.MachineBench.ein;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.ee2.energy.MachineBench.Slots;
import com.goodoldtimes.ee2.energy.MachineBench.Taker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Single cases of the collector; tools/oracle/cases/ee2-collector compares it with the original at large. */
class CollectorRuleTest {
	private static final int OUTPUT = 9;
	private static final int LOCK = 10;
	private static final String REDSTONE = "minecraft:redstone";
	private static final String COAL = "minecraft:coal";

	/** A chest with or without room, and what was thrown out. */
	private static final class Chest implements CollectorRule.Outlet {
		private final boolean room;
		private final List<EnergyStack> stored = new ArrayList<>();
		private final List<EnergyStack> dropped = new ArrayList<>();

		private Chest(boolean room) {
			this.room = room;
		}

		@Override
		public boolean store(EnergyStack stack) {
			return room && stored.add(stack);
		}

		@Override
		public void drop(EnergyStack lock) {
			dropped.add(lock);
		}
	}

	private final Chest chest = new Chest(true);
	private final Slots slots = new Slots(CollectorLevel.MK1.slots());

	private CollectorRule mk1(EmcNode... neighbours) {
		return new CollectorRule(CollectorLevel.MK1, slots, around(neighbours), MachineBench.ITEMS, chest);
	}

	private static void run(CollectorRule rule, int ticks) {
		for (int tick = 0; tick < ticks; tick++) {
			rule.tick(15, false, 1.0F);
		}
	}

	@Test
	void theLevels() {
		assertEquals(List.of(11, 15, 19), List.of(CollectorLevel.values()).stream().map(CollectorLevel::slots).toList());
		assertEquals(List.of(1, 3, 10), List.of(CollectorLevel.values()).stream().map(CollectorLevel::factor).toList());
		assertEquals(List.of(800_000, 2_400_000, 4_800_000), List.of(CollectorLevel.values()).stream().map(CollectorLevel::limit).toList());
		assertEquals(List.of(7, 11, 15), List.of(CollectorLevel.values()).stream().map(CollectorLevel::light).toList());
	}

	@ParameterizedTest
	@CsvSource({"MK1,15,16", "MK2,15,48", "MK3,15,160", "MK1,6,7", "MK2,10,33", "MK3,14,150", "MK1,0,1"})
	void productionFollowsTheLightAbove(CollectorLevel level, int light, int production) {
		CollectorRule rule = new CollectorRule(level, new Slots(level.slots()), around(), MachineBench.ITEMS, chest);
		rule.tick(light, false, 1.0F);
		assertEquals(production, rule.store());
		assertEquals(light + 1, rule.sun());
	}

	@Test
	void waterThatEvaporatesIsFullLight() {
		CollectorRule rule = mk1();
		rule.tick(0, true, 1.0F);
		assertEquals(16, rule.store());
	}

	@Test
	void theTimeFactorIsTruncated() {
		CollectorRule rule = mk1();
		rule.tick(15, false, TimeFactorRule.reciprocal(0.9F));
		assertEquals(17, rule.store());
	}

	@Test
	void productionThatPassesTheLimitIsLost() {
		CollectorRule rule = mk1();
		rule.load(800_000 - 20, 0);
		run(rule, 3);
		assertEquals(800_000 - 4, rule.store());
	}

	@Test
	void thePartGoesToEverySideAndMayPassTheProduction() {
		Taker first = new Taker(HUGE);
		Taker small = new Taker(10);
		Taker last = new Taker(HUGE);
		CollectorRule rule = mk1(first, small, last);
		run(rule, 1);
		assertEquals(List.of(List.of(8), List.of(8), List.of(8)), List.of(first.packets, small.packets, last.packets));
		assertEquals(0, rule.store());
	}

	@Test
	void eachRelayGetsItsBonusOnTopOfThePart() {
		Taker plain = new Taker(HUGE);
		Taker relay = new Taker(HUGE, 4);
		run(mk1(plain, relay), 1);
		assertEquals(List.of(8), plain.packets);
		assertEquals(List.of(12), relay.packets);
	}

	@Test
	void theRemainderAndAPartBelowOneAreLost() {
		Taker[] three = {new Taker(HUGE), new Taker(HUGE), new Taker(HUGE)};
		CollectorRule rule = mk1(three);
		run(rule, 1);
		assertEquals(List.of(5), three[0].packets);
		assertEquals(0, rule.store());
		rule.tick(0, false, 1.0F);
		assertEquals(List.of(5), three[0].packets);
		assertEquals(0, rule.store());
	}

	@Test
	void aCollectorAtWorkTakesPacketsAndSendsNothing() {
		Taker taker = new Taker(HUGE);
		CollectorRule rule = mk1(taker);
		assertFalse(rule.receive(100, false));
		slots.set(0, EnergyStack.of(REDSTONE, 1));
		assertTrue(rule.receive(100, false));
		assertEquals(0, rule.accumulated());
		assertTrue(rule.receive(100, true));
		assertEquals(100, rule.accumulated());
		run(rule, 1);
		assertEquals(116, rule.store());
		assertEquals(List.of(), taker.packets);
	}

	@Test
	void aQuestionAloneRefillsSlotZero() {
		slots.set(3, EnergyStack.of(REDSTONE, 7));
		assertTrue(mk1().receive(1, false));
		assertEquals(EnergyStack.of(REDSTONE, 7), slots.get(0));
		assertNull(slots.get(3));
	}

	@Test
	void charcoalBecomesRedstoneForTheDifference() {
		slots.set(0, EnergyStack.of("minecraft:charcoal", 1));
		CollectorRule rule = mk1();
		run(rule, 159);
		assertEquals(EnergyStack.of("minecraft:charcoal", 1), slots.get(0));
		run(rule, 1);
		assertEquals(EnergyStack.of(REDSTONE, 1), slots.get(OUTPUT));
		assertEquals(0, rule.store());
	}

	@Test
	void theLockIsTheNextStep() {
		slots.with(0, EnergyStack.of("minecraft:charcoal", 1)).with(LOCK, EnergyStack.of("minecraft:glowstone", 1));
		CollectorRule rule = mk1();
		rule.load((1536 - 32) * 80, 0);
		run(rule, 1);
		// What the lock names goes to the chest, one by one.
		assertEquals(List.of(EnergyStack.of("minecraft:glowstone", 1)), chest.stored);
		assertNull(slots.get(OUTPUT));
	}

	@Test
	void withNoRoomInTheChestTheProductStaysInTheOutput() {
		slots.set(0, EnergyStack.of("good-old-times:mobius_fuel", 1));
		Chest full = new Chest(false);
		CollectorRule rule = new CollectorRule(CollectorLevel.MK1, slots, around(), MachineBench.ITEMS, full);
		rule.load(6144 * 80, 0);
		run(rule, 1);
		assertEquals(EnergyStack.of("good-old-times:aeternalis_fuel", 1), slots.get(OUTPUT));
	}

	@Test
	void aLockThatIsNoFuelIsThrownOut() {
		slots.with(0, EnergyStack.of(REDSTONE, 1)).with(LOCK, EnergyStack.of("minecraft:cobblestone", 3));
		run(mk1(), 1);
		assertEquals(List.of(EnergyStack.of("minecraft:cobblestone", 3)), chest.dropped);
		assertNull(slots.get(LOCK));
	}

	@Test
	void theProductJamsTheInputAndNothingIsLost() {
		Chest full = new Chest(false);
		slots.with(0, EnergyStack.of(REDSTONE, 2)).with(LOCK, EnergyStack.of(COAL, 1));
		CollectorRule rule = new CollectorRule(CollectorLevel.MK1, slots, around(), MachineBench.ITEMS, full);
		run(rule, 5000);
		assertEquals(EnergyStack.of(COAL, 2), slots.get(0));
		slots.set(1, EnergyStack.of(REDSTONE, 5));
		run(rule, 5000);
		assertEquals(EnergyStack.of(COAL, 2), slots.get(0));
		assertEquals(5, slots.count(REDSTONE));
		assertEquals(149_760, rule.store());
	}

	@Test
	void aBlazeRodHasNoNextStepWithoutALock() {
		slots.set(0, EnergyStack.of("minecraft:blaze_rod", 3));
		slots.set(1, EnergyStack.of(REDSTONE, 1));
		run(mk1(), 5000);
		assertEquals(EnergyStack.of("minecraft:blaze_rod", 3), slots.get(0));
		assertEquals(1, slots.count(REDSTONE));
	}

	@Test
	void aJammedUpgradeIsPaidAndGivesNothing() {
		slots.with(0, EnergyStack.of(REDSTONE, 64)).with(OUTPUT, EnergyStack.of(COAL, 63));
		for (int slot = 1; slot < OUTPUT; slot++) {
			slots.set(slot, EnergyStack.of("minecraft:cobblestone", 1));
		}
		CollectorRule rule = mk1();
		rule.load(64 * 80 * 3, 0);
		run(rule, 1);
		assertEquals(64, slots.get(OUTPUT).count());
		assertEquals(63, slots.get(0).count());
		assertEquals(16, rule.store());
	}

	@Test
	void aStarFillsAndLeavesSlotZeroWhenFull() {
		slots.set(0, ein(49_999));
		CollectorRule rule = mk1();
		rule.load(400, 0);
		run(rule, 1);
		assertEquals(ein(50_000), slots.get(0));
		assertEquals(400 + 16 - 80, rule.store());
		run(rule, 1);
		assertNull(slots.get(0));
		assertEquals(ein(50_000), slots.get(OUTPUT));
	}

	@Test
	void aStarTakesAtMostTheProductionTimesItsLevel() {
		slots.set(0, new EnergyStack("good-old-times:klein_star_drei", 1, 0, null));
		CollectorRule rule = mk1();
		rule.load(80_000, 0);
		run(rule, 1);
		assertEquals(48, slots.get(0).points());
	}

	@Test
	void stacksThatDifferInTheirDataDoNotMerge() {
		EnergyStack named = new EnergyStack(COAL, 1, 0, "named");
		slots.with(0, EnergyStack.of(REDSTONE, 1)).with(OUTPUT, named);
		CollectorRule rule = mk1();
		rule.load(64 * 80, 0);
		run(rule, 1);
		assertEquals(EnergyStack.of(COAL, 1), slots.get(OUTPUT));
		// Moved to the grid, and one slot on in the same tick.
		assertEquals(named, slots.get(2));
	}

	@ParameterizedTest
	@ValueSource(strings = {"good-old-times:lava_cell", "good-old-times:uranium_drop", "good-old-times:nikolite", OIL_BUCKET})
	void theFuelsOfTheOtherModsWorkOnlyTowardsALock(String fuel) {
		slots.set(3, EnergyStack.of(fuel, 1));
		CollectorRule rule = mk1();
		rule.load(700_000, 0);
		run(rule, 1);
		assertEquals(EnergyStack.of(fuel, 1), slots.get(0));
		assertEquals(700_016, rule.store());
		slots.set(LOCK, EnergyStack.of("good-old-times:aeternalis_fuel", 1));
		run(rule, 1);
		assertEquals("good-old-times:aeternalis_fuel", chest.stored.get(0).id());
	}

	@Test
	void aFuelOfAnotherModIsALock() {
		slots.with(0, EnergyStack.of("minecraft:charcoal", 1)).with(LOCK, EnergyStack.of("good-old-times:nikolite", 1));
		CollectorRule rule = mk1();
		rule.load(96 * 80, 0);
		run(rule, 1);
		assertEquals(List.of(EnergyStack.of("good-old-times:nikolite", 1)), chest.stored);
		assertEquals(List.of(), chest.dropped);
	}

	@Test
	void anOilBucketLeavesItsBucketInSlotZero() {
		slots.with(0, EnergyStack.of(OIL_BUCKET, 1)).with(LOCK, EnergyStack.of("good-old-times:uranium_drop", 1));
		CollectorRule rule = mk1();
		rule.load((4096 - 2816) * 80, 0);
		run(rule, 1);
		assertEquals(EnergyStack.of("minecraft:bucket", 1), slots.get(0));
		assertEquals(1, chest.stored.size());
	}

	@Test
	void withMoreOilBucketsInTheStackTheEmptyOneIsThrownOut() {
		slots.with(0, EnergyStack.of(OIL_BUCKET, 2)).with(LOCK, EnergyStack.of("good-old-times:uranium_drop", 1));
		CollectorRule rule = mk1();
		rule.load((4096 - 2816) * 80, 0);
		run(rule, 1);
		assertEquals(EnergyStack.of(OIL_BUCKET, 1), slots.get(0));
		assertEquals(List.of(EnergyStack.of("minecraft:bucket", 1)), chest.dropped);
	}

	@Test
	void aFullOutputOfNikoliteGoesToTheChestAsNikolite() {
		slots.with(0, EnergyStack.of(REDSTONE, 1)).with(OUTPUT, EnergyStack.of("good-old-times:nikolite", 64))
				.with(LOCK, EnergyStack.of("good-old-times:nikolite", 1));
		run(mk1(), 1);
		assertEquals(List.of(EnergyStack.of("good-old-times:nikolite", 64)), chest.stored);
	}
}
