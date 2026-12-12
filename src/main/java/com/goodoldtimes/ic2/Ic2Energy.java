package com.goodoldtimes.ic2;

import java.util.HashMap;
import java.util.Map;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.energy.EuNetwork;
import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuPos;
import com.goodoldtimes.ic2.energy.EuSide;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Binds the EU network rules to the world: the lookup that finds the node of a block, one
 * {@link EuNetwork} per loaded level, the conversions between game and network positions, and
 * the explosion of a machine that took a packet above its limit.
 */
public final class Ic2Energy {
	/** The EU node of a block, id {@code good-old-times:eu}; no context. */
	public static final BlockApiLookup<EuNode, Void> EU = BlockApiLookup.get(GoodOldTimes.id("eu"), EuNode.class, Void.class);

	/** Explosion power of a machine blown up by a packet above its limit. */
	private static final float EXPLOSION_POWER = 2.5F;

	private static final Map<ServerLevel, EuNetwork> NETWORKS = new HashMap<>();

	private Ic2Energy() {
	}

	/** Called once from {@code Ic2.register()}. */
	static void register() {
		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register(Ic2Energy::onBlockEntityLoad);
		ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register(Ic2Energy::onBlockEntityUnload);
		ServerLevelEvents.UNLOAD.register((server, level) -> NETWORKS.remove(level));
	}

	/**
	 * The network of {@code level}, made on first use and forgotten when the level unloads. It
	 * sees only loaded chunks: a position whose chunk is not loaded holds no node, and asking
	 * never loads a chunk.
	 */
	public static EuNetwork network(ServerLevel level) {
		return NETWORKS.computeIfAbsent(level, Ic2Energy::create);
	}

	private static EuNetwork create(ServerLevel level) {
		return new EuNetwork(pos -> {
			BlockPos blockPos = blockPos(pos);
			if (!level.isLoaded(blockPos)) {
				return null;
			}
			return EU.find(level, blockPos, null);
		}, excess -> {
		});
	}

	/**
	 * Tells the network of {@code level} that a node appeared at {@code pos}. Does nothing while
	 * the level has no network yet: there is no path to forget.
	 */
	public static void nodeAdded(ServerLevel level, BlockPos pos) {
		EuNetwork network = NETWORKS.get(level);
		if (network != null) {
			network.nodeAdded(euPos(pos));
		}
	}

	/** Tells the network of {@code level} that the node at {@code pos} left; as {@link #nodeAdded}. */
	public static void nodeRemoved(ServerLevel level, BlockPos pos) {
		EuNetwork network = NETWORKS.get(level);
		if (network != null) {
			network.nodeRemoved(euPos(pos));
		}
	}

	private static void onBlockEntityLoad(BlockEntity blockEntity, ServerLevel level) {
		if (blockEntity instanceof EuNode) {
			nodeAdded(level, blockEntity.getBlockPos());
		}
	}

	private static void onBlockEntityUnload(BlockEntity blockEntity, ServerLevel level) {
		if (blockEntity instanceof EuNode) {
			nodeRemoved(level, blockEntity.getBlockPos());
		}
	}

	/**
	 * A machine took a packet above its limit: the block is removed without dropping itself (its
	 * content still spills) and explodes, breaking blocks around it.
	 */
	public static void explodeMachine(ServerLevel level, BlockPos pos) {
		level.removeBlock(pos, false);
		level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, EXPLOSION_POWER, Level.ExplosionInteraction.BLOCK);
	}

	public static EuPos euPos(BlockPos pos) {
		return new EuPos(pos.getX(), pos.getY(), pos.getZ());
	}

	public static BlockPos blockPos(EuPos pos) {
		return new BlockPos(pos.x(), pos.y(), pos.z());
	}

	public static EuSide euSide(Direction direction) {
		return switch (direction) {
			case DOWN -> EuSide.DOWN;
			case UP -> EuSide.UP;
			case NORTH -> EuSide.NORTH;
			case SOUTH -> EuSide.SOUTH;
			case WEST -> EuSide.WEST;
			case EAST -> EuSide.EAST;
		};
	}

	public static Direction direction(EuSide side) {
		return switch (side) {
			case DOWN -> Direction.DOWN;
			case UP -> Direction.UP;
			case NORTH -> Direction.NORTH;
			case SOUTH -> Direction.SOUTH;
			case WEST -> Direction.WEST;
			case EAST -> Direction.EAST;
		};
	}
}
