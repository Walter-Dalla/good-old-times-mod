package com.goodoldtimes.ee2.energy;

import static com.goodoldtimes.ee2.energy.MachineBench.HUGE;
import static com.goodoldtimes.ee2.energy.MachineBench.around;
import static com.goodoldtimes.ee2.energy.MachineBench.ein;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.goodoldtimes.ee2.energy.MachineBench.Slots;
import com.goodoldtimes.ee2.energy.MachineBench.Taker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Single cases of the relay; tools/oracle/cases/ee2-relay compares it with the original in networks. */
class RelayRuleTest {
	private static final int LAST = 7;
	private static final int MAXIMUM = 100_000 * 80;
	private static final String REDSTONE = "minecraft:redstone";
	private static final String DARK_MATTER = "good-old-times:dark_matter";

	private final Slots slots = new Slots(RelayLevel.MK1.slots());

	private RelayRule mk1(int stock, EmcNode... neighbours) {
		return relay(RelayLevel.MK1, slots, stock, neighbours);
	}

	private static RelayRule relay(RelayLevel level, Slots slots, int stock, EmcNode... neighbours) {
		RelayRule rule = new RelayRule(level, slots, around(neighbours), MachineBench::emc);
		rule.load(stock, 0);
		return rule;
	}

	private static List<List<Integer>> packets(Taker... takers) {
		return List.of(takers).stream().map(taker -> taker.packets).toList();
	}

	@Test
	void theLevels() {
		List<RelayLevel> levels = List.of(RelayLevel.values());
		assertEquals(List.of(8, 14, 22), levels.stream().map(RelayLevel::slots).toList());
		assertEquals(List.of(4, 12, 40), levels.stream().map(RelayLevel::bonus).toList());
		assertEquals(List.of(64, 192, 640), levels.stream().map(RelayLevel::output).toList());
		assertEquals(List.of(100_000, 1_000_000, 10_000_000), levels.stream().map(RelayLevel::maximum).toList());
		assertEquals(List.of(20, 5, 1), levels.stream().map(RelayLevel::burnInterval).toList());
		assertEquals(List.of(7, 11, 15), levels.stream().map(RelayLevel::light).toList());
		assertEquals(4, mk1(0).relayBonus());
		assertTrue(mk1(0).isRelay());
	}

	@Test
	void aPacketGoesStraightToEverySideInParts() {
		Taker first = new Taker(HUGE);
		Taker small = new Taker(10);
		Taker last = new Taker(HUGE);
		RelayRule rule = mk1(0, first, small, last);
		assertTrue(rule.receive(20, true));
		assertEquals(List.of(List.of(10), List.of(10), List.of(10)), packets(first, small, last));
		assertEquals(0, rule.accumulated());
	}

	@Test
	void aPacketTooSmallToSplitIsStored() {
		Taker first = new Taker(HUGE);
		Taker second = new Taker(HUGE);
		RelayRule rule = mk1(0, first, second);
		assertTrue(rule.receive(1, true));
		assertEquals(List.of(List.of(), List.of()), packets(first, second));
		assertEquals(1, rule.accumulated());
	}

	@Test
	void aRelayGivesNothingToARelay() {
		RelayRule other = relay(RelayLevel.MK2, new Slots(RelayLevel.MK2.slots()), 0);
		RelayRule rule = mk1(1000, other);
		assertTrue(rule.receive(20, true));
		rule.tick(1.0F);
		assertEquals(1020, rule.stock());
		assertEquals(0, other.accumulated());
	}

	@Test
	void theLimitDoesNotCountThePacketsSinceTheLastTick() {
		RelayRule rule = mk1(MAXIMUM - 164);
		for (int packet = 0; packet < 6; packet++) {
			assertTrue(rule.receive(164, true));
		}
		rule.tick(1.0F);
		assertEquals(MAXIMUM + 820, rule.stock());
		assertFalse(rule.receive(1, false));
	}

	@ParameterizedTest
	@CsvSource({"1,64", "2,32", "3,1"})
	void theStockNeverReachesZero(int takers, int left) {
		Taker[] all = new Taker[takers];
		for (int i = 0; i < takers; i++) {
			all[i] = new Taker(HUGE);
		}
		RelayRule rule = mk1(64, all);
		rule.tick(1.0F);
		assertEquals(left, rule.stock());
	}

