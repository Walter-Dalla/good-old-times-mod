package com.goodoldtimes.redpower;

import java.nio.ByteBuffer;

import com.goodoldtimes.redpower.control.CpuBus;
import com.goodoldtimes.redpower.control.CpuCore;
import com.goodoldtimes.redpower.wiring.SignalNode;
import com.goodoldtimes.redpower.wiring.WireClass;
import com.goodoldtimes.redpower.wiring.WireMask;
import com.mojang.serialization.Codec;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The processor in the world: runs its {@link CpuCore} once per tick and answers what that asks outside itself.
 * A ribbon cable joins it on every side, and it is itself a device of the bus: a window into its memory.
 *
 * <p>Every register is saved whole, with the two widths and the break flag: the original cut each to 16 bits and forgot
 * the 8-bit widths of a processor under emulation, so a program could go on differently after a reload.
 */
public class CpuBlockEntity extends BlockEntity implements WireWorld.PlainNode, BusDevice, MenuProvider {
	private static final String MEMORY = "memory";
	private static final String START_ADDRESS = "start_address";
	private static final String BREAK_ADDRESS = "break_address";
	private static final String A = "a";
	private static final String B = "b";
	private static final String X = "x";
	private static final String Y = "y";
	private static final String D = "d";
	private static final String I = "i";
	private static final String STACK = "sp";
	private static final String RETURN_STACK = "rp";
	private static final String PROGRAM_COUNTER = "pc";
	private static final String FLAGS = "flags";
	private static final String EMULATION = "emulation";
	private static final String SHORT_A = "short_a";
	private static final String SHORT_X = "short_x";
	private static final String BROKE = "broke";
	private static final String BUS_ENABLED = "bus_enabled";
	private static final String BUS_BASE = "bus_base";
	private static final String DEVICE_ADDRESS = "device_address";
	private static final String WINDOW_ENABLED = "window_enabled";
	private static final String WINDOW_BASE = "window_base";
	private static final String DEBT = "debt";
	private static final String DISK_ADDRESS = "disk_address";
	private static final String CONSOLE_ADDRESS = "console_address";
	private static final String ADDRESS = "address";
	private static final int LARGEST_ADDRESS = 255;

	/** Joins a ribbon cable on any face of a block beside it, and gives and reads no signal. The monitor's too. */
	static final SignalNode NODE = new SignalNode() {
		@Override
		public int offered() {
			return WireMask.ALL_EDGES;
		}

		@Override
		public int connectClass(int face) {
			return WireClass.RIBBON;
		}

		@Override
		public int cornerMode() {
			return 0;
		}

		@Override
		public int powering(int channel) {
			return 0;
		}

		@Override
		public void inputChanged() {
		}
	};

	private final CpuCore core = new CpuCore();
	private final CpuBus bus = new Outside();
	/** The row behind the processor as the last tick found it, up to the first place without a backplane. */
	private final @Nullable BackplaneBlockEntity[] backplanes = new BackplaneBlockEntity[BackplaneBlock.LONGEST_ROW];
	/** The backplanes written to since their chunks were last marked, one bit each. */
	private int written;
	private int address;

	public CpuBlockEntity(BlockPos pos, BlockState state) {
		super(RedPowerControl.CPU_ENTITY, pos, state);
	}

	/** The processor itself. Who changes it from outside a tick calls {@link #setChanged}. */
	public CpuCore core() {
		return core;
	}

	/** Loads the boot program of the data packs and halts; the rest of the memory stays. */
	public void coldBoot() {
		if (level instanceof ServerLevel server) {
			core.coldBoot(ControlImages.boot(server.getServer()));
			setChanged();
		}
	}

	/** Starts a halted processor where it stopped; one that runs starts over at its start address. */
	void start() {
		core.warmBoot();
		setChanged();
	}

	void halt() {
		core.halt();
		setChanged();
	}

	/** The address of the disk drive the boot program is told of; in force at the next {@link #coldBoot}. */
	void diskAddress(int address) {
		core.diskAddress = address & LARGEST_ADDRESS;
		setChanged();
	}

	/** The address of the monitor the boot program is told of; in force at the next {@link #coldBoot}. */
	void consoleAddress(int address) {
		core.consoleAddress = address & LARGEST_ADDRESS;
		setChanged();
	}

	@Override
	public Component getDisplayName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	public CpuMenu createMenu(int containerId, Inventory inventory, Player player) {
		return CpuMenu.server(containerId, this);
	}

	@Override
	public SignalNode signalNode() {
		return NODE;
	}

	@Override
	public int address() {
		return address;
	}

	@Override
	public void address(int address) {
		this.address = address & LARGEST_ADDRESS;
		setChanged();
	}

	@Override
	public int read(int register) {
		return core.windowRead(bus, register);
	}

	@Override
	public void write(int register, int value) {
		core.windowWrite(bus, register, value);
		markUnsaved();
	}

	void serverTick() {
		if (!core.running()) {
			return;
		}
		refreshBackplanes();
		core.tick(bus);
		// The debt changes even when the program only waits.
		markUnsaved();
	}

	private void refreshBackplanes() {
		LoadedLevel view = new LoadedLevel(level);
		Direction back = getBlockState().getValue(CpuBlock.FACING).getOpposite();
		boolean goesOn = true;
		for (int i = 0; i < backplanes.length; i++) {
			backplanes[i] = goesOn && view.getBlockEntity(worldPosition.relative(back, i + 1)) instanceof BackplaneBlockEntity found ? found : null;
			goesOn = backplanes[i] != null;
		}
	}

