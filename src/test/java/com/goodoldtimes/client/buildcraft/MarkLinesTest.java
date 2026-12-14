package com.goodoldtimes.client.buildcraft;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import com.goodoldtimes.buildcraft.factory.QuarryArea.Cell;
import org.junit.jupiter.api.Test;

/** The lines the land mark and path mark renderers draw, against the 1.2.5 mark lasers. */
class MarkLinesTest {
	private static final double EPSILON = 1e-9;

	@Test
	void aSignalLineRuns63BlocksEachWayThroughTheMarksCentre() {
		List<double[]> x = MarkRenderer.signalLines(10, 64, -5, new boolean[] {true, false, false});
		assertEquals(1, x.size());
		assertArrayEquals(new double[] {-52.5, 64.45, -4.55, 73.5, 64.55, -4.45}, x.get(0), EPSILON);
		List<double[]> y = MarkRenderer.signalLines(10, 64, -5, new boolean[] {false, true, false});
		assertArrayEquals(new double[] {10.45, 1.5, -4.55, 10.55, 127.5, -4.45}, y.get(0), EPSILON);
		List<double[]> z = MarkRenderer.signalLines(10, 64, -5, new boolean[] {false, false, true});
		assertArrayEquals(new double[] {10.45, 64.45, -67.5, 10.55, 64.55, 58.5}, z.get(0), EPSILON);
	}

	@Test
	void aMarkShowsOneSignalLinePerFlaggedAxis() {
		assertEquals(0, MarkRenderer.signalLines(0, 0, 0, new boolean[3]).size());
		assertEquals(3, MarkRenderer.signalLines(0, 0, 0, new boolean[] {true, true, true}).size());
	}

	@Test
	void aPathLineIsDrawnOnlyByTheLowerMarkOfThePair() {
		Cell low = new Cell(0, 64, 0);
		Cell high = new Cell(5, 60, 0);
		assertEquals(List.of(high), PathMarkRenderer.drawnTargets(low, high, null));
		assertEquals(List.of(), PathMarkRenderer.drawnTargets(high, low, null));
		// Same x: y decides, then z.
		assertEquals(List.of(new Cell(0, 65, 0)), PathMarkRenderer.drawnTargets(low, null, new Cell(0, 65, 0)));
		assertEquals(List.of(), PathMarkRenderer.drawnTargets(low, new Cell(0, 64, -1), null));
		assertEquals(List.of(new Cell(0, 64, 1)), PathMarkRenderer.drawnTargets(low, new Cell(0, 64, 1), null));
	}

	@Test
	void aMarkWithoutLinksDrawsNothingAndBothLinksCanBeDrawn() {
		Cell self = new Cell(0, 0, 0);
		assertEquals(List.of(), PathMarkRenderer.drawnTargets(self, null, null));
		assertEquals(List.of(new Cell(1, 0, 0), new Cell(0, 2, 0)),
				PathMarkRenderer.drawnTargets(self, new Cell(1, 0, 0), new Cell(0, 2, 0)));
	}
}
