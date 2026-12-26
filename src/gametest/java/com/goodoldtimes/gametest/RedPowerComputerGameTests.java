package com.goodoldtimes.gametest;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.CpuBlockEntity;
import com.goodoldtimes.redpower.RedPowerControl;
import com.goodoldtimes.redpower.control.CpuBus;
import com.goodoldtimes.redpower.control.CpuCore;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;

/** The computer in the world: the processor, its bus and its memory. The programs are written straight into the memory. */
public final class RedPowerComputerGameTests {
	private static final BlockPos PROCESSOR = new BlockPos(1, 1, 1);
	/** Fields of the core that last one tick and are not saved. */
	private static final Set<String> OF_THE_TICK = Set.of("device", "timedOut", "waiting");
	/** Adds 3 to A, keeps it at 16, counts in X, and starts over. */
	private static final int[] COUNTING = {0x69, 3, 0x85, 16, 0xE8, 0x4C, 0x00, 0x04};
	private static final int HALT = 0xDB;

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
