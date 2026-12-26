package com.goodoldtimes.redpower;

import java.nio.ByteBuffer;

import com.goodoldtimes.redpower.control.CpuCore;
import com.mojang.serialization.Codec;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The memory of a backplane, as long as its state says that it holds a module: 8 KiB, all 0 in a new one. Taking the
 * module out loses it.
 */
public class BackplaneBlockEntity extends BlockEntity {
	/** What the processor reads where there is no module. */
	static final int NO_MEMORY = 255;
	private static final String MEMORY = "memory";

	private byte @Nullable [] memory;

	public BackplaneBlockEntity(BlockPos pos, BlockState state) {
		super(RedPowerControl.BACKPLANE_ENTITY, pos, state);
		follow(state);
	}

	@Override
	@Deprecated
	public void setBlockState(BlockState state) {
		super.setBlockState(state);
		follow(state);
	}

	private void follow(BlockState state) {
		if (!state.getValue(BackplaneBlock.MODULE)) {
			memory = null;
		} else if (memory == null) {
			memory = new byte[CpuCore.MEMORY];
		}
	}

	/** 0-255. */
	int read(int offset) {
		return memory == null ? NO_MEMORY : memory[offset] & 0xFF;
	}

	/** Keeps the low 8 bits; nothing without a module. The caller marks the chunk to be saved. */
	void write(int offset, int value) {
		if (memory != null) {
			memory[offset] = (byte) value;
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		if (memory != null) {
			memory = CpuBlockEntity.memory(input, MEMORY);
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		if (memory != null) {
			output.store(MEMORY, Codec.BYTE_BUFFER, ByteBuffer.wrap(memory.clone()));
		}
	}
}
