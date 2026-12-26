package com.goodoldtimes.gametest;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.CpuBlockEntity;
import com.goodoldtimes.redpower.RedPowerControl;
import com.goodoldtimes.redpower.WireWorld;
import com.goodoldtimes.redpower.control.CpuBus;
import com.goodoldtimes.redpower.control.CpuCore;
import com.goodoldtimes.redpower.wiring.SignalEngine;
import com.goodoldtimes.redpower.wiring.WireKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;

/** The computer in the world: the processor, its bus and its memory. The programs are written straight into the memory. */
public final class RedPowerComputerGameTests {
	static {
		RedPowerWireKit.register();
	}

	private static final BlockPos PROCESSOR = new BlockPos(1, 1, 1);
	/** Fields of the core that last one tick and are not saved. */
	private static final Set<String> OF_THE_TICK = Set.of("device", "timedOut", "waiting");
	/** Adds 3 to A, keeps it at 16, counts in X, and starts over. */
	private static final int[] COUNTING = {0x69, 3, 0x85, 16, 0xE8, 0x4C, 0x00, 0x04};
	private static final int HALT = 0xDB;

	/** Where the programs below see the device. */
	private static final int BUS = 0x0300;
	private static final int DEVICE_WINDOW = 0x0800;
	private static final int DEVICE_ADDRESS = 5;
	/** Copies the first register of the device to 16 and halts. */
	private static final int[] READING = {0xAD, 0x00, 0x03, 0x85, 16, HALT};
	/** The same, over and over. */
	private static final int[] READING_ON = {0xAD, 0x00, 0x03, 0x85, 16, 0x4C, 0x00, 0x04};

	/** Nothing around the processor. */
	private static final CpuBus ALONE = new CpuBus() {
		@Override
		public @Nullable Device find(int address) {
			return null;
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
		}
	};

	/** A processor just placed is halted with the two addresses of the screen, and a reload in the middle of a program changes nothing. */
	@GameTest
	public void processorIsPlacedAndSaved(GameTestHelper helper) {
		CpuBlockEntity processor = processor(helper, PROCESSOR);
		CpuCore core = processor.core();
		helper.assertFalse(core.running(), "a processor just placed runs");
		helper.assertValueEqual((int) core.memory[0], 2, "address of the disk");
		helper.assertValueEqual((int) core.memory[1], 1, "address of the monitor");
		program(core, COUNTING);
		run(core, 50);
		// Wider than the original kept.
		core.d = 0x12345;
		core.i = -7;
		core.b = 0x1FF;
		core.debt = 4321;
		core.busEnabled = true;
		core.busBase = 0xF000;
		core.deviceAddress = 9;
		core.windowEnabled = true;
		core.windowBase = 0x0300;
		processor.address(77);

		CpuBlockEntity again = reloaded(helper, processor);
		helper.assertValueEqual(again.address(), 77, "address on the bus");
		same(helper, core, again.core());
		core.busEnabled = false;
		again.core().busEnabled = false;
		run(core, 50);
		run(again.core(), 50);
		same(helper, core, again.core());
		helper.succeed();
	}

	/** With no program the processor is halted; started, it runs over what it finds. */
	@GameTest
	public void processorWithNoBootImageHaltsAndDoesNotCrash(GameTestHelper helper) {
		CpuCore core = processor(helper, PROCESSOR).core();
		core.coldBoot(new byte[0]);
		helper.assertFalse(core.running(), "it runs with no program");
		core.warmBoot();
		helper.runAfterDelay(3, () -> {
			helper.assertTrue(core.running(), "it stopped by itself");
			helper.assertTrue(core.pc != CpuCore.BOOT_PROGRAM, "it did not run");
			core.halt();
			helper.succeed();
		});
	}

	/** The halt instruction puts fire in the air above the processor, and changes nothing else there. */
	@GameTest
	public void haltInstructionLightsAFireAbove(GameTestHelper helper) {
		BlockPos covered = PROCESSOR.offset(3, 0, 0);
		helper.setBlock(covered.above(), Blocks.STONE);
		CpuCore open = started(helper, PROCESSOR, HALT);
		CpuCore under = started(helper, covered, HALT);
		helper.runAfterDelay(2, () -> {
			helper.assertFalse(open.running(), "the open one still runs");
			helper.assertFalse(under.running(), "the covered one still runs");
			helper.assertBlockPresent(Blocks.FIRE, PROCESSOR.above());
			helper.assertBlockPresent(Blocks.STONE, covered.above());
			helper.setBlock(PROCESSOR.above(), Blocks.AIR);
			helper.succeed();
		});
	}

	/** A ribbon cable on the floor joins the processor beside it, placed before it or after; a red alloy wire does not. */
	@GameTest
	public void ribbonCableJoinsAProcessor(GameTestHelper helper) {
		BlockPos before = PROCESSOR.east();
		BlockPos after = PROCESSOR.south();
		BlockPos red = PROCESSOR.north();
		cable(helper, before);
		RedPowerWireKit.onStone(helper, red, WireKind.RED_ALLOY, RedPowerWireKit.NO_COLOUR);
		processor(helper, PROCESSOR);
		cable(helper, after);
		helper.assertValueEqual(joined(helper, before), RedPowerWireKit.edge(Direction.DOWN, Direction.WEST), "the cable placed before");
		helper.assertValueEqual(joined(helper, after), RedPowerWireKit.edge(Direction.DOWN, Direction.NORTH), "the cable placed after");
		helper.assertValueEqual(joined(helper, red), 0, "the red alloy wire");
		helper.setBlock(PROCESSOR, Blocks.AIR);
		helper.assertValueEqual(joined(helper, before), 0, "the cable once the processor is gone");
		helper.succeed();
	}

