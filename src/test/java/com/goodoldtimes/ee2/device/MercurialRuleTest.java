package com.goodoldtimes.ee2.device;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalLong;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ee2.area.Shape.Cell;
import com.goodoldtimes.ee2.area.Shape.Face;

/** Expected cells and prices read off ItemMercurialEye.java:17-63, 181-231 and 412-418. */
class MercurialRuleTest {
	private static final Cell CLICKED = new Cell(10, 20, 30);

	@Test
	void onlyCreationStartsOutsideTheFace() {
		for (Face face : Face.values()) {
			for (int mode : new int[] {MercurialRule.EXTEND, MercurialRule.TRANSMUTE, MercurialRule.PILLAR}) {
				assertEquals(CLICKED, MercurialRule.origin(CLICKED, face, false, mode));
			}
		}
		assertEquals(new Cell(10, 21, 30), MercurialRule.origin(CLICKED, Face.UP, false, MercurialRule.CREATE));
		assertEquals(new Cell(9, 20, 30), MercurialRule.origin(CLICKED, Face.WEST, false, MercurialRule.CREATE));
	}

	@Test
	void aLayerOfSnowGivesItsPlace() {
		Cell[] expected = {CLICKED, new Cell(10, 19, 30), new Cell(10, 21, 31), new Cell(10, 21, 29), new Cell(11, 21, 30), new Cell(9, 21, 30)};
		for (int face = 0; face < expected.length; face++) {
			assertEquals(expected[face], MercurialRule.origin(CLICKED, Face.values()[face], true, MercurialRule.EXTEND), "face " + face);
		}
		assertEquals(CLICKED, MercurialRule.origin(CLICKED, Face.UP, true, MercurialRule.CREATE));
	}

	@Test
	void aBlockIsPaidWholeOrNotPlaced() {
		assertEquals(OptionalLong.of(0), MercurialRule.place(64, 64));
		assertEquals(OptionalLong.empty(), MercurialRule.place(63, 64));
		assertEquals(OptionalLong.empty(), MercurialRule.place(64, 0));
	}

	@Test
	void aChangePaysOrGivesTheDifference() {
		assertEquals(OptionalLong.of(0), MercurialRule.transmute(63, 50_000, 1, 64));
		assertEquals(OptionalLong.empty(), MercurialRule.transmute(62, 50_000, 1, 64));
		assertEquals(OptionalLong.of(50_000), MercurialRule.transmute(49_937, 50_000, 64, 1));
		assertEquals(OptionalLong.empty(), MercurialRule.transmute(49_938, 50_000, 64, 1));
		assertEquals(OptionalLong.of(5), MercurialRule.transmute(5, 50_000, 64, 64));
		assertEquals(OptionalLong.empty(), MercurialRule.transmute(5, 50_000, 0, 1));
	}

	@Test
	void aColumnGoesThroughItsFirstFiveLayers() {
		assertTrue(MercurialRule.goesThrough(4));
		assertFalse(MercurialRule.goesThrough(5));
	}

	@Test
	void anItemThatPlacesABlockIsNotTheBlock() {
		assertTrue(MercurialRule.isTheBlock("minecraft:torch", "minecraft:torch"));
		assertFalse(MercurialRule.isTheBlock("minecraft:redstone", "minecraft:redstone_wire"));
		assertFalse(MercurialRule.isTheBlock("minecraft:iron_door", "minecraft:iron_door"));
		assertFalse(MercurialRule.isTheBlock("minecraft:sugar_cane", "minecraft:sugar_cane"));
		assertFalse(MercurialRule.isTheBlock("minecraft:red_bed", "minecraft:red_bed"));
	}
}
