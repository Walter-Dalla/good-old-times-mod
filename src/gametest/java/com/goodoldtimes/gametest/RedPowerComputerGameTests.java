package com.goodoldtimes.gametest;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.goodoldtimes.redpower.BackplaneBlock;
import com.goodoldtimes.redpower.BackplaneBlockEntity;
import com.goodoldtimes.redpower.BusDevice;
import com.goodoldtimes.redpower.BusIdMenu;
import com.goodoldtimes.redpower.BusLevel;
import com.goodoldtimes.redpower.ControlImages;
import com.goodoldtimes.redpower.CpuBlockEntity;
import com.goodoldtimes.redpower.CpuMenu;
import com.goodoldtimes.redpower.DisplayBlockEntity;
import com.goodoldtimes.redpower.DisplayMenu;
import com.goodoldtimes.redpower.DisplayPayloads;
import com.goodoldtimes.redpower.ExpanderBlockEntity;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.RedPowerControl;
import com.goodoldtimes.redpower.RedPowerDisks;
import com.goodoldtimes.redpower.RedPowerHandTools;
import com.goodoldtimes.redpower.WireWorld;
import com.goodoldtimes.redpower.control.CpuBus;
import com.goodoldtimes.redpower.control.CpuCore;
import com.goodoldtimes.redpower.control.DisplayRule;
import com.goodoldtimes.redpower.wiring.SignalEngine;
import com.goodoldtimes.redpower.wiring.WireKind;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.impl.networking.RegistrationPayload;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/** The computer in the world: the processor, its bus and its memory. The programs are written straight into the memory. */
public final class RedPowerComputerGameTests {
	static {
		RedPowerWireKit.register();
		RedPowerMicroKit.register();
	}

	private static final BlockPos PROCESSOR = new BlockPos(1, 1, 1);
	/** Fields of the core that last one tick and are not saved. */
	private static final Set<String> OF_THE_TICK = Set.of("device", "timedOut", "waiting");
	/** Adds 3 to A, keeps it at 16, counts in X, and starts over. */
	private static final int[] COUNTING = {0x69, 3, 0x85, 16, 0xE8, 0x4C, 0x00, 0x04};
	/** The same with A 16 bits wide, which takes two bytes to add. */
	private static final int[] COUNTING_WIDE = {0x69, 3, 0, 0x85, 16, 0xE8, 0x4C, 0x00, 0x04};
	private static final int HALT = 0xDB;

	/** Where the programs below see the device. */
	private static final int BUS = 0x0300;
	private static final int DEVICE_WINDOW = 0x0800;
	private static final int DEVICE_ADDRESS = 5;
	/** Copies the first register of the device to 16 and halts. */
	private static final int[] READING = {0xAD, 0x00, 0x03, 0x85, 16, HALT};
	/** The same, over and over. */
	private static final int[] READING_ON = {0xAD, 0x00, 0x03, 0x85, 16, 0x4C, 0x00, 0x04};

	/** Puts 77 at 5 of the first two banks, copies both places to 16 and 17, and halts. */
	private static final int[] STORING = {0xA9, 77, 0x8D, 0x05, 0x20, 0x8D, 0x05, 0x40, 0xAD, 0x05, 0x20, 0x85, 16, 0xAD, 0x05, 0x40, 0x85, 17, HALT};
	/** Copies place 5 of the first bank to 16 and halts. */
	private static final int[] READING_MODULE = {0xAD, 0x05, 0x20, 0x85, 16, HALT};

	/** Reads the device and the last module, over and over. */
	private static final int[] READING_BOTH = {0xAD, 0x00, 0x03, 0xAD, 0x05, 0xE0, 0x4C, 0x00, 0x04};
	/** The most instructions a processor may owe. */
	private static final int MOST_OWED = 100_000;
	private static final int MEASURES = 20;
	private static final double RUNAWAY_MILLIS = 500;

	/** Chooses row 3 of the monitor, writes "HI" at its start and halts. */
	private static final int[] GREETING = {0xA9, 3, 0x8D, 0x00, 0x03, 0xA9, 'H', 0x8D, 0x10, 0x03, 0xA9, 'I', 0x8D, 0x11, 0x03, HALT};
	private static final int MONITOR_ADDRESS = 1;

	/** Asks the expander for channels 1 and 16, one byte each, and halts. */
	private static final int[] LIGHTING = {0xA9, 0x01, 0x8D, 0x02, 0x03, 0xA9, 0x80, 0x8D, 0x03, 0x03, HALT};
	/** Copies the two bytes of the inputs to 16 and 17, over and over. */
	private static final int[] READING_INPUTS = {0xAD, 0x00, 0x03, 0x85, 16, 0xAD, 0x01, 0x03, 0x85, 17, 0x4C, 0x00, 0x04};
	private static final int EXPANDER_ADDRESS = 3;
	private static final int WHITE = 0;
	private static final int BLACK = 15;

