package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ee2.CovalenceRepairRecipe.Row;
import com.goodoldtimes.ee2.CovalenceRepairRecipe.Table;

/** What covalence dust repairs: the shipped table and the match on it, by ids alone. */
class CovalenceRepairTableTest {
	private static final String LOW = "good-old-times:low_covalence_dust";
	private static final String MEDIUM = "good-old-times:medium_covalence_dust";
	private static final String HIGH = "good-old-times:high_covalence_dust";
	private static final String PICKAXE = "minecraft:diamond_pickaxe";

	@Test
	void theTableHasThe49VanillaItemsOfTheOriginal() {
		assertEquals(49, Table.rows().keySet().stream().filter(id -> id.startsWith("minecraft:")).count());
	}

	@Test
	void theTableHasTheItemsOfTheAddons() {
		// 14 of IndustrialCraft 2 and 23 of RedPower 2.
		assertEquals(37, Table.rows().keySet().stream().filter(id -> id.startsWith("good-old-times:")).count());
		assertEquals(new Row(MEDIUM, 8), Table.rows().get("good-old-times:composite_vest"));
		assertEquals(new Row(HIGH, 3), Table.rows().get("good-old-times:diamond_sickle"));
	}

	@Test
	void rowsOfEachGrade() {
		assertEquals(new Row(HIGH, 3), Table.rows().get(PICKAXE));
		assertEquals(new Row(LOW, 4), Table.rows().get("minecraft:leather_boots"));
		assertEquals(new Row(MEDIUM, 1), Table.rows().get("minecraft:shears"));
	}

	@Test
	void everyRowIsRepairedByItsExactDusts() {
		Table.rows().forEach((item, row) ->
				assertEquals(item, Table.repaired(Map.of(item, 1, row.dust(), row.count()))));
	}

	@Test
	void anyOtherGridIsNoRepair() {
		for (Map<String, Integer> cells : List.of(
				Map.of(PICKAXE, 1, HIGH, 4),
				Map.of(PICKAXE, 1, HIGH, 2),
				Map.of(PICKAXE, 2, HIGH, 3),
				Map.of(PICKAXE, 1, "minecraft:diamond_axe", 1, HIGH, 3),
				Map.of(PICKAXE, 1, MEDIUM, 3),
				Map.of(PICKAXE, 1, HIGH, 3, MEDIUM, 1),
				Map.of(PICKAXE, 1),
				Map.of(HIGH, 3),
				Map.of("minecraft:stick", 1, HIGH, 3),
				Map.<String, Integer>of())) {
			assertNull(Table.repaired(cells), cells.toString());
		}
	}
}
