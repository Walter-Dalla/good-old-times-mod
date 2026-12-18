package com.goodoldtimes.portalgun;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The thin devices of the mod do not hold up what lies on them ({@code docs/modpack/portal-gun-dispositivos.md}):
 * a device block calls this when a neighbour changes, and when it is placed if its section says so.
 */
public final class FallingAbove {
	private FallingAbove() {
	}

	/** Sand, red sand or gravel right above {@code pos} falls. Nothing happens on the client. */
	public static void drop(Level level, BlockPos pos) {
		if (level.isClientSide()) {
			return;
		}
		BlockPos above = pos.above();
		BlockState state = level.getBlockState(above);
		if (state.is(Blocks.SAND) || state.is(Blocks.RED_SAND) || state.is(Blocks.GRAVEL)) {
			FallingBlockEntity.fall(level, above, state);
		}
	}
}
