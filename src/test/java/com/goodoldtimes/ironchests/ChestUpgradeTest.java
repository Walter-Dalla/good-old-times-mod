package com.goodoldtimes.ironchests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import com.goodoldtimes.ironchests.ChestUpgrade.Source;

class ChestUpgradeTest {
	/** Source column: a variant name, or COPPER for the game's copper chest. */
	private static Source source(String name) {
		return "COPPER".equals(name) ? Source.VANILLA_COPPER : Source.of(ChestVariant.valueOf(name));
	}

	private static List<Source> allSources() {
		List<Source> sources = new ArrayList<>();
		sources.add(Source.VANILLA_COPPER);
		for (ChestVariant variant : ChestVariant.values()) {
			sources.add(Source.of(variant));
		}
		return sources;
	}

	@ParameterizedTest
	@CsvSource({
			"IRON_TO_GOLD, iron_to_gold_chest_upgrade, IRON, GOLD",
			"GOLD_TO_DIAMOND, gold_to_diamond_chest_upgrade, GOLD, DIAMOND",
			"COPPER_TO_SILVER, copper_to_silver_chest_upgrade, COPPER, SILVER",
			"SILVER_TO_GOLD, silver_to_gold_chest_upgrade, SILVER, GOLD",
			"COPPER_TO_IRON, copper_to_iron_chest_upgrade, COPPER, IRON",
			"DIAMOND_TO_CRYSTAL, diamond_to_crystal_chest_upgrade, DIAMOND, CRYSTAL"
	})
	void tableRow(ChestUpgrade upgrade, String id, String from, ChestVariant to) {
		assertEquals(id, upgrade.id());
		assertEquals(source(from), upgrade.source());
		assertEquals("COPPER".equals(from), upgrade.fromVanillaCopper());
		assertEquals(to, upgrade.target());
	}

	@Test
	void sixUpgrades() {
		assertEquals(6, ChestUpgrade.values().length);
	}

	@ParameterizedTest
	@EnumSource(ChestUpgrade.class)
	void canUpgradeOnlyItsOwnSource(ChestUpgrade upgrade) {
		for (Source candidate : allSources()) {
			assertEquals(candidate.equals(upgrade.source()), upgrade.canUpgrade(candidate), upgrade + " on " + candidate);
		}
		for (ChestVariant variant : ChestVariant.values()) {
			assertEquals(Source.of(variant).equals(upgrade.source()), upgrade.canUpgrade(variant), upgrade + " on " + variant);
		}
		assertFalse(upgrade.canUpgrade((ChestVariant) null));
	}

	@ParameterizedTest
	@EnumSource(ChestUpgrade.class)
	void neverLeadsToFewerSlots(ChestUpgrade upgrade) {
		assertTrue(upgrade.target().slots() >= upgrade.source().slots(), upgrade.toString());
	}

	@Test
	void vanillaCopperHas27Slots() {
		assertEquals(27, Source.VANILLA_COPPER.slots());
	}
}
