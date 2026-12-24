package com.goodoldtimes.forestry.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.forestry.storage.InfuserRule.Infusion;

/** The infuser, with no game: what each ingredient gives, what is used up and when it does not work. */
class InfuserRuleTest {
	private static final String MEAD = "good-old-times:short_mead";
	private static final String CURATIVE = "good-old-times:curative_mead";
	private static final String POLLEN = "good-old-times:pollen";
	private static final String CRYSTALLINE = "good-old-times:crystalline_pollen";

	@Test
	void eachPollenGivesItsStrength() {
		assertEquals(new Infusion(100, List.of(2)), InfuserRule.infuse(List.of(MEAD, "", POLLEN, "", "", "")));
		assertEquals(new Infusion(50, List.of(5)), InfuserRule.infuse(List.of(MEAD, "", "", "", "", CRYSTALLINE)));
	}

	@Test
	void bothAddUpAndOneOfEachIsUsed() {
		assertEquals(new Infusion(150, List.of(3, 4)), InfuserRule.infuse(List.of(MEAD, "", "", CRYSTALLINE, POLLEN, "")));
	}

	@Test
	void aSecondSlotOfTheSamePollenIsNotUsed() {
		assertEquals(new Infusion(50, List.of(2)), InfuserRule.infuse(List.of(MEAD, "", CRYSTALLINE, CRYSTALLINE, "", CRYSTALLINE)));
	}

	@Test
	void otherItemsAreLeftAlone() {
		assertEquals(new Infusion(100, List.of(3)), InfuserRule.infuse(List.of(MEAD, "", "minecraft:sugar", POLLEN, "", "")));
		assertNull(InfuserRule.infuse(List.of(MEAD, "", "minecraft:sugar", "", "", "")));
		assertNull(InfuserRule.infuse(List.of(MEAD, "", "", "", "", "")));
	}

	@Test
	void anOccupiedResultStopsIt() {
		assertNull(InfuserRule.infuse(List.of(MEAD, CURATIVE, POLLEN, "", "", "")));
		assertNull(InfuserRule.infuse(List.of(MEAD, MEAD, POLLEN, "", "", "")));
	}

	@Test
	void onlyShortMeadIsInfused() {
		assertNull(InfuserRule.infuse(List.of("", "", POLLEN, "", "", "")));
		assertNull(InfuserRule.infuse(List.of(CURATIVE, "", POLLEN, "", "", "")));
		assertNull(InfuserRule.infuse(List.of("minecraft:potion", "", POLLEN, "", "", "")));
	}

	@Test
	void theStrengthIsTheChance() {
		assertTrue(InfuserRule.cures(50, 0.0F));
		assertTrue(InfuserRule.cures(50, 0.499F));
		assertFalse(InfuserRule.cures(50, 0.5F));
		assertTrue(InfuserRule.cures(100, Math.nextDown(1.0F)));
		assertTrue(InfuserRule.cures(150, Math.nextDown(1.0F)));
		assertFalse(InfuserRule.cures(0, 0.0F));
	}
}
