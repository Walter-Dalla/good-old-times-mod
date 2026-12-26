package com.goodoldtimes.redpower.control;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;

/** The disk drive of the computer as the bus sees it: one sector at a time and a command register. No Minecraft class. */
public final class DiskRule {
	/** Bytes of a sector. */
	public static final int SECTOR = 128;
	/** The last sector a disk has. */
	public static final int LAST_SECTOR = 2048;

	/** The low byte of the sector's number; the registers below it are the sector itself. */
	public static final int SECTOR_LOW = 128;
	public static final int SECTOR_HIGH = 129;
	/** Where the command is written, and then {@link #DONE} or 255 is read. */
	public static final int COMMAND = 130;

	public static final int READ_NAME = 1;
	public static final int WRITE_NAME = 2;
	public static final int READ_SERIAL = 3;
	public static final int READ_SECTOR = 4;
	public static final int WRITE_SECTOR = 5;

	public static final int DONE = 0;
	/** Read as 255. Not the 255 that a program writes, which is a command as any other. */
	public static final int FAILED = -1;

	private static final int NAME_LENGTH = 64;
	private static final int SERIAL_LENGTH = 16;
	/** The tick of the command is the first of them. */
	private static final int LIT_TICKS = 5;

	/** The disk in the drive. No method throws: what cannot be done is answered. */
	public interface DiskMedium {
		/** The name given to it, empty when there is none. */
		String name();

		/** Asked only when {@link #writable}. */
		void name(String name);

		/** Its serial number, given to it now if it had none; empty when that cannot be done. */
		String serial();

		/** Whether its name and its sectors may be written. */
		boolean writable();

		/**
		 * Puts a sector into the buffer, from its start, and answers how many bytes there were: fewer than {@link #SECTOR}
		 * at the end of the disk, and 0 beyond it or when it cannot be read. The rest of the buffer stays as it was.
		 * A disk with no serial number is given one first, as {@link #serial} does.
		 *
		 * @param sector 0 to {@link #LAST_SECTOR}
		 */
		int read(int sector, byte[] buffer);

		/** Writes a whole sector, making the disk longer if need be, after giving it a serial number if it had none. Asked only when {@link #writable}. */
		boolean write(int sector, byte[] buffer);
	}

	private final byte[] buffer = new byte[SECTOR];
	private int sector;
	private int command;
	private int lit;

	/** Register 0-255. */
	public int read(int register) {
		if (register < SECTOR) {
			return buffer[register] & 0xFF;
		}
		return switch (register) {
			case SECTOR_LOW -> sector & 0xFF;
			case SECTOR_HIGH -> sector >> 8;
			case COMMAND -> command & 0xFF;
			default -> 0;
		};
	}

	/** Register 0-255, value 0-255. */
	public void write(int register, int value) {
		if (register < SECTOR) {
			buffer[register] = (byte) value;
			return;
		}
		switch (register) {
			case SECTOR_LOW -> sector = sector & 0xFF00 | value;
			case SECTOR_HIGH -> sector = sector & 0xFF | value << 8;
			case COMMAND -> command = value;
			default -> {
			}
		}
	}

	/**
	 * Does the command that waits, if any, and counts the light down.
	 *
	 * @param medium the disk in the drive, or null
	 * @return whether anything changed, and so there is something to save
	 */
	public boolean tick(DiskMedium medium) {
		boolean asked = command != DONE && command != FAILED;
		if (asked) {
			if (medium == null) {
				command = FAILED;
			} else {
				command = run(medium) ? DONE : FAILED;
				lit = LIT_TICKS;
			}
		}
		if (lit > 0) {
			lit--;
			return true;
		}
		return asked;
	}

	private boolean run(DiskMedium medium) {
		return switch (command) {
			case READ_NAME -> show(medium.name());
			case WRITE_NAME -> medium.writable() && rename(medium);
			case READ_SERIAL -> show(medium.serial());
			case READ_SECTOR -> sector <= LAST_SECTOR && medium.read(sector, buffer) == SECTOR;
			case WRITE_SECTOR -> medium.writable() && sector <= LAST_SECTOR && medium.write(sector, buffer);
			default -> false;
		};
	}

	private boolean show(String text) {
		byte[] letters = text.getBytes(StandardCharsets.US_ASCII);
		Arrays.fill(buffer, (byte) 0);
		System.arraycopy(letters, 0, buffer, 0, Math.min(letters.length, SECTOR));
		return true;
	}

	private boolean rename(DiskMedium medium) {
		int length = 0;
		while (length < NAME_LENGTH && buffer[length] != 0) {
			length++;
		}
		medium.name(new String(buffer, 0, length, StandardCharsets.US_ASCII));
		return true;
	}

	/** Whether the light is on: the drive is at work and does not let its disk out. */
	public boolean active() {
		return lit > 0;
	}

	/** A copy of the sector in the drive, to be saved. */
	public byte[] buffer() {
		return buffer.clone();
	}

	/** The number of the sector, 0 to 65535, to be saved. */
	public int sector() {
		return sector;
	}

	/** To be saved as it is: {@link #FAILED} is not 255. */
	public int command() {
		return command;
	}

	/** For how many ticks more the light is on, to be saved. */
	public int lit() {
		return lit;
	}

	/** Takes back what the four methods above gave. A buffer of another size becomes zeros. */
	public void restore(byte[] buffer, int sector, int command, int lit) {
		if (buffer.length == SECTOR) {
			System.arraycopy(buffer, 0, this.buffer, 0, SECTOR);
		} else {
			Arrays.fill(this.buffer, (byte) 0);
		}
		this.sector = sector & 0xFFFF;
		this.command = command == FAILED ? FAILED : command & 0xFF;
		this.lit = Math.clamp(lit, 0, LIT_TICKS);
	}

	/**
	 * The file of the disk with that serial number, or nothing for a text that is not 16 digits of 0-9 and a-f. The
	 * serial comes from an item, which a player can forge, and this is the only place where it becomes a path.
	 */
	public static Optional<String> fileName(String serial) {
		if (serial == null || serial.length() != SERIAL_LENGTH) {
			return Optional.empty();
		}
		for (int i = 0; i < SERIAL_LENGTH; i++) {
			char digit = serial.charAt(i);
			if ((digit < '0' || digit > '9') && (digit < 'a' || digit > 'f')) {
				return Optional.empty();
			}
		}
		return Optional.of("disk_" + serial + ".img");
	}
}
