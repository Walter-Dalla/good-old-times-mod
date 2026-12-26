package com.goodoldtimes.redpower.control;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** The monitor by its registers. The oracle case redpower-bus runs it beside the original's. */
class DisplayRuleTest {
	private static final int LAST_ROW = DisplayRule.ROWS - 1;
	private static final int LAST_COLUMN = DisplayRule.COLUMNS - 1;
	private static final long ALL_ROWS = (1L << DisplayRule.ROWS) - 1;

	private final DisplayRule monitor = new DisplayRule();

	private void type(int row, int column, String text) {
		monitor.write(DisplayRule.ROW, row);
		for (int i = 0; i < text.length(); i++) {
			monitor.write(DisplayRule.WINDOW + column + i, text.charAt(i));
		}
	}

	private String text(int row) {
		return new String(monitor.row(row), StandardCharsets.ISO_8859_1).stripTrailing();
	}

	private void blit(int operation, int fromColumn, int fromRow, int toColumn, int toRow, int width, int height) {
		int[] values = {operation, fromColumn, fromRow, toColumn, toRow, width, height};
		for (int i = 0; i < values.length; i++) {
			monitor.write(DisplayRule.BLIT + i, values[i]);
		}
	}

	@Test
	void startsBlankWithABlinkingCursor() {
		assertEquals("", text(0));
		assertEquals(' ', monitor.read(DisplayRule.WINDOW));
		assertArrayEquals(new int[] {0, 0, 0, 2, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, monitor.registers());
	}

	@Test
	void aRowIsWrittenThroughTheWindow() {
		type(3, 0, "READY");
		type(LAST_ROW, LAST_COLUMN, "!");
		assertEquals("READY", text(3));
		assertEquals('!', monitor.row(LAST_ROW)[LAST_COLUMN]);
		assertEquals("", text(2));
		assertEquals("", text(4));
	}

	@Test
	void aCellIsReadWithItsSign() {
		monitor.write(DisplayRule.WINDOW, 0xC1);
		assertEquals(0xC1 - 256, monitor.read(DisplayRule.WINDOW));
	}

	@Test
	void registersKeepWhatTheyCanHold() {
		monitor.write(DisplayRule.ROW, 50);
		assertEquals(LAST_ROW, monitor.read(DisplayRule.ROW));
		monitor.write(DisplayRule.CURSOR_COLUMN, 200);
		assertEquals(200, monitor.read(DisplayRule.CURSOR_COLUMN));
		monitor.write(DisplayRule.KEY_READ, 0x35);
		assertEquals(5, monitor.read(DisplayRule.KEY_READ));
		for (int none : new int[] {14, 15, 96, 255}) {
			monitor.write(none, 7);
			assertEquals(0, monitor.read(none));
		}
	}

	@Test
	void keysWaitInARingThatHoldsFifteen() {
		for (int key = 1; key <= DisplayRule.KEYS + 1; key++) {
			monitor.key((byte) (200 + key));
		}
		assertEquals(DisplayRule.KEYS - 1, monitor.read(DisplayRule.KEY_WRITE));
		for (int place = 0; place < DisplayRule.KEYS - 1; place++) {
			monitor.write(DisplayRule.KEY_READ, place);
			assertEquals(201 + place, monitor.read(DisplayRule.KEY));
		}
		monitor.key((byte) 13);
		assertEquals(0, monitor.read(DisplayRule.KEY_WRITE));
	}

	@Test
	void fillIsCutAtTheEdges() {
		blit(DisplayRule.FILL, 'x', 99, LAST_COLUMN - 1, LAST_ROW, 20, 20);
		assertTrue(monitor.tick());
		assertEquals(" ".repeat(LAST_COLUMN - 1) + "xx", text(LAST_ROW));
		assertEquals("", text(LAST_ROW - 1));
		assertEquals(0, monitor.read(DisplayRule.BLIT));
		assertFalse(monitor.tick());
	}

	@Test
	void anOperationThatStartsOffTheScreenOnlyEnds() {
		for (int operation = 1; operation <= 4; operation++) {
			blit(operation, 0, 0, DisplayRule.COLUMNS + 1, 0, 5, 5);
			assertTrue(monitor.tick());
			assertEquals(0, monitor.read(DisplayRule.BLIT));
			blit(operation, 0, 0, 0, DisplayRule.ROWS + 1, 5, 5);
			assertTrue(monitor.tick());
			assertEquals(0, monitor.read(DisplayRule.BLIT));
		}
		assertEquals(0, monitor.version());
	}

	@Test
	void invertTwiceGivesTheTextBack() {
		type(LAST_ROW, LAST_COLUMN - 1, "ab");
		blit(DisplayRule.INVERT, 0, 0, LAST_COLUMN, LAST_ROW, 2, 2);
		monitor.tick();
		assertEquals('a', monitor.row(LAST_ROW)[LAST_COLUMN - 1]);
		assertEquals((byte) ('b' | 128), monitor.row(LAST_ROW)[LAST_COLUMN]);
		monitor.write(DisplayRule.BLIT, DisplayRule.INVERT);
		monitor.tick();
		assertEquals('b', monitor.row(LAST_ROW)[LAST_COLUMN]);
	}

	@Test
	void copyIsCutByBothRectangles() {
		type(0, LAST_COLUMN - 1, "yz");
		type(2, 0, "......");
		blit(DisplayRule.COPY, LAST_COLUMN - 1, 0, 1, 2, 5, 1);
		monitor.tick();
		assertEquals(".yz...", text(2));
	}

	@Test
	void copyOntoItselfRepeatsItsStart() {
		type(0, 0, "abcdef");
		blit(DisplayRule.COPY, 0, 0, 2, 0, 4, 1);
		monitor.tick();
		assertEquals("ababab", text(0));
	}

	@Test
	void theScreenRollsUpByOneRow() {
		type(1, 0, "one");
		type(2, 0, "two");
		blit(DisplayRule.COPY, 0, 1, 0, 0, DisplayRule.COLUMNS, LAST_ROW);
		monitor.tick();
		assertEquals("one", text(0));
		assertEquals("two", text(1));
		assertEquals("", text(2));
	}

	@Test
	void anUnknownOperationNeverEnds() {
		blit(9, 0, 0, 0, 0, 5, 5);
		for (int tick = 0; tick < 3; tick++) {
			assertTrue(monitor.tick());
			assertEquals(9, monitor.read(DisplayRule.BLIT));
		}
		assertEquals(0, monitor.version());
	}

	@Test
	void onlyTheRowsThatChangedAreTold() {
		assertEquals(ALL_ROWS, monitor.changedSince(-1));
		assertEquals(0, monitor.changedSince(monitor.version()));
		long before = monitor.version();
		type(5, 0, "ab");
		long between = monitor.version();
		type(LAST_ROW, 0, "c");
		assertEquals(1L << 5 | 1L << LAST_ROW, monitor.changedSince(before));
		assertEquals(1L << LAST_ROW, monitor.changedSince(between));
		long after = monitor.version();
		type(5, 0, "ab");
		monitor.key((byte) 'k');
		monitor.write(DisplayRule.CURSOR_COLUMN, 9);
		assertEquals(0, monitor.changedSince(after));
	}

	@Test
	void whatIsSavedGoesOnWhereItStopped() {
		type(1, 0, "abc");
		monitor.key((byte) 'k');
		monitor.key((byte) 'l');
		monitor.write(DisplayRule.KEY_READ, 1);
		blit(DisplayRule.COPY, 0, 1, 0, 3, 200, 1);
		DisplayRule loaded = new DisplayRule();
		loaded.restore(monitor.screen(), monitor.keys(), monitor.registers());
		assertEquals(ALL_ROWS, loaded.changedSince(0));
		monitor.tick();
		loaded.tick();
		assertEquals("abc", text(3));
		assertArrayEquals(monitor.screen(), loaded.screen());
		assertArrayEquals(monitor.keys(), loaded.keys());
		assertArrayEquals(monitor.registers(), loaded.registers());
	}

	@Test
	void aDamagedSaveIsBroughtIntoItsLimits() {
		monitor.restore(new byte[3], new byte[40], new int[] {255, 1, 2, 3, 31, -1});
		assertArrayEquals(new byte[DisplayRule.COLUMNS * DisplayRule.ROWS], monitor.screen());
		assertArrayEquals(new int[] {LAST_ROW, 1, 2, 3, 15, 15, 0, 0, 0, 0, 0, 0, 0, 0}, monitor.registers());
	}
}
