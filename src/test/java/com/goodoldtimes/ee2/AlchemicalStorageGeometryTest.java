package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ee2.AlchemicalStorageGeometry.Part;

/** Positions of ContainerAlchChest.java:20-34 and rectangles of GuiAlchChest.java:16-31. */
class AlchemicalStorageGeometryTest {
	/** Side of what a slot shows. */
	private static final int SLOT = 16;

	private record Point(int x, int y) {
	}

	@Test
	void theStorageHasThirteenColumnsAndEightRows() {
		assertEquals(104, AlchemicalStorageGeometry.SLOTS);
		assertEquals(new Point(12, 5), storage(0));
		assertEquals(new Point(228, 5), storage(12));
		assertEquals(new Point(12, 23), storage(13));
		assertEquals(new Point(228, 131), storage(103));
	}

	@Test
	void thePlayerInventoryAndTheHotbarAreBelow() {
		assertEquals(new Point(48, 152), new Point(AlchemicalStorageGeometry.playerX(0), AlchemicalStorageGeometry.playerY(0)));
		assertEquals(new Point(192, 188), new Point(AlchemicalStorageGeometry.playerX(8), AlchemicalStorageGeometry.playerY(2)));
		assertEquals(210, AlchemicalStorageGeometry.hotbarY());
	}

	@Test
	void noSlotOverlapsAnotherOrLeavesTheScreen() {
		List<Point> slots = new ArrayList<>();
		for (int i = 0; i < AlchemicalStorageGeometry.SLOTS; i++) {
			slots.add(storage(i));
		}
		for (int column = 0; column < AlchemicalStorageGeometry.PLAYER_COLUMNS; column++) {
			for (int row = 0; row < AlchemicalStorageGeometry.PLAYER_ROWS; row++) {
				slots.add(new Point(AlchemicalStorageGeometry.playerX(column), AlchemicalStorageGeometry.playerY(row)));
			}
			slots.add(new Point(AlchemicalStorageGeometry.playerX(column), AlchemicalStorageGeometry.hotbarY()));
		}
		assertEquals(140, slots.size());
		for (int a = 0; a < slots.size(); a++) {
			Point p = slots.get(a);
			assertTrue(p.x() >= 0 && p.x() + SLOT <= 255 && p.y() >= 0 && p.y() + SLOT <= 230, "outside: " + p);
			for (int b = a + 1; b < slots.size(); b++) {
				Point q = slots.get(b);
				assertTrue(Math.abs(p.x() - q.x()) >= SLOT || Math.abs(p.y() - q.y()) >= SLOT, p + " overlaps " + q);
			}
		}
	}

	@Test
	void theBackgroundIsTwoPartsThatFillTheScreen() {
		assertEquals(new Part(0, 0, 149), AlchemicalStorageGeometry.TOP);
		assertEquals(new Part(149, 149, 81), AlchemicalStorageGeometry.BOTTOM);
		assertEquals(230, AlchemicalStorageGeometry.TOP.height() + AlchemicalStorageGeometry.BOTTOM.height());
		assertEquals(255, AlchemicalStorageGeometry.SCREEN_WIDTH);
		assertEquals(230, AlchemicalStorageGeometry.SCREEN_HEIGHT);
	}

	private static Point storage(int index) {
		return new Point(AlchemicalStorageGeometry.storageX(index), AlchemicalStorageGeometry.storageY(index));
	}
}
