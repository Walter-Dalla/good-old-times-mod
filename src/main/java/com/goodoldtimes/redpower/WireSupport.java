package com.goodoldtimes.redpower;

import com.goodoldtimes.ic2.CableBlock;
import com.goodoldtimes.ic2.ExplosiveBlock;
import com.goodoldtimes.ic2.FoamBlock;
import com.goodoldtimes.ic2.ScaffoldBlock;
import com.goodoldtimes.portalgun.CheckpointBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SpawnerBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * What holds a wire or a gate that lies on a face of its block.
 *
 * <p>In 1.2.5 a neighbour holds when Forge calls the side it turns to the wire solid. That is any side of a normal
 * cube (a whole cube of a material that is not see-through), and of the other blocks only these: the top of an
 * upside-down slab, the four sides of farmland, the back of stairs and the top of upside-down stairs. No single
 * question of today's game gives that table: {@link BlockState#isFaceSturdy} also takes the bottom of a slab, of stairs
 * and of every low block, and does not take the side of farmland. So a whole cube is asked by its shape and by whether
 * it hides what is behind it, and the blocks that answer otherwise are named one by one in {@link #blockHolds}.
 */
public final class WireSupport {
	private WireSupport() {
	}

	/**
	 * Whether the neighbour of {@code wire} on {@code face} holds what lies on that face. A neighbour in a chunk that is
	 * not loaded holds, or the wires at the border of the loaded chunks would fall; and so does a block a piston moves.
	 */
	public static boolean holds(Level level, BlockPos wire, Direction face) {
		BlockPos pos = wire.relative(face);
		if (!LoadedLevel.isThere(level, pos)) {
			return true;
		}
		Direction side = face.getOpposite();
		LoadedLevel view = new LoadedLevel(level);
		if (view.getBlockEntity(pos) instanceof MicroHostBlockEntity host) {
			return host.supports(side);
		}
		return blockHolds(view, pos, view.getBlockState(pos), side) || view.missed();
	}

	private static boolean blockHolds(LoadedLevel level, BlockPos pos, BlockState state, Direction side) {
		Block block = state.getBlock();
		if (block == Blocks.MOVING_PISTON) {
			return true;
		}
		if (block instanceof PistonBaseBlock) {
			// Drawn back or not: the arm would push the wire away.
			return side != state.getValue(PistonBaseBlock.FACING);
		}
		if (block instanceof StairBlock || block instanceof SlabBlock && state.getValue(SlabBlock.TYPE) != SlabType.DOUBLE) {
			return side != Direction.DOWN && state.isFaceSturdy(level, pos, side);
		}
		if (block instanceof FarmlandBlock) {
			return side.getAxis().isHorizontal();
		}
		if (block instanceof ScaffoldBlock) {
			return side.getAxis().isVertical();
		}
		if (block instanceof CableBlock) {
			return state.getValue(CableBlock.FOAM) != CableBlock.Foam.NONE;
		}
		if (block instanceof SpawnerBlock || block instanceof FoamBlock || block instanceof CheckpointBlock) {
			return true;
		}
		// See-through to the rules of 1.2.5, whatever they look like.
		if (block == Blocks.GLOWSTONE || block instanceof TntBlock || block instanceof ExplosiveBlock) {
			return false;
		}
		return state.canOcclude() && Block.isShapeFullBlock(state.getBlockSupportShape(level, pos));
	}
}
