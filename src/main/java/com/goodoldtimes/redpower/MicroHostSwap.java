package com.goodoldtimes.redpower;

import java.util.Collections;
import java.util.SortedMap;
import java.util.TreeMap;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A core enters a block of covers, or leaves one: the block becomes another and the covers go along, in memory,
 * inside one tick. Nothing drops, and the neighbours hear only when the new block has all it holds.
 * Spec: {@code docs/modpack/redpower-2-hospedeiro.md} § Contrato do núcleo.
 */
public final class MicroHostSwap {
	/** The clients learn of the block; no neighbour does, and the old block entity leaves without its notice of a break. */
	private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;

	private MicroHostSwap() {
	}

	/**
	 * Whether a core may go in a block: one of covers that leave it room, or a replaceable one with no creature where the
	 * core is solid. The same on the client. What holds the core up is for the caller to ask.
	 */
	public static boolean canPlace(Level level, BlockPos pos, HostCore core) {
		if (level.getBlockEntity(pos) instanceof MicroHostBlockEntity host) {
			return host.core() == null && (host.parts().isEmpty() || core.entersCoveredBlock()) && host.coversAccept(core);
		}
		return level.isInWorldBounds(pos) && level.getBlockState(pos).canBeReplaced()
				&& level.isUnobstructed(null, MicroHostBlockEntity.shapeOf(core.collisionBoxes()).move(pos));
	}

	/**
	 * Places a core that has no host yet, if {@link #canPlace}; the covers there go into the new block. On the server
	 * alone: a client that placed ahead would lose them.
	 *
	 * @param block the block of that kind of core
	 */
	public static boolean place(Level level, BlockPos pos, MicroHostBlock block, HostCore core) {
		if (level.isClientSide() || !canPlace(level, pos, core)) {
			return false;
		}
		SortedMap<Integer, MicroPart> covers = level.getBlockEntity(pos) instanceof MicroHostBlockEntity host
				? new TreeMap<>(host.parts()) : Collections.emptySortedMap();
		MicroHostBlockEntity entered = set(level, pos, MicroHostBlock.lit(block.defaultBlockState(), core));
		if (entered == null) {
			return false;
		}
		entered.receive(covers, core);
		core.placed();
		tellNeighbours(level, pos, block);
		return true;
	}

	/** Takes the core out of a block, which stays with its covers, or leaves when there is none. The items are the caller's. */
	static void removeCore(MicroHostBlockEntity host) {
		Level level = host.getLevel();
		HostCore leaving = host.releaseCore();
		if (level == null || leaving == null) {
			return;
		}
		BlockPos pos = host.getBlockPos();
		SortedMap<Integer, MicroPart> covers = new TreeMap<>(host.parts());
		if (covers.isEmpty()) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIETLY);
		} else {
			MicroHostBlockEntity left = set(level, pos, RedPowerMicro.BLOCK.defaultBlockState());
			if (left != null) {
				left.receive(covers, null);
			}
		}
		leaving.removed();
		tellNeighbours(level, pos, host.getBlockState().getBlock());
	}

	private static @Nullable MicroHostBlockEntity set(Level level, BlockPos pos, BlockState state) {
		// Its answer does not say whether the block is there: it is false too when a builder had set the same one, empty.
		level.setBlock(pos, state, QUIETLY);
		return level.getBlockState(pos).is(state.getBlock()) && level.getBlockEntity(pos) instanceof MicroHostBlockEntity host ? host : null;
	}

	private static void tellNeighbours(Level level, BlockPos pos, Block source) {
		level.getBlockState(pos).updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
		MicroHostBlockEntity.notifyAround(level, pos, source);
	}
}
