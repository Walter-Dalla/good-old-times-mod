package com.goodoldtimes.redpower.control;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** A whole computer, with no game around it, starts our system disk and is typed at. The oracle case redpower-forth types the same lines into the original's system. */
class ForthBootTest {
	private static final Path DATA = Path.of("src/main/resources/data/good-old-times/redpower");
	private static final Path WORDS = Path.of("tools/redpower-forth/words.txt");
	private static final Path DOC = Path.of("docs/modpack/redpower-2-forth.md");
	/** Under the heading of the words that are missing, each line that starts with one names it. */
	private static final Pattern MISSING = Pattern.compile("(?m)^- `(\\S+)`");

	private static final int MOST_INSTRUCTIONS = 60_000;
	private static final int MOST_TICKS = 2_000;
	private static final int DISPLAY = 1;
	private static final int DRIVE = 2;
	private static final int PROMPT_COLUMN = 2;
	private static final byte ENTER = 13;

	/** A disk held in memory; the system disk is one that cannot be written. */
	private static final class Disk implements DiskRule.DiskMedium {
		final boolean writable;
		String name = "";
		byte[] content;

		Disk(byte[] content, boolean writable) {
			this.content = content;
			this.writable = writable;
		}

		public String name() {
			return name;
		}

		public void name(String name) {
			this.name = name;
		}

		public String serial() {
			return "0123456789abcdef";
		}

		public boolean writable() {
			return writable;
		}

		public int read(int sector, byte[] buffer) {
			int from = Math.min(sector * DiskRule.SECTOR, content.length);
			int length = Math.min(content.length - from, DiskRule.SECTOR);
			System.arraycopy(content, from, buffer, 0, length);
			return length;
		}

		public boolean write(int sector, byte[] buffer) {
			int from = sector * DiskRule.SECTOR;
			content = Arrays.copyOf(content, Math.max(content.length, from + DiskRule.SECTOR));
			System.arraycopy(buffer, 0, content, from, DiskRule.SECTOR);
			return true;
		}
	}

	/** The processor, a monitor, a drive and one memory module, joined by a cable. */
	private static final class Computer implements CpuBus {
		final CpuCore core = new CpuCore();
		final DisplayRule display = new DisplayRule();
		final DiskRule drive = new DiskRule();
		final byte[] module = new byte[CpuCore.MEMORY];
		Disk disk;
		boolean burning;
		int ran;

		public Device find(int address) {
			return switch (address) {
				case DISPLAY -> new Side(display::read, display::write);
				case DRIVE -> new Side(drive::read, drive::write);
				default -> null;
			};
		}

		public int readBank(int bank, int offset) {
			return bank == 0 ? module[offset] & 0xFF : 255;
		}

		public void writeBank(int bank, int offset, int value) {
			if (bank == 0) {
				module[offset] = (byte) value;
			}
		}

		public void fire() {
			burning = true;
		}

		void start(Disk inserted) throws IOException {
			disk = inserted;
			core.coldBoot(Files.readAllBytes(DATA.resolve("boot.bin")));
			core.warmBoot();
		}

		void tick() {
			ran += core.tick(this);
			display.tick();
			drive.tick(disk);
			assertFalse(burning, "the processor halted");
		}

		/** Runs until the system waits for a line. */
		void untilPrompt() {
			for (int tick = 0; tick < MOST_TICKS; tick++) {
				tick();
				String line = row(display.registers()[DisplayRule.CURSOR_ROW]);
				if (line.equals(">") && display.registers()[DisplayRule.CURSOR_COLUMN] == PROMPT_COLUMN && core.waiting) {
					return;
				}
			}
			throw new AssertionError("no prompt after " + MOST_TICKS + " ticks:\n" + screen());
		}

		String row(int row) {
			return new String(display.row(row), StandardCharsets.ISO_8859_1).stripTrailing();
		}

		String screen() {
			StringBuilder text = new StringBuilder();
			for (int row = 0; row < DisplayRule.ROWS; row++) {
				text.append(row(row)).append('\n');
			}
			return text.toString().stripTrailing();
		}

		/** Types a line at the prompt and gives what the system wrote, from the end of the line to the next prompt. */
		String type(String line) {
			for (byte letter : line.getBytes(StandardCharsets.US_ASCII)) {
				key(letter);
			}
			for (int tick = 0; tick < 4; tick++) {
				tick();
			}
			int row = display.registers()[DisplayRule.CURSOR_ROW];
			int column = display.registers()[DisplayRule.CURSOR_COLUMN];
			key(ENTER);
			untilPrompt();
			StringBuilder answer = new StringBuilder();
			for (int each = row; each < display.registers()[DisplayRule.CURSOR_ROW]; each++) {
				String written = new String(display.row(each), StandardCharsets.ISO_8859_1);
				answer.append(each == row ? written.substring(column) : written);
			}
			return answer.toString().strip();
		}

