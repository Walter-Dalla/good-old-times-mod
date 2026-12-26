package com.goodoldtimes.redpower.control;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

/**
 * One instruction of the processor from each of the states of {@code redpower/cpu-vectors.txt}, against what the
 * original made of it: 40 states for each opcode, and for a fetch that is no opcode. The oracle case
 * {@code redpower-cpu} writes the file, from a fixed seed: {@code Compare --vectors <file>}.
 *
 * <p>A line holds seven lists of numbers with a semicolon between them:
 * <ol>
 * <li>the fields before, in the order of {@link #fields()};
 * <li>which modules are there, a bit each, and which searches of a device find one, bit n for search number n;
 * <li>what the device answers, read by read;
 * <li>the places of memory it asks for, each with its byte;
 * <li>the fields that change, each as its place in the first list and its value;
 * <li>the places of memory that change, each with its byte;
 * <li>what it asks of the bus, in order: a number whose high byte is 1 for a search, with the address in the low bits;
 * 2 for a read and 3 for a write, with the register, the value written coming next; 4 for the fire.
 * </ol>
 */
class CpuVectorsTest {
	private static final int LINES = 257 * 40;
	/** What a place not in the line holds: a byte that shows when it is read or lost. */
	private static final byte ELSEWHERE = 0x5A;

	private static final class Bus implements CpuBus, CpuBus.Device {
		final byte[] beyond = new byte[7 * CpuCore.MEMORY];
		final List<Integer> asked = new ArrayList<>();
		int modules;
		int present;
		int searches;
		int[] answers = {};
		int reads;

		@Override
		public @Nullable Device find(int address) {
			asked.add(1 << 24 | address);
			return (present >> searches++ & 1) != 0 ? this : null;
		}

		@Override
		public int read(int register) {
			asked.add(2 << 24 | register);
			return answers[reads++];
		}

		@Override
		public void write(int register, int value) {
			asked.add(3 << 24 | register);
			asked.add(value);
		}

		@Override
		public int readBank(int bank, int offset) {
			return (modules >> bank & 1) != 0 ? beyond[bank * CpuCore.MEMORY + offset] & 0xFF : 255;
		}

		@Override
		public void writeBank(int bank, int offset, int value) {
			if ((modules >> bank & 1) != 0) {
				beyond[bank * CpuCore.MEMORY + offset] = (byte) value;
			}
		}

		@Override
		public void fire() {
			asked.add(4 << 24);
		}
	}

	private final Bus bus = new Bus();
	private final CpuCore core = new CpuCore();

	private static int n(boolean flag) {
		return flag ? 1 : 0;
	}

	private int[] fields() {
		return new int[] {core.a, core.b, core.x, core.y, core.sp, core.rp, core.i, core.d, core.pc, n(core.carry), n(core.zero),
				n(core.interruptsOff), n(core.decimal), n(core.broke), n(core.overflow), n(core.negative), n(core.emulation), n(core.shortA),
				n(core.shortX), core.breakAddress, core.startAddress, core.busBase, n(core.busEnabled), core.deviceAddress, core.windowBase,
				n(core.windowEnabled), core.debt, n(core.timedOut), n(core.waiting), n(core.device != null)};
	}

	private void fields(int[] f) {
		core.a = f[0];
		core.b = f[1];
		core.x = f[2];
		core.y = f[3];
		core.sp = f[4];
		core.rp = f[5];
		core.i = f[6];
		core.d = f[7];
		core.pc = f[8];
		core.carry = f[9] != 0;
		core.zero = f[10] != 0;
		core.interruptsOff = f[11] != 0;
		core.decimal = f[12] != 0;
		core.broke = f[13] != 0;
		core.overflow = f[14] != 0;
		core.negative = f[15] != 0;
		core.emulation = f[16] != 0;
		core.shortA = f[17] != 0;
		core.shortX = f[18] != 0;
		core.breakAddress = f[19];
		core.startAddress = f[20];
		core.busBase = f[21];
		core.busEnabled = f[22] != 0;
		core.deviceAddress = f[23];
		core.windowBase = f[24];
		core.windowEnabled = f[25] != 0;
		core.debt = f[26];
		core.timedOut = f[27] != 0;
		core.waiting = f[28] != 0;
		core.device = f[29] != 0 ? bus : null;
	}

	private static int[] numbers(String text) {
		return text.isEmpty() ? new int[0] : Arrays.stream(text.split(" ")).mapToInt(Integer::parseInt).toArray();
	}

	/** Writes places and bytes, two numbers each. */
	private static void put(byte[] memory, int[] pairs) {
		for (int k = 0; k < pairs.length; k += 2) {
			memory[pairs[k]] = (byte) pairs[k + 1];
		}
	}

	@Test
	void everyStateEndsAsInTheOriginal() throws IOException {
		int lines = 0;
		byte[] expected = new byte[8 * CpuCore.MEMORY];
		byte[] actual = new byte[8 * CpuCore.MEMORY];
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(
				CpuVectorsTest.class.getResourceAsStream("/redpower/cpu-vectors.txt"), StandardCharsets.US_ASCII))) {
			for (String line = reader.readLine(); line != null; line = reader.readLine()) {
				lines++;
				String where = "line " + lines + ", opcode " + (lines - 1) / 40;
				int[][] parts = Arrays.stream(line.split(";", -1)).map(CpuVectorsTest::numbers).toArray(int[][]::new);
				assertEquals(7, parts.length, where);
				Arrays.fill(expected, ELSEWHERE);
				put(expected, parts[3]);
				System.arraycopy(expected, 0, core.memory, 0, CpuCore.MEMORY);
				System.arraycopy(expected, CpuCore.MEMORY, bus.beyond, 0, bus.beyond.length);
				bus.modules = parts[1][0];
				bus.present = parts[1][1];
				bus.answers = parts[2];
				bus.searches = 0;
				bus.reads = 0;
				bus.asked.clear();
				fields(parts[0]);

				core.step(bus);

				int[] after = parts[0].clone();
				for (int k = 0; k < parts[4].length; k += 2) {
					after[parts[4][k]] = parts[4][k + 1];
				}
				assertArrayEquals(after, fields(), where);
				assertEquals(Arrays.stream(parts[6]).boxed().toList(), bus.asked, where);
				put(expected, parts[5]);
				System.arraycopy(core.memory, 0, actual, 0, CpuCore.MEMORY);
				System.arraycopy(bus.beyond, 0, actual, CpuCore.MEMORY, bus.beyond.length);
				assertArrayEquals(expected, actual, where);
			}
		}
		assertEquals(LINES, lines);
	}
}
