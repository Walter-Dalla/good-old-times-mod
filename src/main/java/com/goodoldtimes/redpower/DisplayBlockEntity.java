package com.goodoldtimes.redpower;

import java.nio.ByteBuffer;

import com.goodoldtimes.redpower.control.DisplayRule;
import com.goodoldtimes.redpower.wiring.SignalNode;
import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The monitor in the world: a device of the bus whose registers are those of its {@link DisplayRule}. A ribbon cable
 * joins it on every side. The screen is sent only to who has it open ({@link DisplayMenu}): the block shows nothing of it.
 */
public class DisplayBlockEntity extends BlockEntity implements WireWorld.PlainNode, BusDevice, MenuProvider {
	private static final String SCREEN = "screen";
	private static final String KEYS = "keys";
	private static final String REGISTERS = "registers";
	private static final String ADDRESS = "address";
	private static final int DEFAULT_ADDRESS = 1;
	private static final int LARGEST_ADDRESS = 255;

	private final DisplayRule rule = new DisplayRule();
	private int address = DEFAULT_ADDRESS;

	public DisplayBlockEntity(BlockPos pos, BlockState state) {
		super(RedPowerControl.MONITOR_ENTITY, pos, state);
	}

	/** The screen, to be looked at. What changes it goes through {@link #write} and {@link #key}, which save it. */
	public DisplayRule rule() {
		return rule;
	}

	/** A key was typed on the screen; lost when the ring is full. */
	public void key(byte key) {
		rule.key(key);
		markUnsaved();
	}

	@Override
	public Component getDisplayName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	public DisplayMenu createMenu(int containerId, Inventory inventory, Player player) {
		return DisplayMenu.server(containerId, this, player);
	}

	@Override
	public SignalNode signalNode() {
		return CpuBlockEntity.NODE;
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
		return rule.read(register);
	}

	@Override
	public void write(int register, int value) {
		rule.write(register, value);
		markUnsaved();
	}

	void serverTick() {
		if (rule.tick()) {
			markUnsaved();
		}
	}

	/** Without telling the blocks around, which read nothing of it: a program writes a thousand times in a tick. */
	private void markUnsaved() {
		level.blockEntityChanged(worldPosition);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		DisplayRule fresh = new DisplayRule();
		rule.restore(bytes(input, SCREEN, fresh.screen()), bytes(input, KEYS, fresh.keys()),
				input.getIntArray(REGISTERS).orElseGet(fresh::registers));
		address = input.getIntOr(ADDRESS, DEFAULT_ADDRESS) & LARGEST_ADDRESS;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store(SCREEN, Codec.BYTE_BUFFER, ByteBuffer.wrap(rule.screen()));
		output.store(KEYS, Codec.BYTE_BUFFER, ByteBuffer.wrap(rule.keys()));
		output.putIntArray(REGISTERS, rule.registers());
		output.putInt(ADDRESS, address);
	}

	private static byte[] bytes(ValueInput input, String key, byte[] missing) {
		return input.read(key, Codec.BYTE_BUFFER).map(saved -> {
			byte[] bytes = new byte[saved.remaining()];
			saved.duplicate().get(bytes);
			return bytes;
		}).orElse(missing);
	}
}
