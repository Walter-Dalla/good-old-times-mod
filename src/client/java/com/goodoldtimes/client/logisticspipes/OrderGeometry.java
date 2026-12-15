package com.goodoldtimes.client.logisticspipes;

import java.util.List;

import com.goodoldtimes.logisticspipes.logic.OrderList;

/**
 * Where everything is on the order screen, in pixels from the panel's upper left corner: the places
 * of the 0.2.5B screen, with the buttons widened (and the page buttons moved) to hold their
 * translated labels. Also what the buttons and the wheel do to the amount and the page.
 */
final class OrderGeometry {
	static final int WIDTH = 220;
	static final int HEIGHT = 200;
	static final int CENTRE_X = WIDTH / 2;

	/** The grey ground of the items. */
	static final Box GRID = new Box(6, 16, 202, 140);
	static final int CELL = 20;
	/** No cell at a point. */
	static final int NO_CELL = -1;
	private static final int CELLS_X = 10;
	private static final int CELLS_Y = 18;

	static final int HEADER_Y = 6;
	static final int NAME_Y = HEIGHT - 42;
	static final int AMOUNT_LABEL_Y = HEIGHT - 28;
	static final int AMOUNT_Y = HEIGHT - 18;

	static final Box REQUEST = new Box(WIDTH - 55, HEIGHT - 25, 50, 20);
	static final Box REFRESH = new Box(10, HEIGHT - 25, 58, 20);
	static final Box PREVIOUS_PAGE = new Box(WIDTH - 110, 5, 10, 10);
	static final Box NEXT_PAGE = new Box(WIDTH - 15, 5, 10, 10);
	static final Box MINUS_TEN = new Box(CENTRE_X - 40, HEIGHT - 20, 17, 10);
	static final Box MINUS_ONE = new Box(CENTRE_X - 22, HEIGHT - 20, 10, 10);
	static final Box PLUS_ONE = new Box(CENTRE_X + 11, HEIGHT - 20, 10, 10);
	static final Box PLUS_TEN = new Box(CENTRE_X + 23, HEIGHT - 20, 17, 10);
	static final Box HISTORY = new Box(10, HEIGHT - 40, 58, 10);
	static final Box FILTER = new Box(WIDTH - 57, HEIGHT - 40, 52, 10);
	static final List<Box> BUTTONS = List.of(REQUEST, REFRESH, PREVIOUS_PAGE, NEXT_PAGE, MINUS_TEN, MINUS_ONE, PLUS_ONE, PLUS_TEN,
			HISTORY, FILTER);

	/** The page text is centred here, between the page buttons. */
	static final int PAGE_X = (PREVIOUS_PAGE.right() + NEXT_PAGE.x()) / 2;
	/** Pixels left free on each side of the selected item's name. */
	private static final int NAME_MARGIN = 2;
	/** The widest name of the selected item that stays clear of the buttons on both sides of it. */
	static final int NAME_WIDTH = 2 * (Math.min(CENTRE_X - HISTORY.right(), FILTER.x() - CENTRE_X) - NAME_MARGIN);

	private static final int ITEM_SIZE = 16;
	private static final int COUNT_Y = 8;

	private OrderGeometry() {
	}

	/** A rectangle; the right and bottom edges are outside it. */
	record Box(int x, int y, int width, int height) {
		int right() {
			return x + width;
		}

		int bottom() {
			return y + height;
		}

		boolean contains(double px, double py) {
			return px >= x && px < right() && py >= y && py < bottom();
		}
	}

	/** The cell of an entry of the page, left to right and then down; its item is drawn at the cell's corner. */
	static Box cell(int index) {
		return new Box(CELLS_X + index % OrderList.COLUMNS * CELL, CELLS_Y + index / OrderList.COLUMNS * CELL, CELL, CELL);
	}

	/** The index of the cell at a point, {@link #NO_CELL} outside them all. */
	static int cellAt(double x, double y) {
		Box cells = new Box(CELLS_X, CELLS_Y, OrderList.COLUMNS * CELL, OrderList.ROWS * CELL);
		if (!cells.contains(x, y)) {
			return NO_CELL;
		}
		return (int) (y - CELLS_Y) / CELL * OrderList.COLUMNS + (int) (x - CELLS_X) / CELL;
	}

	/** The amount after a button or the wheel changed it, from 1 to {@code most}; the original has no upper stop. */
	static int amount(int amount, int delta, int most) {
		return Math.min(OrderList.step(amount, delta), most);
	}

	/** The page, counted from 0, after turning {@code delta} of them; it stays among the {@code pages} there are. */
	static int page(int page, int delta, int pages) {
		return Math.clamp((long) page + delta, 0, pages - 1);
	}

	/** What a turn of the wheel adds to the page and to the amount. */
	record Wheel(int pages, int amount) {
		static final Wheel STILL = new Wheel(0, 0);
	}

	/**
	 * Up lowers the amount by one a notch; with Shift it goes back one page, however many notches.
	 *
	 * @param sideways notches to the right, read only without any up or down: some systems turn the
	 *                 wheel sideways while Shift is down
	 */
	static Wheel wheel(int sideways, int up, boolean shift) {
		int notches = up == 0 ? -sideways : up;
		return shift ? new Wheel(-Integer.signum(notches), 0) : new Wheel(0, -notches);
	}

	/** Where the title starts: the original leaves half the title's width before it. */
	static int titleX(int titleWidth) {
		return titleWidth / 2;
	}

	/** Where a count starts, so that it ends at the right edge of its item. */
	static int countX(Box cell, int countWidth) {
		return cell.x() + ITEM_SIZE - countWidth;
	}

	static int countY(Box cell) {
		return cell.y() + COUNT_Y;
	}
}
