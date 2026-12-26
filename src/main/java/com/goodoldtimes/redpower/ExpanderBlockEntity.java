package com.goodoldtimes.redpower;

import com.goodoldtimes.redpower.wiring.SignalEngine;
import com.goodoldtimes.redpower.wiring.SignalNode;
import com.goodoldtimes.redpower.wiring.WireClass;
import com.goodoldtimes.redpower.wiring.WireMask;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The I/O expander in the world: a device of the bus that reads the sixteen channels of the bundled cable at its back and
 * lights those a program asks for. A channel is one bit, the lowest for white. The other three sides join the ribbon cable.
 *
 * <p>What a program asks for is lit {@link #DELAY} ticks later, by a block tick, which the game saves with the chunk.
 *
 * <p>Spec: {@code RedPowerControl-2.0pr5b2/eloraam/control/TileIOExpander.java}.
 */
public class ExpanderBlockEntity extends BlockEntity implements WireWorld.PlainNode, BusDevice {
	private static final String INPUTS = "inputs";
	private static final String OUTPUTS = "outputs";
	private static final String ASKED = "asked";
	private static final String ADDRESS = "address";
	private static final int DEFAULT_ADDRESS = 3;
	private static final int BYTE = 0xFF;
	private static final int CHANNELS = 16;
	private static final int ALL_CHANNELS = 0xFFFF;
	private static final int DELAY = 2;
	private static final int FLOOR = 0;

	private final SignalNode node = new Node();
	private int inputs;
	private int outputs;
	/** The outputs a program wrote last; {@link #outputs} until the next block tick takes them. */
	private int asked;
	private int address = DEFAULT_ADDRESS;

	public ExpanderBlockEntity(BlockPos pos, BlockState state) {
		super(RedPowerControl.EXPANDER_ENTITY, pos, state);
	}

	/** Four edges on the floor: the bundled cable on one, the bus on the others. */
	private final class Node implements SignalNode {
		@Override
		public int offered() {
			return WireMask.edgesOn(FLOOR);
		}

		@Override
		public int connectClass(int face) {
			return face == cableSide().get3DDataValue() ? WireClass.CABLE : WireClass.RIBBON;
		}

		@Override
		public int cornerMode() {
			return 0;
		}

		@Override
		public int powering(int channel) {
			return channel > 0 && (outputs >> channel - 1 & 1) != 0 ? cablePlace() : 0;
		}

		@Override
		public void inputChanged() {
			readInputs();
		}
	}

	private Direction cableSide() {
		return getBlockState().getValue(ExpanderBlock.FACING).getOpposite();
	}

	private int cablePlace() {
		return 1 << WireMask.edge(FLOOR, cableSide().get3DDataValue());
	}

	@Override
	public SignalNode signalNode() {
		return node;
	}

	/** Reads the cable again. While its chunk is not there, what was read before stays. */
	void readInputs() {
		if (!(level instanceof ServerLevel server) || !LoadedLevel.isThere(server, worldPosition.relative(cableSide()))) {
			return;
		}
		WireWorld world = WireWorld.of(server);
		int lit = 0;
		for (int channel = 0; channel < CHANNELS; channel++) {
			if (SignalEngine.powered(world, WireWorld.cell(worldPosition), cablePlace(), channel + 1) > 0) {
				lit |= 1 << channel;
			}
		}
		if (lit != inputs) {
			inputs = lit;
			markUnsaved();
		}
	}

	/** The block tick: lights what was asked for. The inputs are read before the cable hears of it, and again when it answers. */
	void applyOutputs() {
		if (level instanceof ServerLevel server && outputs != asked) {
			outputs = asked;
			readInputs();
			markUnsaved();
			WireWorld.plainNodeChanged(server, worldPosition);
			redraw();
		}
	}

	@Override
	public int address() {
		return address;
	}

	@Override
	public void address(int address) {
		this.address = address & BYTE;
		setChanged();
	}

	/** 0 and 1 the inputs, 2 and 3 the outputs asked for, lit already or not; the low byte first. */
	@Override
	public int read(int register) {
		return switch (register) {
			case 0 -> inputs & BYTE;
			case 1 -> inputs >> 8;
			case 2 -> asked & BYTE;
			case 3 -> asked >> 8;
			default -> 0;
		};
	}

	/** 0 and 2 the low byte of the outputs, 1 and 3 the high one. */
	@Override
	public void write(int register, int value) {
		switch (register) {
			case 0, 2 -> ask(asked & ~BYTE | value & BYTE);
			case 1, 3 -> ask(asked & BYTE | (value & BYTE) << 8);
			default -> {
			}
		}
	}

	/** A second write before the first is lit does not put it off: the game keeps the tick asked for first. */
	private void ask(int outputs) {
		asked = outputs;
		markUnsaved();
		level.scheduleTick(worldPosition, getBlockState().getBlock(), DELAY);
	}

	/** Without telling the blocks around, which read nothing of it. */
	private void markUnsaved() {
		level.blockEntityChanged(worldPosition);
	}

	/** On the server it sends the outputs; on a client it builds the section again. */
	private void redraw() {
		level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	/** The outputs lit now, an {@link Integer}: what the lamps show. */
	@Override
	public Object getRenderData() {
		return outputs;
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		int before = outputs;
		inputs = input.getIntOr(INPUTS, 0) & ALL_CHANNELS;
		outputs = input.getIntOr(OUTPUTS, 0) & ALL_CHANNELS;
		asked = input.getIntOr(ASKED, outputs) & ALL_CHANNELS;
		address = input.getIntOr(ADDRESS, DEFAULT_ADDRESS) & BYTE;
		if (level != null && level.isClientSide() && outputs != before) {
			redraw();
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt(INPUTS, inputs);
		output.putInt(OUTPUTS, outputs);
		output.putInt(ASKED, asked);
		output.putInt(ADDRESS, address);
	}
}
