package com.goodoldtimes.redpower.control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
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

	@Test
	void immediateBitTestDoesNotInvertZero() {
		core.a = 0x0F;
		core.zero = true;
		run(137, 0x0F);
		assertFalse(core.zero, "they share bits");
		run(137, 0xF0);
		assertTrue(core.zero, "they share none");
	}

	@Test
	void indexStepTakesNegativeFromTheAccumulatorWidth() {
		core.shortX = false;
		core.x = 0x7FFF;
		run(232);
		assertEquals(0x8000, core.x);
		assertFalse(core.negative);
	}

	@Test
	void transferOfYToATakesFlagsFromY() {
		core.shortX = false;
		core.y = 0x8000;
		run(152);
		assertEquals(0, core.a);
		assertTrue(core.negative);
		assertFalse(core.zero);
		core.x = 0x8000;
		run(138);
		assertEquals(0, core.a);
		assertFalse(core.negative);
		assertTrue(core.zero);
	}

	@Test
	void transferOfXToTheReturnStackWithShortXMovesTheStack() {
		core.x = 0x34;
		core.rp = 0x5600;
		run(139);
		assertEquals(0x5634, core.sp);
		assertEquals(0x5600, core.rp);
		core.shortX = false;
		core.x = 0x1234;
		run(139);
		assertEquals(0x1234, core.rp);
	}

	private void emulating() {
		core.emulation = true;
		core.shortA = true;
		core.shortX = true;
	}

	private void assertWide() {
		assertFalse(core.shortA || core.shortX);
	}

	@Test
	void flagsWrittenUnderEmulationMakeTheRegistersWide() {
		core.memory[512] = 0x30;
		emulating();
		run(40);
		assertWide();
		emulating();
		run(194, 0x00);
		assertWide();
		emulating();
		run(226, 0x30);
		assertWide();
		core.memory[512] = 0x30;
		core.memory[513] = 0x34;
		core.memory[514] = 0x12;
		core.sp = 512;
		emulating();
		run(64);
		assertWide();
		assertEquals(0x1234, core.pc);
	}

	@Test
	void flagsOfASaveUnderEmulationComeBackWide() {
		emulating();
		core.flags(core.flags());
		assertWide();
	}

	@Test
	void registerIPassesSixteenBits() {
		core.shortA = false;
		core.shortX = false;
		core.i = 0xFFFF;
		core.memory[0] = 0x12;
		load(66, 220);
		core.step(bus);
		assertEquals(0x12FF, core.a, "the last byte, of a module that is not there, and the first of the memory");
		assertEquals(0x10001, core.i);
		core.step(bus);
		assertEquals(0x10001, core.x);
	}

	@Test
	void busWindowIsTestedOnTheUnmaskedAddress() {
		window(0xFF80);
		bus.answer = 7;
		core.memory[0] = 0x12;
		core.i = 0x10000;
		run(66);
		assertEquals(7, core.a);
		assertEquals(List.of("find 1", "read 128"), bus.asked);
		core.busBase = 0xFE80;
		core.i = 0x10000;
		run(66);
		assertEquals(0x12, core.a, "past the window it wraps to the start of the memory");
	}

	@Test
	void changingTheDeviceAddressEndsTheRunOnlyWithADeviceKept() {
		core.deviceAddress = 1;
		core.a = 2;
		run(239, 0);
		assertFalse(core.timedOut, "none kept");
		assertEquals(2, core.deviceAddress);
		core.device = bus;
		run(239, 0);
		assertFalse(core.timedOut, "the same address");
		core.a = 3;
		run(239, 0);
		assertTrue(core.timedOut);
		assertEquals(3, core.deviceAddress);
	}

	@Test
	void waitAsksForTheNextTick() {
		core.debt = 55;
		run(203);
		assertTrue(core.waiting);
		assertEquals(55, core.debt);
	}

	@Test
	void haltLightsTheFire() {
		core.debt = 55;
		run(219);
		assertEquals(-1, core.debt);
		assertEquals(List.of("fire"), bus.asked);
	}

	@Test
	void clockOwesUpToTheLimit() {
		core.debt = 0;
		load(203, 128, -3);
		assertEquals(1, core.tick(bus));
		assertEquals(999, core.debt);
		assertEquals(2, core.tick(bus));
		assertEquals(1997, core.debt);
		for (int tick = 2; tick < 105; tick++) {
			core.tick(bus);
		}
		assertEquals(99_998, core.debt);
		load(128, -2);
		assertEquals(100_000, core.tick(bus));
		assertEquals(0, core.debt);
		assertEquals(1000, core.tick(bus));
	}

	@Test
	void clockStopsOnTheWait() {
		core.debt = 0;
		load(234, 203, 234);
		assertEquals(2, core.tick(bus));
		assertEquals(PROGRAM + 2, core.pc);
		assertEquals(998, core.debt);
	}

	@Test
	void clockStopsOnAnAbsentDevice() {
		window(0x300);
		bus.present = false;
		core.debt = 0;
		core.a = 5;
		load(234, 234, 173, 0x10, 0x03, 128, -2);
		assertEquals(3, core.tick(bus));
		assertEquals(0, core.a);
		assertEquals(PROGRAM + 5, core.pc);
		assertEquals(997, core.debt);
	}

	@Test
	void clockStopsWhenTheDeviceAddressChanges() {
		window(0x300);
		core.debt = 0;
		load(173, 0x10, 0x03, 169, 2, 239, 0, 128, -2);
		assertEquals(3, core.tick(bus));
		assertEquals(2, core.deviceAddress);
		assertEquals(997, core.debt);
		core.tick(bus);
		assertFalse(core.timedOut, "a new tick forgets it");
	}

	@Test
	void deviceIsSearchedOncePerTick() {
		window(0x300);
		core.debt = 0;
		// 250 turns of two reads, then a wait.
		load(162, 250, 173, 0x10, 0x03, 173, 0x11, 0x03, 202, 208, -9, 203);
		core.tick(bus);
		assertEquals(500, bus.asked.stream().filter(asked -> asked.startsWith("read")).count(), "one tick is enough");
		assertEquals(1, bus.asked.stream().filter("find 1"::equals).count());
		load(173, 0x10, 0x03, 203);
		core.tick(bus);
		assertEquals(2, bus.asked.stream().filter("find 1"::equals).count(), "the next tick asks again");
	}

	@Test
	void haltedClockDoesNothing() {
		load(234, 219);
		core.debt = -1;
		assertEquals(0, core.tick(bus));
		assertEquals(PROGRAM, core.pc);
		core.debt = 0;
		assertEquals(2, core.tick(bus));
		assertEquals(-1, core.debt);
	}

	@Test
	void coldBootLoadsTheImage() {
		byte[] image = new byte[300];
		Arrays.fill(image, (byte) 7);
		Arrays.fill(core.memory, (byte) 9);
		core.debt = 40;
		core.diskAddress = 12;
		core.consoleAddress = 200;
		core.busBase = 0x300;
		core.busEnabled = true;
		core.i = 77;
		core.b = 3;
		core.pc = 5;
		core.coldBoot(image);
		assertEquals(12, core.memory[0]);
		assertEquals((byte) 200, core.memory[1]);
		assertEquals(9, core.memory[1023]);
		assertEquals(7, core.memory[1024]);
		assertEquals(7, core.memory[1279]);
		assertEquals(9, core.memory[1280], "256 bytes of the image, and the rest of the memory as it was");
		assertEquals(List.of(1024, 0x200, 0x300, 0x2000, 0x2000, -1),
				List.of(core.pc, core.sp, core.rp, core.startAddress, core.breakAddress, core.debt));
		assertTrue(core.emulation && core.shortA && core.shortX);
		assertEquals(List.of(0x300, true, 77, 3), List.of(core.busBase, core.busEnabled, core.i, core.b), "the memory map is not reset");
	}

	@Test
	void warmBootGoesOnFromAHaltAndRestartsARun() {
		core.pc = 1234;
		core.sp = 99;
		core.startAddress = 0x2000;
		core.debt = -1;
		core.warmBoot();
		assertEquals(List.of(1234, 99, 0), List.of(core.pc, core.sp, core.debt));
		core.debt = 500;
		core.warmBoot();
		assertEquals(List.of(0x2000, 0x200, 0), List.of(core.pc, core.sp, core.debt));
	}

	@Test
	void processorAnswersTheBusFromPlainMemory() {
		core.memory[0x310] = 42;
		core.windowBase = 0x300;
		assertEquals(0, core.windowRead(bus, 0x10), "the window is closed");
		core.windowEnabled = true;
		window(0x300);
		assertEquals(42, core.windowRead(bus, 0x10));
		core.windowWrite(bus, 0x10, 43);
		assertEquals(43, core.memory[0x310]);
		assertEquals(List.of(), bus.asked);
	}
}
