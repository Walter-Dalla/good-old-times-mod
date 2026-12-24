package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** The value lookup, over documents written here and over the shipped table. */
class EmcTableTest {
	private static EmcTable parse(String json) {
		return EmcTable.parse(new StringReader(json));
	}

	/** Expected numbers stepped in jshell from the original's statement, float arithmetic included. */
	@ParameterizedTest
	@CsvSource({
			"24584, 0, 1561, 24584",
			"24584, 1, 1561, 24568",
			"24584, 1560, 1561, 15",
			"776, 100, 250, 465",
			"24576, 1001, 1001, 0",
			"64, 5, 0, 64"
	})
	void wornItemIsWorthWhatIsLeftOfIt(int base, int damage, int maxDamage, int expected) {
		assertEquals(expected, EmcTable.worn(base, damage, maxDamage));
	}

	/** Klein Star Ein, then the Omega half full; a star over its capacity counts as full. */
	@ParameterizedTest
	@CsvSource({
			"24576, 0, 50000, 24576",
			"24576, 49, 50000, 0",
			"24576, 50, 50000, 24",
			"24576, 50000, 50000, 24551",
			"24576, 50001, 50000, 24551",
			"25165824, 25600000, 51200000, 12570342"
	})
	void kleinStarIsWorthItsCharge(int base, long points, long capacity, int expected) {
		assertEquals(expected, EmcTable.klein(base, points, capacity));
	}

	@Test
	void readsWhatTheDocumentSays() {
		EmcTable table = parse("""
				{
				  "a:late": {"emc": 7, "order": [300, 0], "listed": true},
				  "a:second": {"emc": 9, "order": [5, 1], "listed": true},
				  "a:hidden": {"emc": 3, "order": [5, 2], "listed": false},
				  "a:first": {"emc": 9, "order": [5, 0], "listed": true}
				}""");
		assertEquals(7, table.base("a:late"));
		assertEquals(3, table.base("a:hidden"));
		assertEquals(0, table.base("a:unknown"));
		assertEquals(List.of(
				new EmcTable.Entry("a:first", 9, 5, 0, true),
				new EmcTable.Entry("a:second", 9, 5, 1, true),
				new EmcTable.Entry("a:late", 7, 300, 0, true)), table.listed());
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"{\"emc\": \"8\", \"order\": [1, 0], \"listed\": true}",
			"{\"emc\": 8.5, \"order\": [1, 0], \"listed\": true}",
			"{\"emc\": 0, \"order\": [1, 0], \"listed\": true}",
			"{\"emc\": -8, \"order\": [1, 0], \"listed\": true}",
			"{\"emc\": 3000000000, \"order\": [1, 0], \"listed\": true}",
			"{\"order\": [1, 0], \"listed\": true}",
			"{\"emc\": 8, \"listed\": true}",
			"{\"emc\": 8, \"order\": [1, 0]}",
			"{\"emc\": 8, \"order\": [1], \"listed\": true}",
			"{\"emc\": 8, \"order\": [1, 0, 0], \"listed\": true}",
			"{\"emc\": 8, \"order\": [1, 0], \"listed\": \"true\"}",
			"{\"emc\": 8, \"emc\": 9, \"order\": [1, 0], \"listed\": true}",
			"{\"emc\": 8, \"order\": [1, 0], \"listed\": true, \"extra\": 1}",
			"8"
	})
	void brokenEntryIsRefusedByName(String entry) {
		IllegalStateException error = assertThrows(IllegalStateException.class, () -> parse("{\"a:broken\": " + entry + "}"));
		assertTrue(error.getMessage().contains("a:broken"), error.getMessage());
	}

	@Test
	void repeatedIdIsRefusedByName() {
		String entry = "{\"emc\": 8, \"order\": [1, 0], \"listed\": true}";
		IllegalStateException error = assertThrows(IllegalStateException.class,
				() -> parse("{\"a:twice\": " + entry + ", \"a:twice\": " + entry + "}"));
		assertTrue(error.getMessage().contains("a:twice"), error.getMessage());
	}

	@Test
	void shippedTableIsInTheOrderOfTheOriginalsScan() {
		EmcTable table = EmcTable.get();
		List<EmcTable.Entry> listed = table.listed();
		List<EmcTable.Entry> sorted = new ArrayList<>(listed);
		sorted.sort(Comparator.comparingInt(EmcTable.Entry::legacyId).thenComparingInt(EmcTable.Entry::legacyMeta));
		assertEquals(sorted, listed);
		assertTrue(listed.stream().allMatch(EmcTable.Entry::listed));
		assertEquals("minecraft:oak_planks", listed.stream().filter(entry -> entry.emc() == 8).findFirst().orElseThrow().id());

		assertEquals(256, table.base("minecraft:iron_ingot"));
		assertEquals(16384, table.base("good-old-times:tungsten_ore"));
		assertFalse(listed.stream().anyMatch(entry -> entry.id().equals("good-old-times:tungsten_ore")));
		assertEquals(0, table.base("minecraft:emerald"));
	}
}
