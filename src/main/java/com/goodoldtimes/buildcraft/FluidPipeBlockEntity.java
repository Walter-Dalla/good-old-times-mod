package com.goodoldtimes.buildcraft;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** The block entity of the pipes that carry liquids, {@code good-old-times:fluid_pipe}. */
public class FluidPipeBlockEntity extends GenericPipeBlockEntity {
	public FluidPipeBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftTransport.FLUID_PIPE, pos, state);
	}

	/** What the fluid lookup finds on {@code side}; null = no liquid goes in on that face. */
	public @Nullable Storage<FluidVariant> fluidStorage(Direction side) {
		return null;
	}
}
