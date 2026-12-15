package com.goodoldtimes.logisticspipes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
	private static final Map<ServerLevel, RouterNet> NETS = new HashMap<>();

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
		ServerLevelEvents.UNLOAD.register((server, level) -> NETS.remove(level));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> NETS.clear());
	}

	/** The network of {@code level}, made on first use and forgotten when the level unloads. */
	public static RouterNet of(ServerLevel level) {
		return NETS.computeIfAbsent(level, key -> new RouterNet());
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
			return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ItemPipeBlockEntity pipe ? pipe : null;
		}
	}
}