	/** The chunk of the processor, and those of the modules it wrote to. */
	private void markUnsaved() {
		level.blockEntityChanged(worldPosition);
		for (int i = 0; written != 0; i++, written >>= 1) {
			BackplaneBlockEntity backplane = backplanes[i];
			if ((written & 1) != 0 && backplane != null) {
				level.blockEntityChanged(backplane.getBlockPos());
			}
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		System.arraycopy(memory(input, MEMORY), 0, core.memory, 0, CpuCore.MEMORY);
		CpuCore fresh = new CpuCore();
		core.startAddress = input.getIntOr(START_ADDRESS, fresh.startAddress);
		core.breakAddress = input.getIntOr(BREAK_ADDRESS, fresh.breakAddress);
		// The flags change registers and widths, so those come after.
		core.flags(input.getIntOr(FLAGS, fresh.flags()));
		core.emulation = input.getBooleanOr(EMULATION, fresh.emulation);
		core.shortA = input.getBooleanOr(SHORT_A, fresh.shortA);
		core.shortX = input.getBooleanOr(SHORT_X, fresh.shortX);
		core.broke = input.getBooleanOr(BROKE, fresh.broke);
		core.a = input.getIntOr(A, fresh.a);
		core.b = input.getIntOr(B, fresh.b);
		core.x = input.getIntOr(X, fresh.x);
		core.y = input.getIntOr(Y, fresh.y);
		core.d = input.getIntOr(D, fresh.d);
		core.i = input.getIntOr(I, fresh.i);
		core.sp = input.getIntOr(STACK, fresh.sp);
		core.rp = input.getIntOr(RETURN_STACK, fresh.rp);
		core.pc = input.getIntOr(PROGRAM_COUNTER, fresh.pc);
		core.busEnabled = input.getBooleanOr(BUS_ENABLED, fresh.busEnabled);
		core.busBase = input.getIntOr(BUS_BASE, fresh.busBase);
		core.deviceAddress = input.getIntOr(DEVICE_ADDRESS, fresh.deviceAddress);
		core.windowEnabled = input.getBooleanOr(WINDOW_ENABLED, fresh.windowEnabled);
		core.windowBase = input.getIntOr(WINDOW_BASE, fresh.windowBase);
		core.debt = input.getIntOr(DEBT, fresh.debt);
		core.diskAddress = input.getIntOr(DISK_ADDRESS, fresh.diskAddress);
		core.consoleAddress = input.getIntOr(CONSOLE_ADDRESS, fresh.consoleAddress);
		address = input.getIntOr(ADDRESS, 0) & LARGEST_ADDRESS;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store(MEMORY, Codec.BYTE_BUFFER, ByteBuffer.wrap(core.memory.clone()));
		output.putInt(START_ADDRESS, core.startAddress);
		output.putInt(BREAK_ADDRESS, core.breakAddress);
		output.putInt(FLAGS, core.flags());
		output.putBoolean(EMULATION, core.emulation);
		output.putBoolean(SHORT_A, core.shortA);
		output.putBoolean(SHORT_X, core.shortX);
		output.putBoolean(BROKE, core.broke);
		output.putInt(A, core.a);
		output.putInt(B, core.b);
		output.putInt(X, core.x);
		output.putInt(Y, core.y);
		output.putInt(D, core.d);
		output.putInt(I, core.i);
		output.putInt(STACK, core.sp);
		output.putInt(RETURN_STACK, core.rp);
		output.putInt(PROGRAM_COUNTER, core.pc);
		output.putBoolean(BUS_ENABLED, core.busEnabled);
		output.putInt(BUS_BASE, core.busBase);
		output.putInt(DEVICE_ADDRESS, core.deviceAddress);
		output.putBoolean(WINDOW_ENABLED, core.windowEnabled);
		output.putInt(WINDOW_BASE, core.windowBase);
		output.putInt(DEBT, core.debt);
		output.putInt(DISK_ADDRESS, core.diskAddress);
		output.putInt(CONSOLE_ADDRESS, core.consoleAddress);
		output.putInt(ADDRESS, address);
	}

	/** 8 KiB saved under a key; all 0 when they are not there or are not as many. */
	static byte[] memory(ValueInput input, String key) {
		byte[] memory = new byte[CpuCore.MEMORY];
		input.read(key, Codec.BYTE_BUFFER).filter(saved -> saved.remaining() == memory.length).ifPresent(saved -> saved.duplicate().get(memory));
		return memory;
	}

	/** A device of the bus as the processor talks to it. */
	private record Found(BusDevice device) implements CpuBus.Device {
		@Override
		public int read(int register) {
			return device.read(register);
		}

		@Override
		public void write(int register, int value) {
			device.write(register, value);
		}
	}

	/** What the processor finds around the block. */
	private final class Outside implements CpuBus {
		@Override
		public @Nullable Device find(int address) {
			BusDevice found = level instanceof ServerLevel server ? BusLevel.find(server, worldPosition, address) : null;
			return found == null ? null : new Found(found);
		}

		@Override
		public int readBank(int bank, int offset) {
			BackplaneBlockEntity backplane = backplanes[bank];
			return backplane == null ? BackplaneBlockEntity.NO_MEMORY : backplane.read(offset);
		}

		@Override
		public void writeBank(int bank, int offset, int value) {
			BackplaneBlockEntity backplane = backplanes[bank];
			if (backplane != null) {
				backplane.write(offset, value);
				written |= 1 << bank;
			}
		}

		@Override
		public void fire() {
			BlockPos above = worldPosition.above();
			if (level.isEmptyBlock(above)) {
				level.playSound(null, worldPosition, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.4F + 0.8F);
				level.setBlockAndUpdate(above, BaseFireBlock.getState(level, above));
			}
		}
	}
}
