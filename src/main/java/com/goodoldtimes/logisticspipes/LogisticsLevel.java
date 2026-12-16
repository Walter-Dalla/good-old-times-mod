package com.goodoldtimes.logisticspipes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.transport.PipeMaterial;
import com.goodoldtimes.logisticspipes.routing.PathSearch;
import com.goodoldtimes.logisticspipes.routing.RouterNet;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Binds the routing rules to the world: one {@link RouterNet} per loaded dimension, on the server
 * only, and the item pipes as {@link PathSearch} sees them. Spec:
 * {@code docs/modpack/logistics-pipes-roteamento.md}.
 */
public final class LogisticsLevel {
	private static final Map<ServerLevel, Dimension> DIMENSIONS = new HashMap<>();

	/** A dimension's network, and where the pipe of each router in it is. */
	private record Dimension(RouterNet net, Map<UUID, BlockPos> pipes) {
	}

	private LogisticsLevel() {
	}

	/** Called once from {@link LogisticsBlocks#register()}. */
	static void register() {
		// Fired for a removed block and for an unloaded chunk alike.
		ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((blockEntity, level) -> {
			if (blockEntity instanceof LogisticsPipeBlockEntity pipe) {
				pipe.leaveNet();
			}
		});
		ServerLevelEvents.UNLOAD.register((server, level) -> DIMENSIONS.remove(level));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> DIMENSIONS.clear());
		LogisticsPipeBlockEntity.registerTagCodec();
		UseBlockCallback.EVENT.register(LogisticsPipeBlock::sneakingClick);
	}

	/** The network of {@code level}, made on first use and forgotten when the level unloads. */
	public static RouterNet of(ServerLevel level) {
		return dimension(level).net();
	}

	private static Dimension dimension(ServerLevel level) {
		return DIMENSIONS.computeIfAbsent(level, key -> new Dimension(new RouterNet(), new HashMap<>()));
	}

	/** The pipe of a router of {@code level}; null when it is not loaded or no longer in the network. */
	public static @Nullable LogisticsPipeBlockEntity pipe(ServerLevel level, UUID router) {
		BlockPos pos = dimension(level).pipes().get(router);
		if (pos == null || !level.hasChunkAt(pos) || !(level.getBlockEntity(pos) instanceof LogisticsPipeBlockEntity pipe)) {
			return null;
		}
		return !pipe.isRemoved() && pipe.net() != null && router.equals(pipe.routerId()) ? pipe : null;
	}

	/** The pipe at {@code pos} joined the network as {@code router}. */
	static void joined(ServerLevel level, UUID router, BlockPos pos) {
		dimension(level).pipes().put(router, pos.immutable());
	}

	/** The pipe at {@code pos} left the network; the level itself may have gone before it. */
	static void left(ServerLevel level, UUID router, BlockPos pos) {
		Dimension dimension = DIMENSIONS.get(level);
		if (dimension != null) {
			dimension.pipes().remove(router, pos);
		}
	}

	/** The logistics pipes next to the one at {@code start}, by position, each with its shortest path. */
	static Map<BlockPos, PathSearch.Found<BlockPos>> search(ServerLevel level, BlockPos start) {
		return PathSearch.search(start, new Pipes(level), PathSearch.DETECTION_COUNT, PathSearch.DETECTION_LENGTH);
	}

	static Direction direction(MjSide side) {
		return switch (side) {
			case DOWN -> Direction.DOWN;
			case UP -> Direction.UP;
			case NORTH -> Direction.NORTH;
			case SOUTH -> Direction.SOUTH;
			case WEST -> Direction.WEST;
			case EAST -> Direction.EAST;
		};
	}

	static MjSide side(Direction direction) {
		return switch (direction) {
			case DOWN -> MjSide.DOWN;
			case UP -> MjSide.UP;
			case NORTH -> MjSide.NORTH;
			case SOUTH -> MjSide.SOUTH;
			case WEST -> MjSide.WEST;
			case EAST -> MjSide.EAST;
		};
	}

	/** The item pipes of the loaded chunks, joined by their drawn arms; asking never loads a chunk. */
	private record Pipes(ServerLevel level) implements PathSearch.Graph<BlockPos> {
		@Override
		public List<PathSearch.Step<BlockPos>> neighbours(BlockPos pos) {
			BlockState state = level.getBlockState(pos);
			List<PathSearch.Step<BlockPos>> steps = new ArrayList<>();
			for (MjSide side : MjSide.values()) {
				Direction direction = direction(side);
				BlockPos next = pos.relative(direction);
				if (state.getValue(GenericPipeBlock.CONNECTED.get(direction)) && pipe(next) != null) {
					steps.add(new PathSearch.Step<>(side, next));
				}
			}
			return steps;
		}

		@Override
		public boolean routed(BlockPos pos) {
			return pipe(pos) instanceof LogisticsPipeBlockEntity;
		}

		@Override
		public boolean blocks(BlockPos pos) {
			ItemPipeBlockEntity pipe = pipe(pos);
			if (pipe == null) {
				return true;
			}
			PipeMaterial material = pipe.kind().material();
			return material == PipeMaterial.IRON || material == PipeMaterial.OBSIDIAN;
		}

		private @Nullable ItemPipeBlockEntity pipe(BlockPos pos) {
			return level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof ItemPipeBlockEntity pipe ? pipe : null;
		}
	}
}
