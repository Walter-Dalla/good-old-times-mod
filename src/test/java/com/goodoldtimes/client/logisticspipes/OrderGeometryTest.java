package com.goodoldtimes.client.logisticspipes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.goodoldtimes.client.logisticspipes.OrderGeometry.Box;
import com.goodoldtimes.client.logisticspipes.OrderGeometry.Wheel;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/** The places on the order screen. */
class OrderGeometryTest {
	private static final Path PORTUGUESE = Path.of("src/main/resources/assets/good-old-times/lang/pt_br.json");
	private static final String KEY = "container.good-old-times.logistics.order.";
	/** The width of most letters of the game's font, with the gap after them. */
	private static final int LETTER = 6;

	@Test
	void seventyCellsInTenColumns() {
		assertEquals(new Box(10, 18, 20, 20), OrderGeometry.cell(0));
		assertEquals(new Box(190, 18, 20, 20), OrderGeometry.cell(9));
		assertEquals(new Box(10, 38, 20, 20), OrderGeometry.cell(10));
		assertEquals(new Box(190, 138, 20, 20), OrderGeometry.cell(69));
	}

	@Test
	void cellAtFindsTheCellUnderThePoint() {
		for (int i = 0; i < 70; i++) {
			Box cell = OrderGeometry.cell(i);
			assertEquals(i, OrderGeometry.cellAt(cell.x(), cell.y()));
			assertEquals(i, OrderGeometry.cellAt(cell.right() - 0.5, cell.bottom() - 0.5));
		}
	}

	@Test
	void pointBetweenTheGridAndTheButtonsIsNoCell() {
		assertEquals(OrderGeometry.NO_CELL, OrderGeometry.cellAt(20, 158));
		assertEquals(OrderGeometry.NO_CELL, OrderGeometry.cellAt(20, 159.5));
		assertEquals(OrderGeometry.NO_CELL, OrderGeometry.cellAt(20, 17.5));
		assertEquals(OrderGeometry.NO_CELL, OrderGeometry.cellAt(9.5, 20));
		assertEquals(OrderGeometry.NO_CELL, OrderGeometry.cellAt(210, 20));
		for (Box button : OrderGeometry.BUTTONS) {
			assertEquals(OrderGeometry.NO_CELL, OrderGeometry.cellAt(button.x(), button.y()));
			assertEquals(OrderGeometry.NO_CELL, OrderGeometry.cellAt(button.right() - 0.5, button.bottom() - 0.5));
		}
	}

	@Test
	void buttonsStayInsideThePanel() {
		assertEquals(10, OrderGeometry.BUTTONS.size());
		for (Box button : OrderGeometry.BUTTONS) {
			assertTrue(button.x() >= 3 && button.right() <= OrderGeometry.WIDTH - 3, button.toString());
			assertTrue(button.y() >= 3 && button.bottom() <= OrderGeometry.HEIGHT - 3, button.toString());
			for (Box other : OrderGeometry.BUTTONS) {
				boolean apart = button.right() <= other.x() || other.right() <= button.x()
						|| button.bottom() <= other.y() || other.bottom() <= button.y();
				assertTrue(button == other || apart, button + " over " + other);
			}
		}
	}

	@Test
	void longestPortugueseLabelsFitTheirButtons() throws IOException {
		JsonObject texts = JsonParser.parseString(Files.readString(PORTUGUESE)).getAsJsonObject();
		assertFits(texts, "request", OrderGeometry.REQUEST);
		assertFits(texts, "refresh", OrderGeometry.REFRESH);
		assertFits(texts, "history", OrderGeometry.HISTORY);
		assertFits(texts, "filter.both", OrderGeometry.FILTER);
		assertFits(texts, "filter.craft", OrderGeometry.FILTER);
		assertFits(texts, "filter.supply", OrderGeometry.FILTER);
		assertTrue("--".length() * LETTER <= OrderGeometry.MINUS_TEN.width());
		assertTrue("++".length() * LETTER <= OrderGeometry.PLUS_TEN.width());

		int pageText = texts.get(KEY + "page").getAsString().replace("%s", "10").length() * LETTER;
		assertTrue(pageText <= OrderGeometry.NEXT_PAGE.x() - OrderGeometry.PREVIOUS_PAGE.right(), "page text: " + pageText);
	}

	private static void assertFits(JsonObject texts, String key, Box button) {
		String label = texts.get(KEY + key).getAsString();
		assertTrue(label.length() * LETTER <= button.width(), label + " in " + button);
	}

	@Test
	void selectedNameStaysBetweenTheButtons() {
		int half = OrderGeometry.NAME_WIDTH / 2;
		assertTrue(half > 0);
		assertTrue(OrderGeometry.CENTRE_X - half >= OrderGeometry.HISTORY.right());
		assertTrue(OrderGeometry.CENTRE_X + half <= OrderGeometry.FILTER.x());
	}

	@Test
	void amountStaysBetweenOneAndTheMost() {
		assertEquals(11, OrderGeometry.amount(1, 10, 9999));
		assertEquals(9999, OrderGeometry.amount(9998, 1, 9999));
		assertEquals(9999, OrderGeometry.amount(9995, 10, 9999));
		assertEquals(9999, OrderGeometry.amount(9999, Integer.MAX_VALUE, 9999));
		assertEquals(9989, OrderGeometry.amount(9999, -10, 9999));
		assertEquals(1, OrderGeometry.amount(5, -10, 9999));
	}

	@Test
	void pageStaysAmongThoseThereAre() {
		assertEquals(1, OrderGeometry.page(0, 1, 3));
		assertEquals(2, OrderGeometry.page(2, 1, 3));
		assertEquals(0, OrderGeometry.page(0, -1, 3));
		assertEquals(1, OrderGeometry.page(4, 0, 2), "the list shrank");
		assertEquals(0, OrderGeometry.page(4, 0, 1), "the list is empty");
	}

	@Test
	void wheelUpLowersTheAmountByItsNotches() {
		assertEquals(new Wheel(0, -1), OrderGeometry.wheel(0, 1, false));
		assertEquals(new Wheel(0, 3), OrderGeometry.wheel(0, -3, false));
		assertEquals(Wheel.STILL, OrderGeometry.wheel(0, 0, false));
	}

	@Test
	void wheelWithShiftTurnsOnePage() {
		assertEquals(new Wheel(-1, 0), OrderGeometry.wheel(0, 3, true));
		assertEquals(new Wheel(1, 0), OrderGeometry.wheel(0, -1, true));
		assertEquals(new Wheel(1, 0), OrderGeometry.wheel(2, 0, true));
		assertEquals(new Wheel(-1, 0), OrderGeometry.wheel(-1, 0, true));
		assertEquals(Wheel.STILL, OrderGeometry.wheel(0, 0, true));
	}

	@Test
	void countEndsAtTheRightEdgeOfItsItem() {
		Box cell = OrderGeometry.cell(11);
		assertEquals(new Box(30, 38, 20, 20), cell);
		assertEquals(34, OrderGeometry.countX(cell, 12));
		assertEquals(46, OrderGeometry.countY(cell));
		assertFalse(cell.contains(50, 40));
	}
}
