package com.goodoldtimes.client.logisticspipes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.IntStream;

import com.goodoldtimes.client.logisticspipes.StatsGeometry.Column;
import com.goodoldtimes.client.logisticspipes.StatsGeometry.Point;
import com.goodoldtimes.client.logisticspipes.StatsGeometry.Scale;
import org.junit.jupiter.api.Test;

/** The graph of the history screen; the expected pixels were stepped from the original's rule. */
class StatsGeometryTest {
	private static List<Point> points(Integer... counts) {
		return StatsGeometry.points(List.of(counts), 190, 160);
	}

	@Test
	void noSampleIsNoPoint() {
		assertEquals(List.of(), points());
	}

	@Test
	void oneSampleIsOnePoint() {
		assertEquals(List.of(new Point(0, 80)), points(8));
	}

	@Test
	void twentySamplesSpanTheWidth() {
		List<Point> points = StatsGeometry.points(IntStream.range(0, 20).boxed().toList(), 190, 160);
		assertEquals(20, points.size());
		for (int i = 0; i < 20; i++) {
			assertEquals(i * 10, points.get(i).x());
		}
	}

	@Test
	void fewSamplesKeepTheStepAndLeaveTheRightEmpty() {
		assertEquals(List.of(new Point(0, 160), new Point(10, 0), new Point(20, 137), new Point(30, 69)), points(3, 10, 4, 7));
	}

	@Test
	void highestTouchesTheTopAndLowestTheBottom() {
		assertEquals(List.of(new Point(0, 160), new Point(10, 0), new Point(20, 60)), points(0, 64, 40));
		assertEquals(List.of(new Point(0, 160), new Point(10, 0)), points(0, 1));
		assertEquals(List.of(new Point(0, 0), new Point(10, 160)), points(Integer.MAX_VALUE, 0));
	}

	@Test
	void equalSamplesAreFlatInTheMiddle() {
		assertEquals(List.of(new Point(0, 80), new Point(10, 80), new Point(20, 80)), points(5, 5, 5));
	}

	@Test
	void scaleHasTheTruncatedMiddle() {
		assertEquals(new Scale(10, 6, 3), StatsGeometry.scale(List.of(3, 10, 4, 7)));
		assertEquals(new Scale(Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE),
				StatsGeometry.scale(List.of(Integer.MAX_VALUE, Integer.MAX_VALUE)));
	}

	@Test
	void shallowLineIsFlatWithAStepAtItsEnd() {
		List<Column> line = StatsGeometry.line(new Point(0, 80), new Point(10, 85));
		assertEquals(11, line.size());
		for (int i = 0; i < 10; i++) {
			assertEquals(new Column(i, 80, 81), line.get(i));
		}
		assertEquals(new Column(10, 80, 86), line.get(10));
	}

	@Test
	void steepLineHasNoGap() {
		List<Column> line = StatsGeometry.line(new Point(0, 100), new Point(10, 80));
		assertEquals(new Column(0, 100, 101), line.get(0));
		assertEquals(new Column(1, 98, 101), line.get(1));
		assertEquals(new Column(9, 82, 85), line.get(9));
		assertEquals(new Column(10, 80, 83), line.get(10));
	}

	@Test
	void textAtTheRightStaysInThePanel() {
		assertEquals(223, StatsGeometry.nowX(18));
		assertTrue(StatsGeometry.nowX(30) + 30 < StatsGeometry.WIDTH - 3);
	}
}
