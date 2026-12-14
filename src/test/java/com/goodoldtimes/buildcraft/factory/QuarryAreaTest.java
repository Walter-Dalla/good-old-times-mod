package com.goodoldtimes.buildcraft.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.builders.Box;
import com.goodoldtimes.buildcraft.factory.QuarryArea.Cell;
import com.goodoldtimes.buildcraft.factory.QuarryArea.Chunk;
import com.goodoldtimes.buildcraft.factory.QuarryArea.Looking;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The quarry's box, its frame and the chunks it touches. */
class QuarryAreaTest {
	@Test
	void defaultBoxLookingPositiveX() {
		assertEquals(new QuarryArea(101, 64, 195, 111, 68, 205), QuarryArea.defaultBox(100, 64, 200, Looking.POSITIVE_X));
	}

	@Test
	void defaultBoxLookingNegativeX() {
		assertEquals(new QuarryArea(89, 64, 195, 99, 68, 205), QuarryArea.defaultBox(100, 64, 200, Looking.NEGATIVE_X));
	}

	@Test
	void defaultBoxLookingPositiveZ() {
		assertEquals(new QuarryArea(95, 64, 201, 105, 68, 211), QuarryArea.defaultBox(100, 64, 200, Looking.POSITIVE_Z));
	}

	@Test
	void defaultBoxLookingNegativeZ() {
		assertEquals(new QuarryArea(95, 64, 189, 105, 68, 199), QuarryArea.defaultBox(100, 64, 200, Looking.NEGATIVE_Z));
	}

	@Test
	void lookingFollowsTheStep() {
		assertEquals(Looking.POSITIVE_X, Looking.of(1, 0));
		assertEquals(Looking.NEGATIVE_X, Looking.of(-1, 0));
		assertEquals(Looking.POSITIVE_Z, Looking.of(0, 1));
		assertEquals(Looking.NEGATIVE_Z, Looking.of(0, -1));
	}

	@Test
	void theDefaultBoxNeverHoldsTheQuarry() {
		for (Looking looking : Looking.values()) {
			assertFalse(QuarryArea.defaultBox(0, 0, 0, looking).contains(0, 0, 0), looking.name());
		}
	}

	@Test
	void theDefaultFrameHas92CellsOf605AndLeaves81Columns() {
		QuarryArea box = QuarryArea.defaultBox(0, 70, 0, Looking.POSITIVE_X);
		assertEquals(605, box.sizeX() * box.sizeY() * box.sizeZ());
		List<Cell> frame = box.frameCells();
		assertEquals(92, frame.size());
		assertEquals(92, new HashSet<>(frame).size());
		assertEquals(81, box.digSizeX() * box.digSizeZ());
		for (Cell cell : frame) {
			assertTrue(box.isFrame(cell.x(), cell.y(), cell.z()));
		}
	}

	@Test
	void frameCellsGoBottomLayerUpThenXThenZ() {
		QuarryArea box = new QuarryArea(0, 0, 0, 2, 4, 2);
		List<Cell> frame = box.frameCells();
		assertEquals(new Cell(0, 0, 0), frame.get(0));
		assertEquals(new Cell(0, 0, 1), frame.get(1));
		assertEquals(new Cell(0, 0, 2), frame.get(2));
		assertEquals(new Cell(1, 0, 0), frame.get(3));
		assertEquals(new Cell(1, 0, 2), frame.get(4));
		assertEquals(new Cell(0, 1, 0), frame.get(8));
		assertEquals(new Cell(2, 4, 2), frame.get(frame.size() - 1));
	}

	@Test
	void pillarsStandOnlyAtTheCornersAndTheMiddleIsFree() {
		QuarryArea box = new QuarryArea(0, 0, 0, 10, 4, 10);
		assertTrue(box.isFrame(0, 2, 0));
		assertTrue(box.isFrame(10, 2, 10));
		assertFalse(box.isFrame(5, 2, 0));
		assertTrue(box.isFrame(5, 0, 0));
		assertTrue(box.isFrame(5, 4, 10));
		assertFalse(box.isFrame(5, 0, 5));
		assertFalse(box.isFrame(11, 0, 0));
	}