	@Test
	void moreThanTheOutputMayLeave() {
		Taker first = new Taker(HUGE);
		Taker small = new Taker(63);
		Taker last = new Taker(HUGE);
		RelayRule rule = mk1(1000, first, small, last);
		rule.tick(1.0F);
		assertEquals(List.of(List.of(32), List.of(32), List.of(32)), packets(first, small, last));
		assertEquals(904, rule.stock());
	}

	@Test
	void theTimeFactorSpeedsTheOutput() {
		Taker taker = new Taker(HUGE);
		mk1(1000, taker).tick(TimeFactorRule.reciprocal(0.9F));
		assertEquals(List.of(71), taker.packets);
	}

	@ParameterizedTest
	@CsvSource({"80,0", "81,1", "160,2", "8000,64"})
	void aStarInTheLastSlotIsChargedAboveOneEmc(int stock, int points) {
		slots.set(LAST, ein(0));
		RelayRule rule = mk1(stock);
		rule.tick(1.0F);
		assertEquals(points, slots.get(LAST).points());
		assertEquals(stock - points * 80, rule.stock());
	}

	@Test
	void aStarIsChargedOnlyWhenTheStockReachesTheOutput() {
		Slots large = new Slots(RelayLevel.MK3.slots()).with(21, ein(0));
		RelayRule rule = relay(RelayLevel.MK3, large, 639);
		rule.tick(1.0F);
		assertEquals(639, rule.stock());
		rule.setStock(640);
		rule.tick(1.0F);
		assertEquals(8, large.get(21).points());
	}

	@Test
	void aStarInSlotZeroIsDrainedUntilTheMaximum() {
		slots.set(0, ein(1000));
		RelayRule rule = mk1(0);
		rule.tick(1.0F);
		assertEquals(936, slots.get(0).points());
		assertEquals(64 * 80, rule.stock());
		rule.setStock(MAXIMUM - 160);
		rule.tick(1.0F);
		assertEquals(934, slots.get(0).points());
		assertEquals(MAXIMUM, rule.stock());
	}

	@Test
	void anItemBurnsEveryTwentyTicks() {
		slots.set(3, MachineStack.of(REDSTONE, 3));
		RelayRule rule = mk1(0);
		rule.tick(1.0F);
		assertEquals(MachineStack.of(REDSTONE, 2), slots.get(0));
		assertNull(slots.get(3));
		assertEquals(64 * 80, rule.stock());
		assertEquals(19, rule.counter());
		for (int tick = 0; tick < 19; tick++) {
			rule.tick(1.0F);
		}
		assertEquals(64 * 80, rule.stock());
		rule.tick(1.0F);
		assertEquals(2 * 64 * 80, rule.stock());
	}

	@Test
	void theLastBufferSlotRefillsFirstAndWorthlessItemsStay() {
		slots.with(2, MachineStack.of(REDSTONE, 1)).with(5, MachineStack.of("minecraft:coal", 2)).with(6, MachineStack.of("minecraft:bedrock", 1));
		mk1(0).tick(1.0F);
		assertEquals(MachineStack.of("minecraft:coal", 1), slots.get(0));
		assertEquals(MachineStack.of("minecraft:bedrock", 1), slots.get(6));
	}

	@Test
	void darkMatterNeverBurnsInTheFirstRelay() {
		slots.with(1, MachineStack.of(REDSTONE, 1)).with(6, MachineStack.of(DARK_MATTER, 1));
		RelayRule rule = mk1(0);
		for (int tick = 0; tick < 100; tick++) {
			rule.tick(1.0F);
		}
		assertEquals(MachineStack.of(DARK_MATTER, 1), slots.get(0));
		assertEquals(MachineStack.of(REDSTONE, 1), slots.get(1));
		assertEquals(0, rule.stock());
	}

	@Test
	void aCollectorBesideFeedsTheRelayWithTheBonus() {
		RelayRule rule = mk1(0);
		new CollectorRule(CollectorLevel.MK1, new Slots(11), around(rule), MachineBench::emc, null).tick(15, false, 1.0F);
		assertEquals(20, rule.accumulated());
	}
}