	private static final Logger LOGGER = LoggerFactory.getLogger(RedPowerComputerGameTests.class);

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
		// A missing key gives emulation with 16-bit registers, which neither of the two is.
		savedInTheMiddle(helper, processor, true);
		savedInTheMiddle(helper, processor, false);
		helper.succeed();
	}

	/** With no program the processor is halted; started, it runs over what it finds. */
	@GameTest
	public void processorWithNoBootImageHaltsAndDoesNotCrash(GameTestHelper helper) {
		CpuCore core = processor(helper, PROCESSOR).core();
		core.coldBoot(new byte[0]);
		// The image of the data pack, which the placing loaded.
		Arrays.fill(core.memory, CpuCore.BOOT_PROGRAM, CpuCore.BOOT_PROGRAM + CpuCore.BOOT_LENGTH, (byte) 0);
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

	/** A module in the first backplane is the 8 KiB after the processor's own; the empty one after it keeps nothing and reads 255. */
	@GameTest
	public void memoryModuleExtendsTheProcessor(GameTestHelper helper) {
		row(helper, 2);
		BlockPos first = PROCESSOR.east();
		setModule(helper, first, true);
		CpuCore core = helper.getBlockEntity(PROCESSOR, CpuBlockEntity.class).core();
		program(core, STORING);
		core.warmBoot();
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					helper.assertFalse(core.running(), "the program did not end");
					helper.assertValueEqual((int) core.memory[16], 77, "the byte in the module");
					helper.assertValueEqual(core.memory[17] & 0xFF, 255, "the byte in the empty backplane");
					setModule(helper, first, false);
					again(core, READING_MODULE);
				})
				.thenExecuteAfter(2, () -> {
					helper.assertValueEqual(core.memory[16] & 0xFF, 255, "the byte with the module taken out");
					setModule(helper, first, true);
					again(core, READING_MODULE);
				})
				.thenExecuteAfter(2, () -> helper.assertValueEqual((int) core.memory[16], 0, "the byte of a new module"))
				.thenSucceed();
	}

	/**
	 * A player builds the row: only behind the processor, only seven, a module only into a backplane. The module comes out
	 * alone, and without its floor a backplane falls with all that are behind it.
	 */
	@GameTest
	public void backplaneNeedsTheProcessorRow(GameTestHelper helper) {
		BlockPos start = new BlockPos(0, 1, 1);
		for (int x = 0; x <= 8; x++) {
			helper.setBlock(start.offset(x, -1, 0), Blocks.STONE);
		}
		// The eighth place is in the wall around the structure.
		BlockPos eighth = start.east(8);
		BlockState wall = helper.getBlockState(eighth);
		helper.setBlock(eighth, Blocks.AIR);
		helper.runBeforeTestEnd(() -> {
			helper.setBlock(eighth, wall);
			helper.setBlock(eighth.below(), wall);
		});
		helper.setBlock(start.offset(0, -1, 4), Blocks.STONE);
		helper.setBlock(start, facingWest(RedPowerControl.REDPOWER_CPU.defaultBlockState()));
		ServerPlayer player = RedPowerMicroKit.player(helper, GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new Vec3(4.5, 1.0, 5.5)));
		ItemStack plates = new ItemStack(RedPowerControl.BACKPLANE_ITEM, 10);

		onFloor(helper, player, plates, start.offset(0, 0, 4));
		helper.assertBlockPresent(Blocks.AIR, start.offset(0, 0, 4));
		onFloor(helper, player, plates, start.east(2));
		helper.assertBlockPresent(Blocks.AIR, start.east(2));
		for (int x = 1; x <= 8; x++) {
			onFloor(helper, player, plates, start.east(x));
		}
		for (int x = 1; x <= 7; x++) {
			helper.assertTrue(helper.getBlockState(start.east(x)).equals(facingWest(RedPowerControl.BACKPLANE.defaultBlockState())), "no backplane at " + x);
		}
		helper.assertBlockPresent(Blocks.AIR, eighth);
		helper.assertValueEqual(plates.getCount(), 3, "backplanes left");

		ItemStack modules = new ItemStack(RedPowerControl.RAM_MODULE, 3);
		onFloor(helper, player, modules, start.south(4));
		onFloor(helper, player, modules, start.east(3).above());
		onFloor(helper, player, modules, start.east(3).above());
		helper.assertValueEqual(modules.getCount(), 2, "modules left");
		helper.assertTrue(hasModule(helper, start.east(3)), "the module did not go in");
		player.gameMode.destroyBlock(helper.absolutePos(start.east(3)));
		helper.assertTrue(helper.getBlockState(start.east(3)).is(RedPowerControl.BACKPLANE), "the backplane went with its module");
		helper.assertFalse(hasModule(helper, start.east(3)), "the module stayed");
		helper.assertValueEqual(dropped(helper, RedPowerControl.RAM_MODULE), 1, "modules on the ground");

		setModule(helper, start.east(5), true);
		helper.setBlock(start.offset(4, -1, 0), Blocks.AIR);
		for (int x = 1; x <= 7; x++) {
			helper.assertValueEqual(helper.getBlockState(start.east(x)).is(RedPowerControl.BACKPLANE), x < 4, "a backplane at " + x);
		}
		helper.assertValueEqual(dropped(helper, RedPowerControl.BACKPLANE_ITEM), 4, "backplanes on the ground");
		helper.assertValueEqual(dropped(helper, RedPowerControl.RAM_MODULE), 2, "modules on the ground after the fall");
		helper.succeed();
	}

	/** A microblock host is a floor while its upper cover holds things up: a full one, not of glass. */
	@GameTest
	public void backplaneRestsOnACoveredTop(GameTestHelper helper) {
		helper.setBlock(PROCESSOR, facingWest(RedPowerControl.REDPOWER_CPU.defaultBlockState()));
		BlockPos behind = PROCESSOR.east();
		int top = Direction.UP.get3DDataValue();
		MicroHostBlockEntity floor = RedPowerMicroKit.put(helper, behind.below(), Direction.DOWN.get3DDataValue(), RedPowerMicroKit.part("cover_1", "stone"));
		ServerPlayer player = RedPowerMicroKit.player(helper, GameType.SURVIVAL);
		ItemStack plates = new ItemStack(RedPowerControl.BACKPLANE_ITEM, 2);
		onFloor(helper, player, plates, behind);
		helper.assertBlockPresent(Blocks.AIR, behind);
		for (String[] refused : new String[][] {{"cover_1", "glass"}, {"hollow_1", "stone"}}) {
			helper.assertTrue(floor.add(top, RedPowerMicroKit.part(refused[0], refused[1])), "the cover did not fit");
			onFloor(helper, player, plates, behind);
			helper.assertBlockPresent(Blocks.AIR, behind);
			floor.remove(top);
		}

		helper.assertTrue(floor.add(top, RedPowerMicroKit.part("cover_1", "stone")), "the cover did not fit");
		onFloor(helper, player, plates, behind);
		helper.assertBlockPresent(RedPowerControl.BACKPLANE, behind);
		helper.assertValueEqual(plates.getCount(), 1, "backplanes left");
		helper.setBlock(behind.above(), Blocks.STONE);
		helper.assertBlockPresent(RedPowerControl.BACKPLANE, behind);
		floor.remove(top);
		helper.assertBlockPresent(Blocks.AIR, behind);
		helper.assertValueEqual(dropped(helper, RedPowerControl.BACKPLANE_ITEM), 1, "backplanes on the ground");
		helper.succeed();
	}

	/** What a program wrote into a module is there after a reload. */
	@GameTest
	public void moduleKeepsItsBytesAcrossAReload(GameTestHelper helper) {
		row(helper, 1);
		BlockPos first = PROCESSOR.east();
		setModule(helper, first, true);
		CpuCore core = helper.getBlockEntity(PROCESSOR, CpuBlockEntity.class).core();
		program(core, STORING);
		core.warmBoot();
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					helper.getLevel().setBlockEntity(reloaded(helper, helper.getBlockEntity(first, BackplaneBlockEntity.class)));
					core.memory[16] = 0;
					again(core, READING_MODULE);
				})
				.thenExecuteAfter(2, () -> helper.assertValueEqual((int) core.memory[16], 77, "the byte in the module"))
				.thenSucceed();
	}

	/**
	 * What the heaviest tick costs: all the instructions a processor may owe, with seven modules and its device at the end
	 * of thirty cables. The numbers go to the log; only a runaway fails.
	 */
	@GameTest
	public void catchUpCostIsMeasured(GameTestHelper helper) {
		BlockPos start = new BlockPos(0, 1, 0);
		helper.setBlock(start, facingWest(RedPowerControl.REDPOWER_CPU.defaultBlockState()));
		for (int i = 1; i <= BackplaneBlock.LONGEST_ROW; i++) {
			helper.setBlock(start.east(i).below(), Blocks.STONE);
			helper.setBlock(start.east(i), facingWest(RedPowerControl.BACKPLANE.defaultBlockState()).setValue(BackplaneBlock.MODULE, true));
		}
		List<BlockPos> line = snake();
		helper.assertValueEqual(line.size(), 30, "cables");
		line.forEach(pos -> cable(helper, pos));
		BlockPos end = new BlockPos(4, 1, 7);
		device(helper, end, 46);

		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(start);
		CpuBlockEntity processor = helper.getBlockEntity(start, CpuBlockEntity.class);
		CpuCore core = processor.core();
		program(core, READING_BOTH);
		openBus(core, DEVICE_ADDRESS);
		BlockEntityTicker<CpuBlockEntity> ticker = processor.getBlockState().getTicker(level, RedPowerControl.CPU_ENTITY);
		double[] ticks = new double[MEASURES];
		for (int i = 0; i < MEASURES; i++) {
			core.debt = MOST_OWED;
			long before = System.nanoTime();
			ticker.tick(level, at, processor.getBlockState(), processor);
			ticks[i] = millis(before);
			helper.assertValueEqual(core.debt, 0, "instructions left");
		}
		core.halt();
		helper.assertTrue(core.device != null, "the device did not answer");

		double[] searches = new double[MEASURES];
		for (int i = 0; i < MEASURES; i++) {
			long before = System.nanoTime();
			BusDevice found = BusLevel.find(level, at, DEVICE_ADDRESS);
			searches[i] = millis(before);
			helper.assertTrue(found == helper.getBlockEntity(end, CpuBlockEntity.class), "the search found something else");
		}
		LOGGER.info("computer cost: a tick of {} instructions, first {} ms, best {} ms; a search over {} cables, first {} ms, best {} ms",
				MOST_OWED, ticks[0], Arrays.stream(ticks).min().orElseThrow(), line.size(), searches[0], Arrays.stream(searches).min().orElseThrow());
		helper.assertTrue(ticks[0] < RUNAWAY_MILLIS, "a tick took " + ticks[0] + " ms");
		helper.succeed();
	}

	/** A program finds a monitor just placed at its address, beside the processor and along a cable, and writes on its screen. */
	@GameTest
	public void processorWritesToTheMonitor(GameTestHelper helper) {
		DisplayBlockEntity beside = monitor(helper, PROCESSOR.above());
		CpuCore core = started(helper, PROCESSOR, GREETING);
		openBus(core, MONITOR_ADDRESS);
		BlockPos other = PROCESSOR.south(3);
		cable(helper, other.east());
		DisplayBlockEntity along = monitor(helper, other.east(2));
		CpuCore second = started(helper, other, GREETING);
		openBus(second, MONITOR_ADDRESS);
		helper.assertValueEqual(joined(helper, other.east()),
				RedPowerWireKit.edge(Direction.DOWN, Direction.WEST) | RedPowerWireKit.edge(Direction.DOWN, Direction.EAST), "the sides the cable joins");
		helper.runAfterDelay(2, () -> {
			helper.assertFalse(core.running() || second.running(), "a program did not end");
			for (DisplayBlockEntity monitor : List.of(beside, along)) {
				helper.assertValueEqual(text(monitor.rule(), 3).strip(), "HI", "row 3");
				helper.assertValueEqual(text(monitor.rule(), 0).strip(), "", "row 0");
			}
			// The halt instruction lights one.
			helper.setBlock(other.above(), Blocks.AIR);
			helper.succeed();
		});
	}

	/** Screen, registers, keys and address are saved, and an operation asked for before the reload is done after it. */
	@GameTest
	public void monitorKeepsItsScreenAcrossAReload(GameTestHelper helper) {
		DisplayBlockEntity monitor = monitor(helper, PROCESSOR);
		DisplayRule rule = monitor.rule();
		monitor.address(200);
		for (int register = 0; register < DisplayRule.REGISTERS; register++) {
			if (register != DisplayRule.BLIT && register != DisplayRule.KEY) {
				monitor.write(register, register + 1);
			}
		}
		for (int column = 0; column < DisplayRule.COLUMNS; column++) {
			monitor.write(DisplayRule.WINDOW + column, 100 + column);
		}
		monitor.key((byte) 'k');
		monitor.key((byte) 200);
		monitor.write(DisplayRule.BLIT, DisplayRule.FILL);

		DisplayBlockEntity again = reloaded(helper, monitor);
		helper.assertValueEqual(again.address(), 200, "address on the bus");
		sameScreen(helper, rule, again.rule());
		helper.getLevel().setBlockEntity(again);
		helper.runAfterDelay(2, () -> {
			helper.assertValueEqual(again.read(DisplayRule.BLIT), 0, "the operation after the reload");
			rule.tick();
			sameScreen(helper, rule, again.rule());
			helper.succeed();
		});
	}

	/** A click opens the screen and shows it whole; a key typed there is the next one a program reads. */
	@GameTest
	public void keySentByThePlayerReachesTheKeyBuffer(GameTestHelper helper) {
		DisplayBlockEntity monitor = monitor(helper, PROCESSOR);
		monitor.write(DisplayRule.WINDOW, 'A');
		EmbeddedChannel sent = new EmbeddedChannel();
		ServerPlayer player = viewer(helper, sent);
		DisplayMenu menu = open(helper, player, PROCESSOR);
		List<DisplayPayloads.Rows> shown = sentRows(sent);
		helper.assertValueEqual(shown.size(), 1, "payloads at the opening");
		helper.assertValueEqual(rowNumbers(shown.getFirst()).size(), DisplayRule.ROWS, "rows at the opening");
		type(player, menu.containerId, 'x');
		type(player, menu.containerId, 13);
		helper.assertValueEqual(monitor.read(DisplayRule.KEY_WRITE), 2, "keys in the ring");
		helper.assertValueEqual(monitor.read(DisplayRule.KEY), (int) 'x', "the first key");
		monitor.write(DisplayRule.KEY_READ, 1);
		helper.assertValueEqual(monitor.read(DisplayRule.KEY), 13, "the second key");
		helper.succeed();
	}

	/** No menu, the menu of another monitor, a player who went away, a monitor that is gone: the key goes nowhere. */
	@GameTest
	public void keyFromAPlayerWithoutTheMenuIsDropped(GameTestHelper helper) {
		DisplayBlockEntity monitor = monitor(helper, PROCESSOR);
		DisplayBlockEntity other = monitor(helper, PROCESSOR.east(2));
		ServerPlayer player = viewer(helper, new EmbeddedChannel());
		type(player, player.containerMenu.containerId, 'a');
		DisplayMenu first = open(helper, player, PROCESSOR);
		DisplayMenu second = open(helper, player, PROCESSOR.east(2));
		type(player, first.containerId, 'b');
		helper.assertValueEqual(monitor.read(DisplayRule.KEY_WRITE) + other.read(DisplayRule.KEY_WRITE), 0, "keys taken");
		Vec3 near = player.position();
		player.snapTo(near.add(0, 20, 0));
		type(player, second.containerId, 'c');
		helper.assertValueEqual(other.read(DisplayRule.KEY_WRITE), 0, "keys taken from afar");
		player.snapTo(near);
		type(player, second.containerId, 'd');
		helper.assertValueEqual(other.read(DisplayRule.KEY_WRITE), 1, "keys taken from beside it");
		helper.setBlock(PROCESSOR.east(2), Blocks.AIR);
		type(player, second.containerId, 'e');
		helper.assertValueEqual(other.read(DisplayRule.KEY_WRITE), 1, "keys taken by a monitor that is gone");
		helper.succeed();
	}

	/** After the opening each tick sends the rows that changed and the cursor, and nothing when nothing did. */
	@GameTest
	public void onlyChangedRowsAreSent(GameTestHelper helper) {
		DisplayBlockEntity monitor = monitor(helper, PROCESSOR);
		EmbeddedChannel sent = new EmbeddedChannel();
		ServerPlayer player = viewer(helper, sent);
		DisplayMenu menu = open(helper, player, PROCESSOR);
		sent.outboundMessages().clear();
		menu.broadcastChanges();
		helper.assertValueEqual(sentRows(sent).size(), 0, "payloads with nothing new");

		monitor.write(DisplayRule.ROW, 7);
		monitor.write(DisplayRule.WINDOW + 2, 200);
		menu.broadcastChanges();
		List<DisplayPayloads.Rows> rows = sentRows(sent);
		helper.assertValueEqual(rows.size(), 1, "payloads after a row changed");
		helper.assertValueEqual(rowNumbers(rows.getFirst()), List.of(7), "the rows of the payload");

		sent.outboundMessages().clear();
		monitor.write(DisplayRule.CURSOR_COLUMN, 40);
		menu.broadcastChanges();
		List<DisplayPayloads.Rows> cursor = sentRows(sent);
		helper.assertValueEqual(cursor.size(), 1, "payloads after the cursor moved");
		helper.assertValueEqual(rowNumbers(cursor.getFirst()), List.of(), "the rows with the cursor");

		DisplayMenu client = DisplayMenu.client(menu.containerId, player.getInventory());
		client.show(overTheWire(rows.getFirst()));
		client.show(overTheWire(cursor.getFirst()));
		helper.assertValueEqual(client.character(2, 7), 200, "the character on the client");
		helper.assertValueEqual(client.character(2, 6), (int) ' ', "a cell not sent");
		helper.assertTrue(client.isCursor(40, 0), "the cursor on the client");
		helper.succeed();
	}

	/** The third button loads the boot program with the addresses of the screen and leaves the processor halted; the first starts it. */
	@GameTest
	public void resetBootsTheProcessorAgain(GameTestHelper helper) {
		CpuCore core = started(helper, PROCESSOR, COUNTING);
		ServerPlayer player = viewer(helper, new EmbeddedChannel());
		CpuMenu menu = openProcessor(helper, player, PROCESSOR);
		helper.assertTrue(menu.isRunning(), "the light of a running processor");
		use(player, menu, CpuMenu.DISK, 9);
		helper.assertValueEqual((int) core.memory[0], 2, "address of the disk before the reset");
		use(player, menu, CpuMenu.RESET, 0);
		helper.assertFalse(core.running() || menu.isRunning(), "it runs after a reset");
		helper.assertValueEqual((int) core.memory[0], 9, "address of the disk after the reset");
		helper.assertValueEqual(core.pc, CpuCore.BOOT_PROGRAM, "where it is to start");
		// As long as the data packs have it.
		byte[] boot = ControlImages.boot(helper.getLevel().getServer());
		int length = Math.min(boot.length, CpuCore.BOOT_LENGTH);
		helper.assertTrue(Arrays.equals(core.memory, CpuCore.BOOT_PROGRAM, CpuCore.BOOT_PROGRAM + length, boot, 0, length), "the boot program is not there");
		use(player, menu, CpuMenu.START, 0);
		helper.assertTrue(core.running(), "it did not start");
		core.halt();
		helper.succeed();
	}

	/** The second button halts; the first goes on from there, and on a processor that runs it starts over at the start address. */
	@GameTest
	public void haltStopsIt(GameTestHelper helper) {
		CpuCore core = started(helper, PROCESSOR, COUNTING);
		ServerPlayer player = viewer(helper, new EmbeddedChannel());
		int[] stopped = new int[2];
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					CpuMenu menu = openProcessor(helper, player, PROCESSOR);
					use(player, menu, CpuMenu.HALT, 0);
					helper.assertFalse(core.running() || menu.isRunning(), "it still runs");
					stopped[0] = core.a;
					stopped[1] = core.pc;
				})
				.thenExecuteAfter(2, () -> {
					helper.assertValueEqual(core.a, stopped[0], "A of a halted processor");
					helper.assertValueEqual(core.pc, stopped[1], "place of a halted processor");
					CpuMenu menu = (CpuMenu) player.containerMenu;
					use(player, menu, CpuMenu.START, 0);
					helper.assertTrue(core.running(), "it did not go on");
					helper.assertValueEqual(core.pc, stopped[1], "place of a processor that goes on");
					core.startAddress = 0x0410;
					use(player, menu, CpuMenu.START, 0);
					helper.assertValueEqual(core.pc, 0x0410, "place of a processor that starts over");
					core.halt();
				})
				.thenSucceed();
	}

	/** The three addresses are those of the screen, cut to a byte and saved; from who has not the screen open none is taken. */
	@GameTest
	public void addressSetOnTheScreenIsSaved(GameTestHelper helper) {
		CpuBlockEntity processor = processor(helper, PROCESSOR);
		ServerPlayer player = viewer(helper, new EmbeddedChannel());
		CpuMenu menu = openProcessor(helper, player, PROCESSOR);
		helper.assertValueEqual(addresses(menu), List.of(2, 1, 0), "the addresses at the opening");
		use(player, menu, CpuMenu.DISK, 200);
		use(player, menu, CpuMenu.CONSOLE, 0x1FF);
		use(player, menu, CpuMenu.ADDRESS, 77);
		helper.assertValueEqual(addresses(menu), List.of(200, 255, 77), "the addresses set");

		CpuBlockEntity again = reloaded(helper, processor);
		helper.assertValueEqual(again.core().diskAddress, 200, "address of the disk after a reload");
		helper.assertValueEqual(again.core().consoleAddress, 255, "address of the monitor after a reload");
		helper.assertValueEqual(again.address(), 77, "address of the processor after a reload");

		Vec3 near = player.position();
		player.snapTo(near.add(0, 20, 0));
		use(player, menu, CpuMenu.ADDRESS, 5);
		player.snapTo(near);
		player.closeContainer();
		use(player, menu, CpuMenu.ADDRESS, 6);
		helper.assertValueEqual(processor.address(), 77, "address set from afar or with the screen closed");
		helper.succeed();
	}

	/** Whatever changes a part from outside its tick has its chunk saved. */
	@GameTest
	public void changesMarkTheChunkUnsaved(GameTestHelper helper) {
		DisplayBlockEntity monitor = monitor(helper, PROCESSOR);
		CpuBlockEntity processor = processor(helper, PROCESSOR.east(2));
		ServerPlayer player = viewer(helper, new EmbeddedChannel());
		assertUnsaved(helper, "a register of the monitor", () -> monitor.write(DisplayRule.CURSOR_COLUMN, 4));
		assertUnsaved(helper, "the address of the monitor", () -> monitor.address(7));
		DisplayMenu screen = open(helper, player, PROCESSOR);
		assertUnsaved(helper, "a key", () -> type(player, screen.containerId, 'x'));
		CpuMenu menu = openProcessor(helper, player, PROCESSOR.east(2));
		for (int control : new int[] {CpuMenu.DISK, CpuMenu.CONSOLE, CpuMenu.ADDRESS, CpuMenu.START, CpuMenu.HALT, CpuMenu.RESET}) {
			assertUnsaved(helper, "control " + control + " of the processor", () -> use(player, menu, control, 9));
		}
		processor.core().halt();
		// The operation is done in the tick of the block.
		monitor.write(DisplayRule.BLIT, DisplayRule.FILL);
		BlockEntityTicker<DisplayBlockEntity> ticker = monitor.getBlockState().getTicker(helper.getLevel(), RedPowerControl.MONITOR_ENTITY);
		assertUnsaved(helper, "an operation of the monitor",
				() -> ticker.tick(helper.getLevel(), monitor.getBlockPos(), monitor.getBlockState(), monitor));
		helper.succeed();
	}

	private static void assertUnsaved(GameTestHelper helper, String what, Runnable change) {
		ChunkAccess chunk = helper.getLevel().getChunk(helper.absolutePos(PROCESSOR));
		ChunkAccess beside = helper.getLevel().getChunk(helper.absolutePos(PROCESSOR.east(2)));
		chunk.tryMarkSaved();
		beside.tryMarkSaved();
		change.run();
		helper.assertTrue(chunk.isUnsaved() || beside.isUnsaved(), what + " is not to be saved");
	}

	/** The front looks at who places it, and a sneaking click opens no screen. */
	@GameTest
	public void monitorAndProcessorFaceThePlayer(GameTestHelper helper) {
		ServerPlayer player = viewer(helper, new EmbeddedChannel());
		BlockPos pos = PROCESSOR;
		for (BlockItem item : List.of(RedPowerControl.REDPOWER_MONITOR_ITEM, RedPowerControl.REDPOWER_CPU_ITEM)) {
			for (Direction looks : List.of(Direction.NORTH, Direction.WEST)) {
				helper.setBlock(pos.below(), Blocks.STONE);
				player.setYRot(looks.toYRot());
				onFloor(helper, player, new ItemStack(item), pos);
				BlockState placed = helper.getBlockState(pos);
				helper.assertTrue(placed.is(item.getBlock()), item + " was not placed");
				helper.assertValueEqual(placed.getValue(BlockStateProperties.HORIZONTAL_FACING), looks.getOpposite(), "the front of " + item);
				helper.setBlock(pos, Blocks.AIR);
			}
			helper.setBlock(pos, item.getBlock());
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			player.setShiftKeyDown(true);
			RedPowerMicroKit.click(helper, player, pos, Direction.SOUTH, new Vec3(0.5, 0.5, 1));
			helper.assertTrue(player.containerMenu == player.inventoryMenu, "a sneaking click opened " + item);
			player.setShiftKeyDown(false);
			RedPowerMicroKit.click(helper, player, pos, Direction.SOUTH, new Vec3(0.5, 0.5, 1));
			helper.assertTrue(player.containerMenu != player.inventoryMenu, "a click did not open " + item);
			player.closeContainer();
			helper.setBlock(pos, Blocks.AIR);
		}
		helper.succeed();
	}

	/** The lamps look at who places it, and the bundled cable joins on the far side. */
	@GameTest
	public void expanderFacesThePlayer(GameTestHelper helper) {
		ServerPlayer player = viewer(helper, new EmbeddedChannel());
		BlockPos pos = new BlockPos(4, 1, 4);
		for (Direction looks : List.of(Direction.NORTH, Direction.WEST)) {
			helper.setBlock(pos.below(), Blocks.STONE);
			player.setYRot(looks.toYRot());
			onFloor(helper, player, new ItemStack(RedPowerControl.IO_EXPANDER_ITEM), pos);
			BlockState placed = helper.getBlockState(pos);
			helper.assertTrue(placed.is(RedPowerControl.IO_EXPANDER), "the expander was not placed");
			helper.assertValueEqual(placed.getValue(BlockStateProperties.HORIZONTAL_FACING), looks.getOpposite(), "the side of the lamps");
			for (Direction side : Direction.Plane.HORIZONTAL) {
				bundle(helper, pos.relative(side));
				helper.assertValueEqual(joined(helper, pos.relative(side)),
						side == looks ? RedPowerWireKit.edge(Direction.DOWN, side.getOpposite()) : 0,
						"what the bundled cable at " + side + " joins, placed looking " + looks);
				helper.setBlock(pos.relative(side), Blocks.AIR);
			}
			helper.setBlock(pos, Blocks.AIR);
		}
		helper.succeed();
	}

	/** A program asks for two channels: the wires of their colours at the end of the bundled cable are lit, and no other. */
	@GameTest
	public void expanderOutputLightsAChannel(GameTestHelper helper) {
		ExpanderBlockEntity expander = expander(helper, PROCESSOR.east());
		bundle(helper, PROCESSOR.east(2));
		insulated(helper, PROCESSOR.east(3), WHITE);
		insulated(helper, PROCESSOR.east(2).north(), BLACK);
		insulated(helper, PROCESSOR.east(2).south(), 1);
		CpuCore core = started(helper, PROCESSOR, LIGHTING);
		openBus(core, EXPANDER_ADDRESS);
		helper.startSequence()
				.thenExecuteAfter(1, () -> {
					helper.assertFalse(core.running(), "the program did not end");
					helper.assertValueEqual(expander.read(2) | expander.read(3) << 8, 0x8001, "the outputs asked for");
					helper.assertValueEqual(expander.getRenderData(), 0, "the lamps before the outputs are lit");
				})
				.thenExecuteAfter(3, () -> {
					helper.assertTrue(RedPowerWireKit.wireAt(helper, PROCESSOR.east(3)).strength(0, 1 + WHITE) > 0, "the white wire is dark");
					helper.assertTrue(RedPowerWireKit.wireAt(helper, PROCESSOR.east(2).north()).strength(0, 1 + BLACK) > 0, "the black wire is dark");
					helper.assertValueEqual(RedPowerWireKit.wireAt(helper, PROCESSOR.east(2).south()).strength(0, 2), 0, "the orange wire");
					helper.assertValueEqual(expander.getRenderData(), 0x8001, "the lamps");
					expander.write(0, 0);
					expander.write(1, 0);
				})
				.thenExecuteAfter(3, () -> {
					RedPowerWireKit.strengthIs(helper, PROCESSOR.east(3), 1 + WHITE, 0);
					RedPowerWireKit.strengthIs(helper, PROCESSOR.east(2).north(), 1 + BLACK, 0);
				})
				.thenSucceed();
	}

	/** Signal on two wires of the bundled cable reaches a program as two bytes, and goes when the levers do. */
	@GameTest
	public void expanderInputIsReadByTheProcessor(GameTestHelper helper) {
		expander(helper, PROCESSOR.east());
		bundle(helper, PROCESSOR.east(2));
		insulated(helper, PROCESSOR.east(3), 1);
		insulated(helper, PROCESSOR.east(2).north(), BLACK);
		CpuCore core = started(helper, PROCESSOR, READING_INPUTS);
		openBus(core, EXPANDER_ADDRESS);
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					helper.assertValueEqual(core.memory[16] | core.memory[17], 0, "the inputs with no signal");
					helper.setBlock(PROCESSOR.east(4), Blocks.REDSTONE_BLOCK);
					helper.setBlock(PROCESSOR.east(2).north(2), Blocks.REDSTONE_BLOCK);
				})
				.thenExecuteAfter(2, () -> {
					helper.assertValueEqual(core.memory[16] & 0xFF, 0x02, "the low byte of the inputs");
					helper.assertValueEqual(core.memory[17] & 0xFF, 0x80, "the high byte of the inputs");
					helper.setBlock(PROCESSOR.east(2), Blocks.AIR);
				})
				.thenExecuteAfter(2, () -> {
					helper.assertValueEqual(core.memory[16] | core.memory[17], 0, "the inputs with the cable gone");
					core.halt();
				})
				.thenSucceed();
	}

	@GameTest
	public void expanderJoinsRibbonOnThreeSidesAndBundledOnOne(GameTestHelper helper) {
		for (Direction front : Direction.Plane.HORIZONTAL) {
			BlockPos pos = new BlockPos(4, 1, 4);
			for (Direction side : Direction.Plane.HORIZONTAL) {
				boolean isCable = side == front.getOpposite();
				for (boolean ribbon : new boolean[] {true, false}) {
					helper.setBlock(pos, Blocks.AIR);
					helper.setBlock(pos.relative(side), Blocks.AIR);
					if (ribbon) {
						cable(helper, pos.relative(side));
					} else {
						bundle(helper, pos.relative(side));
					}
					helper.setBlock(pos, RedPowerControl.IO_EXPANDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, front));
					int expected = ribbon == isCable ? 0 : RedPowerWireKit.edge(Direction.DOWN, side.getOpposite());
					helper.assertValueEqual(joined(helper, pos.relative(side)), expected,
							"the " + (ribbon ? "ribbon" : "bundled") + " cable at " + side + " of one that looks " + front);
				}
				helper.setBlock(pos.relative(side), Blocks.AIR);
			}
		}
		helper.succeed();
	}

	/** Reloaded with one output lit and another still waiting, it keeps both, its input and its address, and lights the second in its time. */
	@GameTest
	public void expanderKeepsItsOutputsAcrossAReload(GameTestHelper helper) {
		BlockPos pos = PROCESSOR.east();
		ExpanderBlockEntity expander = expander(helper, pos);
		bundle(helper, pos.east());
		insulated(helper, pos.east(2), WHITE);
		insulated(helper, pos.east().north(), BLACK);
		expander.address(9);
		expander.write(2, 0x01);
		helper.startSequence()
				.thenExecuteAfter(3, () -> {
					helper.assertValueEqual(expander.read(0), 0x01, "the input before the reload");
					expander.write(3, 0x80);
					helper.getLevel().setBlockEntity(reloaded(helper, expander));
					ExpanderBlockEntity again = helper.getBlockEntity(pos, ExpanderBlockEntity.class);
					helper.assertTrue(again != expander, "it was not reloaded");
					helper.assertValueEqual(again.address(), 9, "the address");
					helper.assertValueEqual(again.read(0), 0x01, "the input");
					helper.assertValueEqual(again.read(2) | again.read(3) << 8, 0x8001, "the outputs asked for");
					helper.assertValueEqual(again.getRenderData(), 0x0001, "the outputs lit");
				})
				.thenExecuteAfter(3, () -> {
					helper.assertTrue(RedPowerWireKit.wireAt(helper, pos.east(2)).strength(0, 1 + WHITE) > 0, "the white wire went dark");
					helper.assertTrue(RedPowerWireKit.wireAt(helper, pos.east().north()).strength(0, 1 + BLACK) > 0, "the black wire is dark");
				})
				.thenSucceed();
	}

	/** The sneaking screwdriver opens the screen of each device but the processor; standing, or with an empty hand, it does not. */
	@GameTest
	public void screwdriverOpensTheAddressScreen(GameTestHelper helper) {
		ServerPlayer player = viewer(helper, new EmbeddedChannel());
		ItemStack screwdriver = new ItemStack(RedPowerHandTools.SCREWDRIVER);
		for (Block block : List.of(RedPowerControl.IO_EXPANDER, RedPowerControl.REDPOWER_MONITOR, RedPowerDisks.DISK_DRIVE, RedPowerControl.REDPOWER_CPU)) {
			helper.setBlock(PROCESSOR, block);
			BusDevice device = (BusDevice) helper.getBlockEntity(PROCESSOR, BlockEntity.class);
			for (boolean sneaking : new boolean[] {true, false}) {
				for (ItemStack held : new ItemStack[] {ItemStack.EMPTY, screwdriver}) {
					player.setShiftKeyDown(sneaking);
					onDevice(helper, player, held);
					boolean opens = sneaking && !held.isEmpty() && block != RedPowerControl.REDPOWER_CPU;
					helper.assertValueEqual(player.containerMenu instanceof BusIdMenu, opens,
							"the screen of " + block + ", sneaking " + sneaking + ", with " + held);
					if (player.containerMenu instanceof BusIdMenu menu) {
						helper.assertValueEqual(menu.address(), device.address(), "the address shown of " + block);
					}
					player.closeContainer();
				}
			}
		}
		helper.assertValueEqual(screwdriver.getDamageValue(), 0, "the wear of the screwdriver");
		player.setShiftKeyDown(false);
		helper.succeed();
	}

	/** Set to 7 on the screen, the expander is found there by a program and no longer at 3, and keeps it across a reload. */
	@GameTest
	public void addressSetIsSavedAndAnswersTheBus(GameTestHelper helper) {
		ExpanderBlockEntity expander = expander(helper, PROCESSOR.east());
		ServerPlayer player = viewer(helper, new EmbeddedChannel());
		BusIdMenu menu = openAddress(helper, player, PROCESSOR.east());
		BusIdMenu.set(new BusIdMenu.Set(menu.containerId, 0x107), from(player));
		helper.assertValueEqual(menu.address(), 7, "the address on the screen");
		helper.assertValueEqual(reloaded(helper, expander).address(), 7, "the address after a reload");
		BlockPos from = helper.absolutePos(PROCESSOR);
		processor(helper, PROCESSOR);
		helper.assertTrue(BusLevel.find(helper.getLevel(), from, 7) == expander, "nothing answers at 7");
		helper.assertTrue(BusLevel.find(helper.getLevel(), from, EXPANDER_ADDRESS) == null, "something answers at 3");
		expander.write(2, 42);
		CpuCore core = started(helper, PROCESSOR, 0xAD, 0x02, 0x03, 0x85, 16, HALT);
		openBus(core, 7);
		helper.runAfterDelay(2, () -> {
			helper.assertValueEqual((int) core.memory[16], 42, "the byte a program reads at 7");
			helper.succeed();
		});
	}

	/** Taken only from who has the screen of a device that is there, within reach. */
	@GameTest
	public void addressFromAPlayerWithoutTheMenuIsDropped(GameTestHelper helper) {
		BlockPos pos = PROCESSOR.east();
		ExpanderBlockEntity expander = expander(helper, pos);
		ServerPlayer player = viewer(helper, new EmbeddedChannel());
		BusIdMenu.set(new BusIdMenu.Set(0, 9), from(player));
		helper.assertValueEqual(expander.address(), EXPANDER_ADDRESS, "the address set with no screen");
		BusIdMenu menu = openAddress(helper, player, pos);
		BusIdMenu.set(new BusIdMenu.Set(menu.containerId + 1, 9), from(player));
		helper.assertValueEqual(expander.address(), EXPANDER_ADDRESS, "the address set for another screen");
		Vec3 near = player.position();
		player.snapTo(near.add(0, 20, 0));
		BusIdMenu.set(new BusIdMenu.Set(menu.containerId, 9), from(player));
		helper.assertValueEqual(expander.address(), EXPANDER_ADDRESS, "the address set from afar");
		player.snapTo(near);
		helper.setBlock(pos, Blocks.STONE);
		helper.assertFalse(menu.stillValid(player), "the screen of a device that is gone stays");
		BusIdMenu.set(new BusIdMenu.Set(menu.containerId, 9), from(player));
		helper.assertValueEqual(expander.address(), EXPANDER_ADDRESS, "the address set once the device is gone");
		player.closeContainer();
		helper.succeed();
	}

	/** Who may not use the screwdriver on a block may not change its address either: not with a click, nor with a screen already open. */
	@GameTest
	public void addressIsNotForAnAdventurer(GameTestHelper helper) {
		BlockPos pos = PROCESSOR.east();
		ExpanderBlockEntity expander = expander(helper, pos);
		ServerPlayer player = viewer(helper, new EmbeddedChannel());
		BusIdMenu menu = openAddress(helper, player, pos);
		player.gameMode.changeGameModeForPlayer(GameType.ADVENTURE);
		BusIdMenu.set(new BusIdMenu.Set(menu.containerId, 9), from(player));
		helper.assertValueEqual(expander.address(), EXPANDER_ADDRESS, "the address set by an adventurer");
		player.closeContainer();
		player.setShiftKeyDown(true);
		RedPowerMicroKit.click(helper, player, new ItemStack(RedPowerHandTools.SCREWDRIVER), pos, Direction.SOUTH, new Vec3(0.5, 0.25, 1));
		player.setShiftKeyDown(false);
		helper.assertTrue(player.containerMenu == player.inventoryMenu, "the screen opened for an adventurer");
		helper.succeed();
	}

	private static void onDevice(GameTestHelper helper, ServerPlayer player, ItemStack held) {
		RedPowerMicroKit.click(helper, player, held, PROCESSOR, Direction.SOUTH, new Vec3(0.5, 0.25, 1));
	}

	private static BusIdMenu openAddress(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		player.setShiftKeyDown(true);
		RedPowerMicroKit.click(helper, player, new ItemStack(RedPowerHandTools.SCREWDRIVER), pos, Direction.SOUTH, new Vec3(0.5, 0.25, 1));
		player.setShiftKeyDown(false);
		helper.assertTrue(player.containerMenu instanceof BusIdMenu, "the screen of the address did not open");
		return (BusIdMenu) player.containerMenu;
	}

	/** An expander whose bundled cable goes to the east. */
	private static ExpanderBlockEntity expander(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, facingWest(RedPowerControl.IO_EXPANDER.defaultBlockState()));
		return helper.getBlockEntity(pos, ExpanderBlockEntity.class);
	}

	private static void bundle(GameTestHelper helper, BlockPos pos) {
		RedPowerWireKit.onStone(helper, pos, WireKind.CABLE, RedPowerWireKit.NO_COLOUR);
	}

	private static void insulated(GameTestHelper helper, BlockPos pos, int colour) {
		RedPowerWireKit.onStone(helper, pos, WireKind.INSULATED, colour);
	}

	private static List<Integer> addresses(CpuMenu menu) {
		return List.of(menu.address(CpuMenu.DISK), menu.address(CpuMenu.CONSOLE), menu.address(CpuMenu.ADDRESS));
	}

	private static CpuMenu openProcessor(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		RedPowerMicroKit.click(helper, player, pos, Direction.SOUTH, new Vec3(0.5, 0.5, 1));
		helper.assertTrue(player.containerMenu instanceof CpuMenu, "the screen did not open");
		return (CpuMenu) player.containerMenu;
	}

	/** What the server does with a control of the screen of the processor. */
	private static void use(ServerPlayer player, CpuMenu menu, int control, int value) {
		CpuMenu.set(new CpuMenu.Set(menu.containerId, control, value), from(player));
	}

	private static DisplayPayloads.Rows overTheWire(DisplayPayloads.Rows payload) {
		ByteBuf buffer = Unpooled.buffer();
		DisplayPayloads.Rows.CODEC.encode(buffer, payload);
		return DisplayPayloads.Rows.CODEC.decode(buffer);
	}

	/** A player beside the parts, whose client takes the screen of the monitor; what it is sent is in {@code sent}. */
	private static ServerPlayer viewer(GameTestHelper helper, EmbeddedChannel sent) {
		ServerPlayer player = RedPowerMicroKit.recordedPlayer(helper, GameType.SURVIVAL, sent);
		player.snapTo(helper.absoluteVec(new Vec3(1.5, 1, 3.5)));
		player.connection.handleCustomPayload(new ServerboundCustomPayloadPacket(
				new RegistrationPayload(RegistrationPayload.REGISTER, List.of(DisplayPayloads.Rows.TYPE.id()))));
		return player;
	}

	private static DisplayMenu open(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		RedPowerMicroKit.click(helper, player, pos, Direction.SOUTH, new Vec3(0.5, 0.5, 1));
		helper.assertTrue(player.containerMenu instanceof DisplayMenu, "the screen did not open");
		return (DisplayMenu) player.containerMenu;
	}

	private static List<DisplayPayloads.Rows> sentRows(EmbeddedChannel sent) {
		return sent.outboundMessages().stream().filter(ClientboundCustomPayloadPacket.class::isInstance)
				.map(packet -> ((ClientboundCustomPayloadPacket) packet).payload())
				.filter(DisplayPayloads.Rows.class::isInstance).map(DisplayPayloads.Rows.class::cast).toList();
	}

	private static List<Integer> rowNumbers(DisplayPayloads.Rows payload) {
		return payload.rows().stream().map(DisplayPayloads.Row::row).toList();
	}

	/** What the server does with a key typed on a screen. */
	private static void type(ServerPlayer player, int containerId, int key) {
		DisplayPayloads.key(new DisplayPayloads.Key(containerId, (byte) key), from(player));
	}

	private static ServerPlayNetworking.Context from(ServerPlayer player) {
		return new ServerPlayNetworking.Context() {
			@Override
			public MinecraftServer server() {
				return player.level().getServer();
			}

			@Override
			public ServerPlayer player() {
				return player;
			}

			@Override
			public PacketSender responseSender() {
				// the receiver answers nothing
				return null;
			}
		};
	}

	private static void sameScreen(GameTestHelper helper, DisplayRule expected, DisplayRule actual) {
		helper.assertTrue(Arrays.equals(expected.screen(), actual.screen()), "the screen differs");
		helper.assertTrue(Arrays.equals(expected.keys(), actual.keys()), "the keys differ");
		helper.assertTrue(Arrays.equals(expected.registers(), actual.registers()), "the registers differ");
	}

	private static DisplayBlockEntity monitor(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, RedPowerControl.REDPOWER_MONITOR);
		return helper.getBlockEntity(pos, DisplayBlockEntity.class);
	}

	private static String text(DisplayRule rule, int row) {
		return new String(rule.row(row), StandardCharsets.ISO_8859_1);
	}

	/** Thirty places in one line that never touches itself, from beside the corner of the structure on. */
	private static List<BlockPos> snake() {
		List<BlockPos> line = new ArrayList<>();
		for (int z = 1; z <= 7; z++) {
			boolean east = z % 4 == 1;
			if (z % 2 == 0) {
				line.add(new BlockPos(z % 4 == 2 ? 7 : 0, 1, z));
				continue;
			}
			for (int i = 0; i < (z == 7 ? 3 : 8); i++) {
				line.add(new BlockPos(east ? i : 7 - i, 1, z));
			}
		}
		return line;
	}

	private static double millis(long since) {
		return (System.nanoTime() - since) / 1e6;
	}

	private static BlockState facingWest(BlockState state) {
		return state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
	}

	/** A processor on a floor with empty backplanes behind it, to the east. */
	private static void row(GameTestHelper helper, int backplanes) {
		helper.setBlock(PROCESSOR, facingWest(RedPowerControl.REDPOWER_CPU.defaultBlockState()));
		for (int i = 1; i <= backplanes; i++) {
			helper.setBlock(PROCESSOR.east(i).below(), Blocks.STONE);
			helper.setBlock(PROCESSOR.east(i), facingWest(RedPowerControl.BACKPLANE.defaultBlockState()));
		}
	}

	private static void setModule(GameTestHelper helper, BlockPos pos, boolean module) {
		helper.setBlock(pos, helper.getBlockState(pos).setValue(BackplaneBlock.MODULE, module));
	}

	private static boolean hasModule(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockState(pos).getValue(BackplaneBlock.MODULE);
	}

	/** Runs another program from the next tick on. */
	private static void again(CpuCore core, int... bytes) {
		program(core, bytes);
		core.halt();
		core.pc = CpuCore.BOOT_PROGRAM;
		core.warmBoot();
	}

	/** Uses a stack on the top of the block under a position. */
	private static void onFloor(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos) {
		RedPowerMicroKit.click(helper, player, stack, pos.below(), Direction.UP, new Vec3(0.5, 1.0, 0.5));
	}

	private static int dropped(GameTestHelper helper, Item item) {
		return RedPowerMicroKit.dropped(helper).stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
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

	/** Reloads a processor that counts, with no saved field at what a missing key would give, and lets both go on. */
	private static void savedInTheMiddle(GameTestHelper helper, CpuBlockEntity processor, boolean emulation) {
		CpuCore core = processor.core();
		core.emulation = emulation;
		core.shortA = emulation;
		core.shortX = emulation;
		core.busEnabled = false;
		core.pc = CpuCore.BOOT_PROGRAM;
		program(core, emulation ? COUNTING : COUNTING_WIDE);
		run(core, 50);
		core.a = emulation ? 0x34 : 0x1234;
		core.x = emulation ? 0x45 : 0x2345;
		core.y = emulation ? 0x56 : 0x3456;
		core.sp = 0x01C0;
		core.rp = 0x02C0;
		// Wider than the original kept.
		core.d = 0x12345;
		core.i = -7;
		core.b = 0x1FF;
		core.carry = true;
		core.zero = true;
		core.interruptsOff = true;
		core.decimal = true;
		core.broke = true;
		core.overflow = true;
		core.negative = true;
		core.startAddress = 0x0410;
		core.breakAddress = 0x0420;
		core.debt = 4321;
		core.busEnabled = true;
		core.busBase = 0xF000;
		core.deviceAddress = 9;
		core.windowEnabled = true;
		core.windowBase = 0x0300;
		core.diskAddress = 12;
		core.consoleAddress = 11;
		processor.address(77);

		CpuBlockEntity again = reloaded(helper, processor);
		helper.assertValueEqual(again.address(), 77, "address on the bus");
		same(helper, core, again.core());
		core.busEnabled = false;
		again.core().busEnabled = false;
		run(core, 50);
		run(again.core(), 50);
		same(helper, core, again.core());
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