		/** A key waits for the one before it to be read, as the ring holds few. */
		private void key(byte letter) {
			display.key(letter);
			tick();
		}
	}

	private record Side(java.util.function.IntUnaryOperator reads, Writes writes) implements CpuBus.Device {
		private interface Writes {
			void write(int register, int value);
		}

		public int read(int register) {
			return reads.applyAsInt(register);
		}

		public void write(int register, int value) {
			writes.write(register, value);
		}
	}

	private final Computer computer = new Computer();

	@BeforeEach
	void startsTheSystemDisk() throws IOException {
		computer.start(new Disk(Files.readAllBytes(DATA.resolve("system_disk.img")), false));
		computer.untilPrompt();
	}

	@Test
	void showsItsNameAndThePrompt() {
		System.out.println("ForthBootTest: the prompt took " + computer.ran + " instructions");
		assertTrue(computer.ran <= MOST_INSTRUCTIONS, "instructions to the prompt: " + computer.ran);
		assertTrue(computer.row(2).matches("Good Old Times Forth, room for \\d+ bytes"), computer.screen());
	}

	@Test
	void addsNumbers() {
		assertEquals("5", computer.type("2 3 + ."));
	}

	@Test
	void runsAWordOfThePlayer() {
		assertEquals("", computer.type(": SQUARE DUP * ;"));
		assertEquals("49 144", computer.type("7 SQUARE . 12 SQUARE ."));
		assertEquals("0 1 2 3", computer.type(": COUNT 0 DO I . LOOP ; 4 COUNT"));
	}

	@Test
	void namesAWordItDoesNotKnow() {
		assertEquals("No such word: NOPE", computer.type("NOPE"));
		assertEquals("Stack is empty", computer.type("DROP"));
	}

	@Test
	void writesAndReadsASectorOfAnotherDisk() {
		Disk blank = new Disk(new byte[0], true);
		computer.disk = blank;
		computer.type("CREATE BUF 128 ALLOT DROP BUF 128 65 FILL BUF 3 DISKWS");
		byte[] written = new byte[4 * DiskRule.SECTOR];
		Arrays.fill(written, 3 * DiskRule.SECTOR, written.length, (byte) 'A');
		assertArrayEquals(written, blank.content);

		blank.content[3 * DiskRule.SECTOR + 127] = 'Z';
		assertEquals("0 65 90", computer.type("BUF 128 0 FILL BUF C@ . BUF 3 DISKRS BUF C@ . BUF 127 + C@ ."));
	}

	@Test
	void keepsABlockOfTextAndRunsIt() {
		computer.disk = new Disk(new byte[0], true);
		computer.type("1 BLOCK DROP WIPE");
		computer.type("0 PP : TWICE 2 * ;");
		computer.type("1 PP 21 TWICE .");
		computer.type("FLUSH");
		assertEquals(": TWICE 2 * ;", new String(computer.disk.content, 0, 64, StandardCharsets.US_ASCII).strip());
		assertEquals("42", computer.type("1 LOAD"));
	}

	@Test
	void savesASystemThatStartsWithTheWordsOfThePlayer() throws IOException {
		computer.disk = new Disk(new byte[0], true);
		computer.type(": ANSWER 42 ;");
		computer.type("SAVE\" MINE\"");
		assertEquals("MINE", computer.disk.name);

		Computer another = new Computer();
		another.start(computer.disk);
		another.untilPrompt();
		assertEquals("42", another.type("ANSWER ."));
	}

	@Test
	void hasTheWordsOfTheOriginal() throws IOException {
		computer.type("PAGE");
		String shown = computer.type("WORDS");
		List<String> expected = new ArrayList<>(Files.readAllLines(WORDS, StandardCharsets.US_ASCII));
		expected.removeIf(String::isBlank);
		String doc = Files.readString(DOC);
		int heading = doc.indexOf("\n## Faltam\n");
		assertTrue(heading >= 0, "the doc has no list of the missing words");
		int next = doc.indexOf("\n## ", heading + 1);
		Matcher missing = MISSING.matcher(doc.substring(heading, next < 0 ? doc.length() : next));
		while (missing.find()) {
			assertTrue(expected.remove(missing.group(1)), "not a word of the original: " + missing.group(1));
		}
		assertEquals(expected, List.of(shown.split(" +")));
	}
}
