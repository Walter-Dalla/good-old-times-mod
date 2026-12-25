package com.goodoldtimes.redpower;

import java.util.Collections;
import java.util.SortedMap;
import java.util.TreeMap;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A core enters a block of covers, or leaves one: the block becomes another and the covers go along, in memory,
 * inside one tick. Nothing drops, and the neighbours hear only when the new block has all it holds. A block is taken up
 * and put down elsewhere, as a frame does, in the same order.
 * Spec: {@code docs/modpack/redpower-2-hospedeiro.md} § Contrato do núcleo.
 */
public final class MicroHostSwap {
	/** The clients learn of the block; no neighbour does, and the old block entity leaves without its notice of a break. */
	private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;

	/**
	 * A block of covers, with a core or not, taken up from the level: its state and what {@link MicroHostBlockEntity}
	 * saves, which has no position. Whoever lifted it owns it, and saves both if it outlives the tick.
	 */
	public record Lifted(BlockState state, CompoundTag data) {
		/** What {@link MicroHostBlockEntity#getRenderData} gave, for who draws the block out of its place; asks no level. */
		public Object renderData(HolderGetter.Provider registries) {
			return MicroHostBlockEntity.renderData(state, data, registries);
		}
	}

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

	/** {@link MicroHostBlockEntity#lift}. */
	static Lifted lift(MicroHostBlockEntity host, Level level) {
		BlockPos pos = host.getBlockPos();
		Lifted lifted = new Lifted(host.getBlockState(), host.saveCustomOnly(level.registryAccess()));
		HostCore leaving = host.releaseCore();
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIETLY);
		if (leaving != null) {
			leaving.lifted();
		}
		tellNeighbours(level, pos, lifted.state.getBlock());
		return lifted;
	}

	/**
	 * Puts down what was lifted, here or elsewhere, in the place of a replaceable block; false, with nothing changed, when
	 * there is another. On the server alone. The core is asked at once whether it stays, so what holds it lands first.
	 */
	public static boolean land(Level level, BlockPos pos, Lifted lifted) {
		if (level.isClientSide() || !level.isInWorldBounds(pos) || !level.getBlockState(pos).canBeReplaced()) {
			return false;
		}
		MicroHostBlockEntity down = set(level, pos, lifted.state);
		if (down == null) {
			return false;
		}
		down.receive(lifted.data);
		if (down.core() != null) {
			down.core().landed();
		}
		tellNeighbours(level, pos, lifted.state.getBlock());
		return true;
	}

	private static @Nullable MicroHostBlockEntity set(Level level, BlockPos pos, BlockState state) {
		// Its answer does not say whether the block is there: it is false too when a builder had set the same one, empty.
		level.setBlock(pos, state, QUIETLY);
		return level.getBlockState(pos).is(state.getBlock()) && level.getBlockEntity(pos) instanceof MicroHostBlockEntity host ? host : null;
	}

	/** Takes an empty block out, on the server. */
	static void remove(Level level, BlockPos pos) {
		if (WireWorld.of(level).canWorkOut(pos)) {
			level.removeBlock(pos, false);
			return;
		}
		// The game would tell the blocks in a chunk that is not there, and load it.
		Block source = level.getBlockState(pos).getBlock();
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIETLY);
		tellNeighbours(level, pos, source);
	}

	private static void tellNeighbours(Level level, BlockPos pos, Block source) {
		WireWorld.tellShape(level, pos, level.getBlockState(pos), Block.UPDATE_ALL);
		MicroHostBlockEntity.notifyAround(level, pos, source);
	}
}
