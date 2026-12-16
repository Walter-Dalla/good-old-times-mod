package com.goodoldtimes.client.logisticspipes;

import java.util.List;

import com.goodoldtimes.client.logisticspipes.StatsGeometry.Column;
import com.goodoldtimes.client.logisticspipes.StatsGeometry.Point;
import com.goodoldtimes.client.logisticspipes.StatsGeometry.Scale;
import com.goodoldtimes.logisticspipes.ItemKey;
import com.goodoldtimes.logisticspipes.logic.StatsHistory;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * How many of an item the network had over the last 20 minutes, as a line (250 × 200). It is a
 * snapshot of the moment it was asked for. Esc or the inventory key goes back to the order screen;
 * the game goes on behind.
 */
public class StatsScreen extends Screen {
	private static final String KEY = "container.good-old-times.logistics.history.";
	private static final int BLACK = 0xFF000000;
	private static final int DARK_GREY = 0xFF555555;
	private static final int RED = 0xFFFF0000;
	private static final int TEXT_COLOUR = 0xFF404040;
	/** Marks on the upright axis, and how far they reach to each side of it. */
	private static final int COUNT_MARKS = 9;
	private static final int MARK = 4;

	private final Screen previous;
	private final List<Integer> counts;
	private int left;
	private int top;

	/**
	 * @param previous the screen to go back to
	 * @param counts   one for each sample there is, the oldest first
	 */
	public StatsScreen(Screen previous, ItemKey item, List<Integer> counts) {
		super(Component.translatable(KEY + "title", item.stack(1).getHoverName()));
		this.previous = previous;
		this.counts = counts;
	}

	@Override
	protected void init() {
		super.init();
		left = (width - StatsGeometry.WIDTH) / 2;
		top = (height - StatsGeometry.HEIGHT) / 2;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		LogisticsScreenDraw.panel(graphics, left, top, left + StatsGeometry.WIDTH, top + StatsGeometry.HEIGHT);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		label(graphics, title, StatsGeometry.CENTRE_X - font.width(title) / 2, StatsGeometry.TITLE_Y);
		extractAxes(graphics);
		Component now = Component.translatable(KEY + "now");
		label(graphics, Component.translatable(KEY + "start"), StatsGeometry.START_X, StatsGeometry.TIME_Y);
		label(graphics, now, StatsGeometry.nowX(font.width(now)), StatsGeometry.TIME_Y);
		if (!counts.isEmpty()) {
			Scale scale = StatsGeometry.scale(counts);
			count(graphics, scale.highest(), StatsGeometry.HIGHEST_Y);
			count(graphics, scale.middle(), StatsGeometry.MIDDLE_Y);
			count(graphics, scale.lowest(), StatsGeometry.LOWEST_Y);
			extractGraph(graphics);
		}
	}

	private void extractAxes(GuiGraphicsExtractor graphics) {
		int x = left + StatsGeometry.GRAPH_LEFT;
		int bottom = top + StatsGeometry.GRAPH_BOTTOM;
		graphics.fill(x, bottom, x + StatsGeometry.GRAPH_WIDTH, bottom + 1, DARK_GREY);
		graphics.fill(x, top + StatsGeometry.GRAPH_TOP, x + 1, bottom + 1, DARK_GREY);
		for (int i = 0; i < COUNT_MARKS; i++) {
			int y = bottom - i * StatsGeometry.GRAPH_HEIGHT / (COUNT_MARKS - 1);
			graphics.fill(x - MARK, y, x + MARK + 1, y + 1, DARK_GREY);
		}
		for (int i = 0; i < StatsHistory.SAMPLES; i++) {
			int markX = x + i * StatsGeometry.GRAPH_WIDTH / (StatsHistory.SAMPLES - 1);
			graphics.fill(markX, bottom - MARK + 1, markX + 1, bottom + MARK + 1, DARK_GREY);
		}
	}

	/** A red line with a black dot on each sample. */
	private void extractGraph(GuiGraphicsExtractor graphics) {
		int x = left + StatsGeometry.GRAPH_LEFT;
		int y = top + StatsGeometry.GRAPH_TOP;
		List<Point> points = StatsGeometry.points(counts, StatsGeometry.GRAPH_WIDTH, StatsGeometry.GRAPH_HEIGHT);
		for (int i = 1; i < points.size(); i++) {
			for (Column column : StatsGeometry.line(points.get(i - 1), points.get(i))) {
				graphics.fill(x + column.x(), y + column.top(), x + column.x() + 1, y + column.bottom(), RED);
			}
		}
		for (Point point : points) {
			graphics.fill(x + point.x() - 1, y + point.y() - 1, x + point.x() + 2, y + point.y() + 2, BLACK);
		}
	}

	private void count(GuiGraphicsExtractor graphics, int count, int y) {
		Component text = Component.literal(Integer.toString(count));
		label(graphics, text, StatsGeometry.COUNT_RIGHT - font.width(text), y);
	}

	private void label(GuiGraphicsExtractor graphics, Component text, int x, int y) {
		graphics.text(font, text, left + x, top + y, TEXT_COLOUR, false);
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(previous);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (super.keyPressed(event)) {
			return true;
		}
		if (minecraft.options.keyInventory.matches(event)) {
			onClose();
			return true;
		}
		return false;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean isInGameUi() {
		return true;
	}
}
