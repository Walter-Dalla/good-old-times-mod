package com.goodoldtimes.redpower.base;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.redpower.base.AlloyMatch.Need;
import com.goodoldtimes.redpower.base.AlloyMatch.Slot;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Matching and consuming an alloy recipe; the slots left were stepped from the original's statements. */
class AlloyMatchTest {
	private static Need<String> need(String kind, int count) {
		return new Need<>(kind, count);
	}

	private static Slot<String> slot(String kind, int count) {
		return new Slot<>(kind, count);
	}

	@SafeVarargs
	private static List<Slot<String>> slots(Slot<String>... slots) {
		return Arrays.asList(slots);
	}

	private static boolean matches(List<Need<String>> needs, List<Slot<String>> slots) {
		return AlloyMatch.matches(needs, slots, String::equals);
	}

	/** Consumes after checking the match, with a lava bucket that leaves its bucket. */
	private static List<Slot<String>> consume(List<Need<String>> needs, List<Slot<String>> slots) {
		assertTrue(matches(needs, slots));
		return AlloyMatch.consume(needs, slots, String::equals,
				kind -> kind.equals("lava_bucket") ? slot("bucket", 1) : null);
	}

	@Test
	void oneNeedSplitOverThreeSlots() {
		assertEquals(slots(null, null, null, null),
				consume(List.of(need("rail", 8)), slots(slot("rail", 3), null, slot("rail", 3), slot("rail", 2))));
	}

	@Test
	void twoNeeds() {
		assertEquals(slots(null, null, null),
				consume(List.of(need("tin", 1), need("copper", 3)),
						slots(slot("copper", 2), slot("tin", 1), slot("copper", 1))));
	}

	@Test
	void aNeedNotMet() {
		List<Need<String>> redAlloy = List.of(need("redstone", 4), need("iron", 1));
		assertFalse(matches(redAlloy, slots(slot("redstone", 3), slot("iron", 1))));
		assertFalse(matches(redAlloy, slots(slot("redstone", 4), null)));
		assertFalse(matches(redAlloy, slots(null, null)));
	}

	@Test
	void theSurplusStaysInTheLastSlotUsed() {
		assertEquals(slots(null, slot("sand", 7), slot("sand", 7)),
				consume(List.of(need("sand", 8)), slots(slot("sand", 5), slot("sand", 10), slot("sand", 7))));
	}

	@Test
	void aSlotMatchingNothingIsUntouched() {
		assertEquals(slots(slot("dirt", 64), slot("iron", 4), null, slot("gold", 2)),
				consume(List.of(need("redstone", 4), need("iron", 1)),
						slots(slot("dirt", 64), slot("iron", 5), slot("redstone", 4), slot("gold", 2))));
	}

	@Test
	void theSlotsGivenAreNotChanged() {
		List<Slot<String>> before = slots(slot("rail", 9));
		assertEquals(slots(slot("rail", 1)), consume(List.of(need("rail", 8)), before));
		assertEquals(slots(slot("rail", 9)), before);
	}

	@Test
	void anInputWithAContainerLeavesIt() {
		assertEquals(slots(slot("bucket", 1), slot("bucket", 1), slot("lava_bucket", 1)),
				consume(List.of(need("lava_bucket", 2)),
						slots(slot("lava_bucket", 1), slot("lava_bucket", 1), slot("lava_bucket", 1))));
	}

	@Test
	void aWholeStackLeavesOneContainerAndAPartialOneNone() {
		assertEquals(slots(slot("bucket", 1), slot("lava_bucket", 1)),
				consume(List.of(need("lava_bucket", 3)), slots(slot("lava_bucket", 3), slot("lava_bucket", 1))));
		assertEquals(slots(slot("lava_bucket", 1)),
				consume(List.of(need("lava_bucket", 3)), slots(slot("lava_bucket", 4))));
	}

	@Test
	void twoNeedsOfTheSameItemAreCountedApart() {
		assertEquals(slots((Slot<String>) null),
				consume(List.of(need("iron", 4), need("iron", 3)), slots(slot("iron", 5))));
	}

	@Test
	void theNeedMayBeOfAnotherTypeThanTheSlot() {
		List<Need<List<String>>> coal = List.of(new Need<>(List.of("coal", "charcoal"), 8));
		List<Slot<String>> slots = slots(slot("coal", 5), slot("charcoal", 4));
		assertTrue(AlloyMatch.matches(coal, slots, List::contains));
		assertEquals(slots(null, slot("charcoal", 1)),
				AlloyMatch.consume(coal, slots, List::contains, kind -> null));
	}

	@Test
	void theLowestIdWinsAmongTheMatching() {
		Map<String, List<Need<String>>> recipes = Map.of(
				"red_alloy_with_copper", List.of(need("redstone", 4), need("copper", 1)),
				"red_alloy", List.of(need("redstone", 4), need("iron", 1)),
				"brass", List.of(need("tin", 1), need("copper", 3)));

		assertEquals(Optional.of("red_alloy"),
				choose(recipes, slots(slot("copper", 1), slot("iron", 1), slot("redstone", 4))));
		assertEquals(Optional.of("red_alloy_with_copper"),
				choose(recipes, slots(slot("copper", 1), slot("redstone", 4))));
		assertEquals(Optional.empty(), choose(recipes, slots(slot("dirt", 1))));
	}

	private static Optional<String> choose(Map<String, List<Need<String>>> recipes, List<Slot<String>> slots) {
		return AlloyMatch.choose(recipes.entrySet(), Map.Entry::getKey, recipe -> matches(recipe.getValue(), slots))
				.map(Map.Entry::getKey);
	}
}
