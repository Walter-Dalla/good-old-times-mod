package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ee2.TransmutationGeometry.Position;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid;

class TransmutationGeometryTest {
	private static final int SLOT_SIDE = 16;

	/** The x and y of each slot, in the order {@code ContainerTransmutation.java:26-51} adds them. */
	private static final int[][] ORIGINAL = {
			{43, 29}, {34, 47}, {52, 47}, {16, 56}, {70, 56}, {34, 65}, {52, 65}, {43, 83},
			{158, 56}, {107, 103},
			{158, 15}, {140, 19}, {176, 19}, {123, 36}, {158, 37}, {193, 36}, {116, 56}, {139, 56},
			{177, 56}, {199, 56}, {123, 76}, {158, 75}, {193, 76}, {140, 93}, {176, 93}, {158, 97}};

	@Test
	void slotsAreWhereTheOriginalHasThem() {
		assertEquals(TransmutationGrid.SLOTS, TransmutationGeometry.SLOTS.size());
		for (int slot = 0; slot < ORIGINAL.length; slot++) {
			assertEquals(new Position(ORIGINAL[slot][0], ORIGINAL[slot][1]), TransmutationGeometry.SLOTS.get(slot), "slot " + slot);
		}
	}

	/** Lines 53 to 61 of the same class, and the size in {@code GuiTransmutation.java:15-16}. */
	@Test
	void theInventoryAndTheScreenAreTheOriginals() {
		assertEquals(List.of(228, 202), List.of(TransmutationGeometry.WIDTH, TransmutationGeometry.HEIGHT));
		assertEquals(List.of(35, 123, 181, 18), List.of(TransmutationGeometry.INVENTORY_X, TransmutationGeometry.INVENTORY_Y,
				TransmutationGeometry.HOTBAR_Y, TransmutationGeometry.SLOT_STEP));
	}

	/** {@code GuiTransmutation.java:25-35}. */
	@Test
	void theLabelsAreWhereTheOriginalWritesThem() {
		assertEquals(new Position(28, 6), TransmutationGeometry.TITLE);
		assertEquals(new Position(110, 6), TransmutationGeometry.LOCK);
		assertEquals(new Position(6, 106), TransmutationGeometry.ENERGY);
		assertEquals(new Position(98, 36), TransmutationGeometry.learned(0, 8));
	}

	/** {@code GuiTransmutation.java:36-44}: the last of the eight is 2 pixels further right than its step. */
	@Test
	void theLearnedWordGoesDownwards() {
		assertEquals(List.of(new Position(98, 36), new Position(99, 44), new Position(100, 52), new Position(101, 60),
				new Position(102, 68), new Position(103, 76), new Position(104, 84), new Position(107, 92)), learned(8));
		assertEquals(List.of(new Position(98, 36), new Position(99, 44), new Position(100, 52), new Position(101, 60),
				new Position(104, 68)), learned(5));
	}

	private static List<Position> learned(int length) {
		return IntStream.range(0, length).mapToObj(index -> TransmutationGeometry.learned(index, length)).toList();
	}

	@Test
	void noTwoSlotsOverlapAndAllAreOnTheScreen() {
		List<Position> all = new ArrayList<>(TransmutationGeometry.SLOTS);
		for (int column = 0; column < 9; column++) {
			int x = TransmutationGeometry.INVENTORY_X + column * TransmutationGeometry.SLOT_STEP;
			for (int row = 0; row < 3; row++) {
				all.add(new Position(x, TransmutationGeometry.INVENTORY_Y + row * TransmutationGeometry.SLOT_STEP));
			}
			all.add(new Position(x, TransmutationGeometry.HOTBAR_Y));
		}
		for (int one = 0; one < all.size(); one++) {
			Position a = all.get(one);
			assertTrue(a.x() >= 0 && a.y() >= 0 && a.x() + SLOT_SIDE <= TransmutationGeometry.WIDTH && a.y() + SLOT_SIDE <= TransmutationGeometry.HEIGHT, a + " is off the screen");
			for (Position b : all.subList(one + 1, all.size())) {
				assertFalse(Math.abs(a.x() - b.x()) < SLOT_SIDE && Math.abs(a.y() - b.y()) < SLOT_SIDE, a + " overlaps " + b);
			}
		}
	}
}
