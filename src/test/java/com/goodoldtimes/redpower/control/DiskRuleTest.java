package com.goodoldtimes.redpower.control;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The disk drive by its registers. The oracle case redpower-bus runs it beside the original's. */
class DiskRuleTest {
	private static final int ERROR = 255;
	private static final String SERIAL = "0123456789abcdef";

	/** A disk held in memory. */
	private static final class Memory implements DiskRule.DiskMedium {
		String name = "";
		boolean writable = true;
		boolean broken;
		byte[] content = new byte[0];

		public String name() {
			return name;
		}

		public void name(String name) {
			this.name = name;
		}

		public String serial() {
			return SERIAL;
		}

		public boolean writable() {
			return writable;
		}

		public int read(int sector, byte[] buffer) {
			int from = sector * DiskRule.SECTOR;
			int length = Math.clamp(content.length - from, 0, DiskRule.SECTOR);
			System.arraycopy(content, Math.min(from, content.length), buffer, 0, length);
			return length;
		}

		public boolean write(int sector, byte[] buffer) {
			if (broken) {
				return false;
			}
			int from = sector * DiskRule.SECTOR;
			content = Arrays.copyOf(content, Math.max(content.length, from + DiskRule.SECTOR));
			System.arraycopy(buffer, 0, content, from, DiskRule.SECTOR);
			return true;
		}
	}

	private final DiskRule drive = new DiskRule();
	private final Memory disk = new Memory();

	/** Asks for a command, lets one tick pass and gives the command register. */
	private int run(int command, Memory medium) {
		drive.write(DiskRule.COMMAND, command);
		drive.tick(medium);
		return drive.read(DiskRule.COMMAND);
	}

	private void sector(int sector) {
		drive.write(DiskRule.SECTOR_LOW, sector & 0xFF);
		drive.write(DiskRule.SECTOR_HIGH, sector >> 8);
	}

	private void fill(int value) {
		for (int register = 0; register < DiskRule.SECTOR; register++) {
			drive.write(register, value);
		}
	}

	private static byte[] full(int value) {
		byte[] bytes = new byte[DiskRule.SECTOR];
		Arrays.fill(bytes, (byte) value);
		return bytes;
	}

	private static byte[] padded(String text) {
		return Arrays.copyOf(text.getBytes(StandardCharsets.US_ASCII), DiskRule.SECTOR);
	}

