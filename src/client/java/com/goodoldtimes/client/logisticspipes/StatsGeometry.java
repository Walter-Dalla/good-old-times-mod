package com.goodoldtimes.client.logisticspipes;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.goodoldtimes.logisticspipes.logic.StatsHistory;

/** Where everything is on the history screen, in pixels from the panel's upper left corner, as the 0.2.5B screen has it. */
final class StatsGeometry {
	static final int WIDTH = 250;
	static final int HEIGHT = 200;
	static final int CENTRE_X = WIDTH / 2;
	static final int TITLE_Y = 10;

	/** The graph: the samples span its width, the lowest to the highest count its height. */
	static final int GRAPH_WIDTH = 190;
	static final int GRAPH_HEIGHT = 160;
	static final int GRAPH_LEFT = CENTRE_X - GRAPH_WIDTH / 2;
	static final int GRAPH_TOP = (HEIGHT - GRAPH_HEIGHT) / 2;
	static final int GRAPH_BOTTOM = GRAPH_TOP + GRAPH_HEIGHT;

	/** The counts beside the upright axis end here. */
	static final int COUNT_RIGHT = GRAPH_LEFT - 2;
	static final int HIGHEST_Y = 12;
	static final int MIDDLE_Y = HEIGHT / 2 - 9;
	static final int LOWEST_Y = HEIGHT - 30;

	static final int TIME_Y = GRAPH_BOTTOM + 6;
	static final int START_X = GRAPH_LEFT + 2;
	private static final int NOW_X = GRAPH_LEFT + GRAPH_WIDTH + 3;
	/** Pixels left free between the text at the right and the panel's edge. */
	private static final int MARGIN = 4;

	private StatsGeometry() {
	}

	/** A place on the graph, from its upper left corner. */
	record Point(int x, int y) {
	}

	/** The pixels of one column of a line, from {@code top} down to {@code bottom}, the latter not included. */
	record Column(int x, int top, int bottom) {
	}

	/** The counts written beside the axis. */
	record Scale(int highest, int middle, int lowest) {
	}

	/** The scale of the counts; there must be one at least. */
	static Scale scale(List<Integer> counts) {
		int highest = Collections.max(counts);
		int lowest = Collections.min(counts);
		return new Scale(highest, (int) (((long) highest + lowest) / 2), lowest);
	}

	/**
	 * The point of each count, the oldest at the left. The distance between two samples is always
	 * the same, so fewer than {@link StatsHistory#SAMPLES} leave the right of the graph empty. The
	 * highest count is at the top and the lowest at the bottom; equal counts are at half height.
	 */
	static List<Point> points(List<Integer> counts, int width, int height) {
		if (counts.isEmpty()) {
			return List.of();
		}
		long highest = Collections.max(counts);
		long lowest = Collections.min(counts);
		double middle = (highest + lowest) / 2.0;
		long span = Math.max(highest - lowest, 1);
		List<Point> points = new ArrayList<>(counts.size());
		for (int i = 0; i < counts.size(); i++) {
			int x = i * width / (StatsHistory.SAMPLES - 1);
			points.add(new Point(x, height / 2 - (int) ((counts.get(i) - middle) * height / span)));
		}
		return List.copyOf(points);
	}

	/**
	 * The line between two points, {@code to} being at the right of {@code from}. It climbs by the
	 * same whole number of pixels at every column and makes up the rest at the last one, as the
	 * original's does: a shallow line is flat with a step at its end.
	 */
	static List<Column> line(Point from, Point to) {
		int width = to.x() - from.x();
		int climb = (to.y() - from.y()) / Math.max(width - 1, 1);
		List<Column> columns = new ArrayList<>(width + 1);
		int last = from.y();
		for (int i = 0; i < width; i++) {
			int y = from.y() + climb * i;
			columns.add(column(from.x() + i, last, y));
			last = y;
		}
		if (last != to.y()) {
			columns.add(column(to.x(), last, to.y()));
		}
		return columns;
	}

	private static Column column(int x, int y1, int y2) {
		return new Column(x, Math.min(y1, y2), Math.max(y1, y2) + 1);
	}

	/** Where the text at the right end of the time axis starts: a long one is moved left to stay in the panel. */
	static int nowX(int textWidth) {
		return Math.min(NOW_X, WIDTH - MARGIN - textWidth);
	}
}
