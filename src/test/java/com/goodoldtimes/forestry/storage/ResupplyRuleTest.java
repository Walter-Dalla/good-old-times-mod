package com.goodoldtimes.forestry.storage;

import static com.goodoldtimes.forestry.storage.BackpackRuleTest.coal;
import static com.goodoldtimes.forestry.storage.BackpackRuleTest.dirt;
import static com.goodoldtimes.forestry.storage.BackpackRuleTest.iron;
import static com.goodoldtimes.forestry.storage.BackpackRuleTest.ores;
import static com.goodoldtimes.forestry.storage.BackpackRuleTest.sums;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.forestry.storage.BackpackRule.Mode;
import com.goodoldtimes.forestry.storage.BackpackRule.Slots;
import com.goodoldtimes.forestry.storage.BackpackRuleTest.Bag;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The resupply, with no game: the counter, one unit per stack and call, and no new stack. */
class ResupplyRuleTest {
	/** One call; checks that the backpack and the player together hold the same items as before. */
	private static int tick(int counter, Slots player, Mode mode, Slots backpack) {
		Map<String, Integer> before = sums(List.of(player, backpack));
		int next = ResupplyRule.tick(counter, player, ores(mode, backpack));
		assertEquals(before, sums(List.of(player, backpack)), "nothing created nor lost");
		return next;
	}

	@Test
	void theFirst37CallsOnlyCountAndTheNextOnesAllRefill() {
		Bag player = Bag.of(40, coal(10));
		Bag backpack = Bag.of(15, coal(20));
		int counter = ResupplyRule.START;
		for (int call = 1; call <= 37; call++) {
			counter = tick(counter, player, Mode.RESUPPLY, backpack);
			assertEquals(3 + call, counter);
			player.holds(coal(10));
		}
		for (int call = 1; call <= 5; call++) {
			counter = tick(counter, player, Mode.RESUPPLY, backpack);
			assertEquals(40, counter, "it is not reset");
			player.holds(coal(10 + call));
			backpack.holds(coal(20 - call));
		}
	}

	@Test
	void eachStackOfTheBackpackGivesOneUnit() {
		Bag player = Bag.of(40, coal(10), iron(10));
		Bag backpack = Bag.of(15, coal(5), iron(5), coal(7));
		tick(ResupplyRule.READY, player, Mode.RESUPPLY, backpack);
		player.holds(coal(12), iron(11));
		backpack.holds(coal(4), iron(4), coal(6));
	}

	@Test
	void theFirstEqualStackWithRoomTakesTheUnit() {
		Bag player = Bag.of(40, coal(64), coal(63), coal(1));
		Bag backpack = Bag.of(15, coal(5), coal(5));
		tick(ResupplyRule.READY, player, Mode.RESUPPLY, backpack);
		player.holds(coal(64), coal(64), coal(2));
		backpack.holds(coal(4), coal(4));
	}

	@Test
	void theLastUnitEmptiesTheSlot() {
		Bag player = Bag.of(40, coal(1));
		Bag backpack = Bag.of(15, null, coal(1));
		tick(ResupplyRule.READY, player, Mode.RESUPPLY, backpack);
		player.holds(coal(2));
		backpack.holds();
	}

	@Test
	void aStackThePlayerDoesNotHaveIsNeverCreated() {
		Bag player = Bag.of(40, dirt(1), coal(64));
		Bag backpack = Bag.of(15, coal(5), iron(5));
		tick(ResupplyRule.READY, player, Mode.RESUPPLY, backpack);
		player.holds(dirt(1), coal(64));
		backpack.holds(coal(5), iron(5));
	}

	@ParameterizedTest
	@EnumSource(value = Mode.class, names = {"NORMAL", "LOCKED", "RECEIVE"})
	void onlyTheResupplyModeGivesAndLeavingItRestartsTheCounter(Mode mode) {
		Bag player = Bag.of(40, coal(1));
		Bag backpack = Bag.of(15, coal(5));
		assertEquals(ResupplyRule.START, tick(ResupplyRule.READY, player, mode, backpack));
		player.holds(coal(1));
		backpack.holds(coal(5));
	}

	@Test
	void resupplyNeverCreatesNorLosesAnItem() {
		Random random = new Random(29);
		for (int round = 0; round < 500; round++) {
			tick(ResupplyRule.READY, BackpackRuleTest.random(random, 40), Mode.RESUPPLY,
					BackpackRuleTest.random(random, random.nextBoolean() ? 15 : 45));
		}
	}
}