	@Test
	void registersGiveBackWhatWasWritten() {
		drive.write(127, 200);
		assertEquals(200, drive.read(127));
		sector(0x1234);
		assertEquals(0x34, drive.read(DiskRule.SECTOR_LOW));
		assertEquals(0x12, drive.read(DiskRule.SECTOR_HIGH));
		assertEquals(0x1234, drive.sector());
		drive.write(131, 9);
		assertEquals(0, drive.read(131));
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 4, 5, 6, 255})
	void withoutADiskEveryCommandFails(int command) {
		fill(7);
		assertEquals(ERROR, run(command, null));
		assertFalse(drive.active());
		assertArrayEquals(full(7), drive.buffer());
	}

	@ParameterizedTest
	@ValueSource(ints = {6, 255})
	void anUnknownCommandFailsWithTheLightOn(int command) {
		assertEquals(ERROR, run(command, disk));
		assertTrue(drive.active());
	}

	@Test
	void aNameIsWrittenAndRead() {
		drive.write(0, 'h');
		drive.write(1, 'i');
		drive.write(3, 'x');
		assertEquals(0, run(DiskRule.WRITE_NAME, disk));
		assertEquals("hi", disk.name);
		fill(7);
		assertEquals(0, run(DiskRule.READ_NAME, disk));
		assertArrayEquals(padded("hi"), drive.buffer());
	}

	@Test
	void aNameIsCutAtSixtyFourLetters() {
		fill('n');
		assertEquals(0, run(DiskRule.WRITE_NAME, disk));
		assertEquals("n".repeat(64), disk.name);
	}

	@Test
	void theSerialIsRead() {
		fill(7);
		assertEquals(0, run(DiskRule.READ_SERIAL, disk));
		assertArrayEquals(padded(SERIAL), drive.buffer());
	}

	@Test
	void aSectorIsWrittenAndRead() {
		sector(3);
		fill(200);
		assertEquals(0, run(DiskRule.WRITE_SECTOR, disk));
		assertEquals(4 * DiskRule.SECTOR, disk.content.length);
		fill(7);
		assertEquals(0, run(DiskRule.READ_SECTOR, disk));
		assertArrayEquals(full(200), drive.buffer());
		sector(2);
		assertEquals(0, run(DiskRule.READ_SECTOR, disk));
		assertArrayEquals(full(0), drive.buffer());
	}

	@Test
	void aSectorNeverWrittenFailsAndLeavesTheBuffer() {
		sector(1);
		fill(7);
		assertEquals(ERROR, run(DiskRule.READ_SECTOR, disk));
		assertArrayEquals(full(7), drive.buffer());
	}

	@Test
	void aPieceOfASectorIsReadAndFails() {
		disk.content = new byte[] {1, 2, 3};
		fill(7);
		assertEquals(ERROR, run(DiskRule.READ_SECTOR, disk));
		assertArrayEquals(new byte[] {1, 2, 3, 7}, Arrays.copyOf(drive.buffer(), 4));
	}

	@Test
	void theLastSectorIs2048() {
		sector(2048);
		assertEquals(0, run(DiskRule.WRITE_SECTOR, disk));
		assertEquals(0, run(DiskRule.READ_SECTOR, disk));
		sector(2049);
		assertEquals(ERROR, run(DiskRule.WRITE_SECTOR, disk));
		assertEquals(ERROR, run(DiskRule.READ_SECTOR, disk));
		assertEquals(2049 * DiskRule.SECTOR, disk.content.length);
	}

	@Test
	void theSystemDiskIsOnlyRead() {
		disk.writable = false;
		disk.name = "system";
		disk.content = full(9);
		assertEquals(ERROR, run(DiskRule.WRITE_NAME, disk));
		assertEquals(ERROR, run(DiskRule.WRITE_SECTOR, disk));
		assertEquals("system", disk.name);
		assertArrayEquals(full(9), disk.content);
		assertEquals(0, run(DiskRule.READ_NAME, disk));
		assertEquals(0, run(DiskRule.READ_SECTOR, disk));
		assertArrayEquals(full(9), drive.buffer());
	}

	@Test
	void aWriteThatFailsIsTold() {
		disk.broken = true;
		assertEquals(ERROR, run(DiskRule.WRITE_SECTOR, disk));
	}

	@Test
	void theLightGoesOutAtTheFourthTickAfter() {
		run(DiskRule.READ_NAME, disk);
		for (int tick = 0; tick < 3; tick++) {
			assertTrue(drive.tick(disk));
			assertTrue(drive.active());
		}
		assertTrue(drive.tick(disk));
		assertFalse(drive.active());
		assertFalse(drive.tick(disk));
	}

	@Test
	void whatIsSavedGoesOnWhereItStopped() {
		sector(0x0102);
		fill(200);
		drive.write(DiskRule.COMMAND, DiskRule.WRITE_SECTOR);
		DiskRule loaded = new DiskRule();
		loaded.restore(drive.buffer(), drive.sector(), drive.command(), drive.lit());
		assertTrue(loaded.tick(disk));
		assertArrayEquals(full(200), Arrays.copyOfRange(disk.content, 0x0102 * DiskRule.SECTOR, 0x0103 * DiskRule.SECTOR));
		DiskRule lit = new DiskRule();
		lit.restore(loaded.buffer(), loaded.sector(), loaded.command(), loaded.lit());
		for (int tick = 0; tick < 4; tick++) {
			assertTrue(lit.active());
			lit.tick(disk);
		}
		assertFalse(lit.active());
	}

	@Test
	void anErrorSavedIsNoCommandWhenLoaded() {
		run(9, null);
		DiskRule loaded = new DiskRule();
		loaded.restore(drive.buffer(), drive.sector(), drive.command(), drive.lit());
		assertEquals(ERROR, loaded.read(DiskRule.COMMAND));
		assertFalse(loaded.tick(disk));
		assertFalse(loaded.active());
	}

	@Test
	void aSerialOfSixteenDigitsNamesAFile() {
		assertEquals(Optional.of("disk_0123456789abcdef.img"), DiskRule.fileName(SERIAL));
	}

	@ParameterizedTest
	@ValueSource(strings = {"", "0123456789abcde", "0123456789abcdef0", "0123456789ABCDEF", "0123456789abcde.", "../3456789abcdef",
			"01234567/9abcdef", "01234567\\9abcdef", "0123456789abcdeg", "0123456789abcde\n", "0123456789abcde\u0665"})
	void anyOtherTextNamesNone(String serial) {
		assertEquals(Optional.empty(), DiskRule.fileName(serial));
	}

	@Test
	void noSerialNamesNone() {
		assertEquals(Optional.empty(), DiskRule.fileName(null));
	}
}
