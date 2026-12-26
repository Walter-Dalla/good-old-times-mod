package com.goodoldtimes.redpower.control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** What is peculiar to this processor, one case each. The numbers expected are what the original answered. */
class CpuCoreTest {
	private static final int PROGRAM = 1024;

	/** One device at any address, or none, that always answers the same; it keeps what it was asked. */
	private static final class StubBus implements CpuBus, CpuBus.Device {
		final List<String> asked = new ArrayList<>();
		boolean present = true;
		int answer;

		@Override
		public @Nullable Device find(int address) {
			asked.add("find " + address);
			return present ? this : null;
		}

		@Override
		public int readBank(int bank, int offset) {
			return 255;
		}

		@Override
		public void writeBank(int bank, int offset, int value) {
		}

		@Override
		public void fire() {
			asked.add("fire");
		}

		@Override
		public int read(int register) {
			asked.add("read " + register);
			return answer;
		}

		@Override
		public void write(int register, int value) {
			asked.add("write " + register + " " + value);
		}
	}

	private final StubBus bus = new StubBus();
	private final CpuCore core = new CpuCore();

	CpuCoreTest() {
		core.emulation = false;
		core.shortA = true;
		core.shortX = true;
		core.sp = 512;
		core.rp = 768;
	}

	private void run(int... program) {
		load(program);
		core.step(bus);
	}

	private void load(int... program) {
		for (int k = 0; k < program.length; k++) {
			core.memory[PROGRAM + k] = (byte) program[k];
		}
		core.pc = PROGRAM;
	}

	/** Lays the registers of device 1 over 256 addresses. */
	private void window(int base) {
		core.busBase = base;
		core.busEnabled = true;
		core.deviceAddress = 1;
	}

	private void decimal(int opcode, int a, int value, int result, boolean carry) {
		core.decimal = true;
		core.overflow = true;
		core.a = a;
		run(opcode, value);
		assertEquals(result, core.a);
		assertEquals(carry, core.carry);
		assertFalse(core.overflow);
	}

	@Test
	void bitTestWithMemoryInvertsZero() {
		core.a = 0x0F;
		core.memory[0x10] = 0x0F;
		run(36, 0x10);
		assertTrue(core.zero, "they share bits");
		core.memory[0x10] = (byte) 0xF0;
		run(36, 0x10);
		assertFalse(core.zero, "they share none");
		assertTrue(core.negative && core.overflow);
	}

	@Test
	void testAndSetLeavesTheMemory() {
		core.a = 0x0F;
		core.memory[0x10] = 0x3C;
		run(4, 0x10);
		assertEquals(0x3F, core.a);
		assertTrue(core.zero);
		core.a = 0x0F;
		run(20, 0x10);
		assertEquals(0x03, core.a);
		assertEquals(0x3C, core.memory[0x10]);
	}

	@Test
	void decimalSumCarriesFromSixtyFive() {
		decimal(105, 0x30, 0x34, 0x64, false);
		decimal(105, 0x30, 0x35, 0x65, true);
	}

	@Test
	void decimalSumOfFiftyAndFiftyStaysA0() {
		decimal(105, 0x50, 0x50, 0xA0, true);
		core.carry = false;
		decimal(105, 0x99, 0x01, 0xA0, true);
		core.carry = false;
		decimal(105, 0x99, 0x02, 0x01, true);
	}

	@Test
	void decimalDifferenceCarriesBelowOneHundred() {
		core.carry = true;
		decimal(233, 0x10, 0x20, 0x90, true);
		core.carry = true;
		decimal(233, 0x70, 0x05, 0x65, false);
	}

	@Test
	void decimalIsOnlyForEightBits() {
		core.decimal = true;
		core.shortA = false;
		core.a = 0x99;
		run(105, 1, 0);
		assertEquals(0x9A, core.a);
	}

	@Test
	void indexLoadTakesNegativeFromTheAccumulatorWidth() {
		core.shortX = false;
		run(162, 0x00, 0x80);
		assertEquals(0x8000, core.x);
		assertFalse(core.negative);
	}

	@Test
	void negativeBusByteSpoilsTheHighHalf() {
		core.shortA = false;
		window(0x300);
		bus.answer = -128;
		run(173, 0x10, 0x03);
		assertEquals(-128, core.a);
		assertEquals(List.of("find 1", "read 16", "read 17"), bus.asked);
	}

	@Test
	void negativeBusByteAsOpcodeDoesNothing() {
		window(PROGRAM);
		core.x = 1;
		bus.answer = (byte) 232;
		run(0);
		assertEquals(1, core.x);
		assertEquals(PROGRAM + 1, core.pc);
	}

	@Test
	void absentDeviceReadsZeroAndTheInstructionEnds() {
		window(0x300);
		bus.present = false;
		core.a = 5;
		run(173, 0x10, 0x03);
		assertEquals(0, core.a);
		assertTrue(core.zero && core.timedOut);
		assertEquals(PROGRAM + 3, core.pc);
		core.shortA = false;
		run(141, 0x10, 0x03);
		assertNull(core.device);
		assertEquals(List.of("find 1", "find 1", "find 1"), bus.asked, "each access after a failure asks again");
	}
}
