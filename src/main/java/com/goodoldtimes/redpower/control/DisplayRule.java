package com.goodoldtimes.redpower.control;

import java.util.Arrays;

/**
 * The monitor of the computer as the bus sees it: a screen of characters of which one row is shown at a time, a ring of
 * typed keys, the cursor and the operations on a rectangle. No Minecraft class.
 */
public final class DisplayRule {
	public static final int COLUMNS = 80;
	public static final int ROWS = 50;
	public static final int KEYS = 16;
	/** How many registers {@link #registers} gives. */
	public static final int REGISTERS = 14;

	public static final int ROW = 0;
	public static final int CURSOR_COLUMN = 1;
	public static final int CURSOR_ROW = 2;
	/** 0 hidden, 1 steady, 2 blinking. */
	public static final int CURSOR_MODE = 3;
	/** Where in the ring the program reads. */
	public static final int KEY_READ = 4;
	/** Where in the ring the next key goes. */
	public static final int KEY_WRITE = 5;
	public static final int KEY = 6;
	public static final int BLIT = 7;
	/** Also the character that {@link #FILL} writes. */
	public static final int FROM_COLUMN = 8;
	public static final int FROM_ROW = 9;
	public static final int TO_COLUMN = 10;
	public static final int TO_ROW = 11;
	public static final int WIDTH = 12;
	public static final int HEIGHT = 13;
	/** The first of the {@link #COLUMNS} registers through which the row {@link #ROW} is seen. */
	public static final int WINDOW = 16;

	public static final int FILL = 1;
	public static final int INVERT = 2;
	public static final int COPY = 3;

	private static final int BLINKING = 2;
	private static final int INVERTED = 128;

	private final byte[] cells = new byte[COLUMNS * ROWS];
	private final byte[] keys = new byte[KEYS];
	/** By number; {@link #KEY} is not kept here, it is a place of the ring. */
	private final int[] registers = new int[REGISTERS];
	/** For each row, the {@link #version} in which it last changed. */
	private final long[] changed = new long[ROWS];
	private long version;

	public DisplayRule() {
		Arrays.fill(cells, (byte) ' ');
		registers[CURSOR_MODE] = BLINKING;
	}

	/** Register 0-255. A cell of the screen comes with its sign, -128 to 127, and the processor depends on it. */
	public int read(int register) {
		if (inWindow(register)) {
			return cells[registers[ROW] * COLUMNS + register - WINDOW];
		}
		if (register == KEY) {
			return keys[registers[KEY_READ]] & 0xFF;
		}
		return register < REGISTERS ? registers[register] : 0;
	}

	/** Register 0-255, value 0-255. */
	public void write(int register, int value) {
		if (inWindow(register)) {
			put(registers[ROW] * COLUMNS + register - WINDOW, (byte) value);
		} else if (register == KEY) {
			keys[registers[KEY_READ]] = (byte) value;
		} else if (register < REGISTERS) {
			registers[register] = switch (register) {
				case ROW -> Math.min(value, ROWS - 1);
				case KEY_READ, KEY_WRITE -> value % KEYS;
				default -> value;
			};
		}
	}

	private static boolean inWindow(int register) {
		return register >= WINDOW && register < WINDOW + COLUMNS;
	}

	/** A key was typed. It is lost when the ring is full, one place short of {@link #KEYS}. */
	public void key(byte key) {
		int next = (registers[KEY_WRITE] + 1) % KEYS;
		if (next != registers[KEY_READ]) {
			keys[registers[KEY_WRITE]] = key;
			registers[KEY_WRITE] = next;
		}
	}

	/**
	 * Does the operation asked for in {@link #BLIT}. One of an unknown number whose rectangle is on the screen is never
	 * done with, and its number stays in the register.
	 *
	 * @return whether there was one, and so something to save
	 */
	public boolean tick() {
		int blit = registers[BLIT];
		if (blit == 0) {
			return false;
		}
		int width = Math.min(registers[WIDTH], COLUMNS - registers[TO_COLUMN]);
		int height = Math.min(registers[HEIGHT], ROWS - registers[TO_ROW]);
		if (blit != FILL && blit != INVERT) {
			width = Math.min(width, COLUMNS - registers[FROM_COLUMN]);
			height = Math.min(height, ROWS - registers[FROM_ROW]);
		}
		boolean onScreen = width >= 0 && height >= 0;
		if (onScreen && blit <= COPY) {
			blit(blit, width, height);
		}
		if (!onScreen || blit <= COPY) {
			registers[BLIT] = 0;
		}
		return true;
	}

	/** Cell by cell in reading order, so that a copy onto itself reads what it has just written. */
	private void blit(int blit, int width, int height) {
		int to = registers[TO_ROW] * COLUMNS + registers[TO_COLUMN];
		int from = registers[FROM_ROW] * COLUMNS + registers[FROM_COLUMN];
		for (int row = 0; row < height; row++) {
			for (int column = 0; column < width; column++) {
				int cell = row * COLUMNS + column;
				put(to + cell, switch (blit) {
					case FILL -> (byte) registers[FROM_COLUMN];
					case INVERT -> (byte) (cells[to + cell] ^ INVERTED);
					default -> cells[from + cell];
				});
			}
		}
	}

	private void put(int cell, byte character) {
		if (cells[cell] != character) {
			cells[cell] = character;
			changed[cell / COLUMNS] = ++version;
		}
	}

	/** Grows with every change of the screen. Whoever watches it keeps this number and asks {@link #changedSince}. */
	public long version() {
		return version;
	}

	/** The rows that changed after {@link #version} was {@code seen}, as a mask by row; all of them for -1. */
	public long changedSince(long seen) {
		long rows = 0;
		for (int row = 0; row < ROWS; row++) {
			if (changed[row] > seen) {
				rows |= 1L << row;
			}
		}
		return rows;
	}

	/** A copy of the characters of a row. */
	public byte[] row(int row) {
		return Arrays.copyOfRange(cells, row * COLUMNS, (row + 1) * COLUMNS);
	}

	/** A copy of the whole screen, to be saved. */
	public byte[] screen() {
		return cells.clone();
	}

	/** A copy of the ring of keys, to be saved. */
	public byte[] keys() {
		return keys.clone();
	}

	/** The registers from 0 on, to be saved. {@link #KEY} is in {@link #keys} already, and is not read back from here. */
	public int[] registers() {
		int[] all = registers.clone();
		all[KEY] = read(KEY);
		return all;
	}

	/**
	 * Takes back what {@link #screen}, {@link #keys} and {@link #registers} gave. A screen or a ring of another size
	 * becomes zeros, a register that is missing stays as it is, and the rest is brought into its limits.
	 */
	public void restore(byte[] screen, byte[] keys, int[] registers) {
		copy(screen, cells);
		copy(keys, this.keys);
		for (int register = 0; register < Math.min(registers.length, REGISTERS); register++) {
			if (register != KEY) {
				write(register, registers[register] & 0xFF);
			}
		}
		Arrays.fill(changed, ++version);
	}

	private static void copy(byte[] saved, byte[] to) {
		if (saved.length == to.length) {
			System.arraycopy(saved, 0, to, 0, to.length);
		} else {
			Arrays.fill(to, (byte) 0);
		}
	}
}