	/** A program reads a byte of another processor at the end of three cables. */
	@GameTest
	public void deviceThreeCablesAwayAnswers(GameTestHelper helper) {
		for (int i = 1; i <= 3; i++) {
			cable(helper, PROCESSOR.east(i));
		}
		device(helper, PROCESSOR.east(4), 42);
		CpuCore core = started(helper, PROCESSOR, READING);
		openBus(core, DEVICE_ADDRESS);
		helper.runAfterDelay(2, () -> {
			helper.assertFalse(core.running(), "the program did not end");
			helper.assertValueEqual((int) core.memory[16], 42, "the byte of the device");
			helper.succeed();
		});
	}

	/** Two parts that touch need no cable. */
	@GameTest
	public void deviceTouchingTheProcessorNeedsNoCable(GameTestHelper helper) {
		device(helper, PROCESSOR.above(), 43);
		CpuCore core = started(helper, PROCESSOR, READING);
		openBus(core, DEVICE_ADDRESS);
		helper.runAfterDelay(2, () -> {
			helper.assertValueEqual((int) core.memory[16], 43, "the byte of the device");
			helper.succeed();
		});
	}

	/** With the cable cut nothing answers: the program reads 0 and rests until the next tick; mended, it goes on. */
	@GameTest
	public void cutCableStopsTheAnswer(GameTestHelper helper) {
		for (int i = 1; i <= 3; i++) {
			cable(helper, PROCESSOR.east(i));
		}
		CpuCore device = device(helper, PROCESSOR.east(4), 44);
		CpuCore core = started(helper, PROCESSOR, READING_ON);
		openBus(core, DEVICE_ADDRESS);
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					helper.assertValueEqual((int) core.memory[16], 44, "the byte of the device");
					helper.setBlock(PROCESSOR.east(2), Blocks.AIR);
				})
				.thenExecuteAfter(2, () -> {
					helper.assertValueEqual((int) core.memory[16], 0, "the byte with the cable cut");
					helper.assertTrue(core.running(), "the processor stopped");
					helper.assertTrue(core.timedOut, "the tick did not end at the read");
					device.memory[DEVICE_WINDOW] = 45;
					cable(helper, PROCESSOR.east(2));
				})
				.thenExecuteAfter(2, () -> {
					helper.assertValueEqual((int) core.memory[16], 45, "the byte with the cable mended");
					core.halt();
				})
				.thenSucceed();
	}

	private static void cable(GameTestHelper helper, BlockPos pos) {
		RedPowerWireKit.onStone(helper, pos, WireKind.RIBBON, RedPowerWireKit.NO_COLOUR);
	}

	/** The places on which the wire of a cell is joined straight. */
	private static int joined(GameTestHelper helper, BlockPos pos) {
		return SignalEngine.joined(WireWorld.of(helper.getLevel()), WireWorld.cell(helper.absolutePos(pos)));
	}

	/**
	 * A halted processor that shows one byte in the first register of its window. Not at address 0: along a cable a
	 * processor meets itself there first.
	 */
	private static CpuCore device(GameTestHelper helper, BlockPos pos, int shown) {
		CpuBlockEntity processor = processor(helper, pos);
		processor.address(DEVICE_ADDRESS);
		CpuCore core = processor.core();
		core.windowEnabled = true;
		core.windowBase = DEVICE_WINDOW;
		core.memory[DEVICE_WINDOW] = (byte) shown;
		return core;
	}

	/** Shows the registers of a device from {@link #BUS} on. */
	private static void openBus(CpuCore core, int address) {
		core.busEnabled = true;
		core.busBase = BUS;
		core.deviceAddress = address;
	}

	private static CpuBlockEntity processor(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, RedPowerControl.REDPOWER_CPU);
		return helper.getBlockEntity(pos, CpuBlockEntity.class);
	}

	/** Puts a program where a cold boot puts its own. */
	private static void program(CpuCore core, int... bytes) {
		for (int i = 0; i < bytes.length; i++) {
			core.memory[CpuCore.BOOT_PROGRAM + i] = (byte) bytes[i];
		}
	}

	/** A processor placed with a program, which runs from the next tick on. */
	private static CpuCore started(GameTestHelper helper, BlockPos pos, int... bytes) {
		CpuCore core = processor(helper, pos).core();
		program(core, bytes);
		core.warmBoot();
		return core;
	}

	private static void run(CpuCore core, int instructions) {
		for (int i = 0; i < instructions; i++) {
			core.step(ALONE);
		}
	}

	/** Another block entity of the same place, loaded from what this one saves. */
	private static <T extends BlockEntity> T reloaded(GameTestHelper helper, T entity) {
		CompoundTag saved = entity.saveWithoutMetadata(helper.getLevel().registryAccess());
		@SuppressWarnings("unchecked")
		T again = (T) entity.getType().create(entity.getBlockPos(), entity.getBlockState());
		again.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		return again;
	}

	/** Every public field of two cores, but for those of the tick. */
	private static void same(GameTestHelper helper, CpuCore expected, CpuCore actual) {
		helper.assertTrue(Arrays.equals(expected.memory, actual.memory), "the memory differs");
		for (Field field : CpuCore.class.getFields()) {
			if (Modifier.isStatic(field.getModifiers()) || field.getType().isArray() || OF_THE_TICK.contains(field.getName())) {
				continue;
			}
			try {
				helper.assertValueEqual(field.get(actual), field.get(expected), field.getName());
			} catch (IllegalAccessException e) {
				throw new IllegalStateException(e);
			}
		}
	}
}