	@Test
	void aBoxInsideOneChunkHoldingTheQuarry() {
		QuarryArea box = new QuarryArea(1, 64, 1, 11, 68, 11);
		assertEquals(List.of(new Chunk(0, 0)), box.chunks(0, 6));
	}

	@Test
	void aBoxAcrossFourChunks() {
		QuarryArea box = new QuarryArea(10, 64, 10, 20, 68, 20);
		assertEquals(List.of(new Chunk(0, 0), new Chunk(0, 1), new Chunk(1, 0), new Chunk(1, 1)), box.chunks(15, 15));
	}

	@Test
	void theQuarryInAFifthChunk() {
		QuarryArea box = QuarryArea.defaultBox(31, 64, 20, Looking.POSITIVE_X);
		// box x 32..42, z 15..25: chunks x 2, z 0..1; the quarry at x 31 is in chunk x 1
		assertEquals(List.of(new Chunk(2, 0), new Chunk(2, 1), new Chunk(1, 1)), box.chunks(31, 20));
		QuarryArea four = new QuarryArea(10, 64, 10, 20, 68, 20);
		List<Chunk> chunks = four.chunks(40, 10);
		assertEquals(5, chunks.size());
		assertEquals(new Chunk(2, 0), chunks.get(4));
	}

	@Test
	void fromMarksKeepsTheMarkedBoxWhereItStands() {
		Box marks = new Box(0, 64, 0, 20, 70, 15);
		for (Looking looking : Looking.values()) {
			assertEquals(new QuarryArea(0, 64, 0, 20, 70, 15), QuarryArea.fromMarks(marks, 50, 64, 50, looking),
					looking.name());
		}
	}

	@Test
	void fromMarksRaisesALowBoxToFiveHigh() {
		assertEquals(new QuarryArea(0, 64, 0, 10, 68, 7), QuarryArea.fromMarks(new Box(0, 64, 0, 10, 64, 7), 5, 64, -1,
				Looking.POSITIVE_Z));
		assertEquals(new QuarryArea(0, 60, 0, 10, 64, 7), QuarryArea.fromMarks(new Box(0, 60, 0, 10, 63, 7), 5, 64, -1,
				Looking.POSITIVE_Z));
		assertEquals(5, QuarryArea.fromMarks(new Box(0, 60, 0, 10, 64, 7), 5, 64, -1, Looking.POSITIVE_Z).sizeY());
	}

	@Test
	void fromMarksTooNarrowOrTooShallowGivesTheDefaultBox() {
		QuarryArea fallback = QuarryArea.defaultBox(100, 64, 200, Looking.NEGATIVE_X);
		assertEquals(fallback, QuarryArea.fromMarks(new Box(0, 64, 0, 1, 64, 10), 100, 64, 200, Looking.NEGATIVE_X));
		assertEquals(fallback, QuarryArea.fromMarks(new Box(0, 64, 0, 10, 64, 1), 100, 64, 200, Looking.NEGATIVE_X));
		assertEquals(fallback, QuarryArea.fromMarks(Box.of(3, 64, 3), 100, 64, 200, Looking.NEGATIVE_X));
		assertEquals(fallback, QuarryArea.fromMarks(null, 100, 64, 200, Looking.NEGATIVE_X));
	}

	@Test
	void fromMarksThreeByThreeIsEnough() {
		assertEquals(new QuarryArea(0, 64, 0, 2, 68, 2), QuarryArea.fromMarks(new Box(0, 64, 0, 2, 64, 2), 9, 64, 9,
				Looking.POSITIVE_X));
	}

	@Test
	void negativeCoordinates() {
		QuarryArea box = QuarryArea.defaultBox(-1, -30, -1, Looking.NEGATIVE_X);
		assertEquals(new QuarryArea(-12, -30, -6, -2, -26, 4), box);
		assertEquals(List.of(new Chunk(-1, -1), new Chunk(-1, 0)), box.chunks(-1, -1));
		QuarryArea across = new QuarryArea(-17, 0, -17, -16, 4, -16);
		assertEquals(List.of(new Chunk(-2, -2), new Chunk(-2, -1), new Chunk(-1, -2), new Chunk(-1, -1)),
				across.chunks(-16, -16));
	}
}
