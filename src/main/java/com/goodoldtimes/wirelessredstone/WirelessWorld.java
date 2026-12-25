package com.goodoldtimes.wirelessredstone;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.wirelessredstone.WirelessNode.Receiver;
import com.goodoldtimes.wirelessredstone.WirelessNode.Transmitter;
import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.goodoldtimes.wirelessredstone.ether.Ether.Node;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Wireless Redstone: the ether in the world. It reaches the receivers the ether wants told, waking
 * the chunk of one that is far, and does at the end of the server's tick what a load may not do.
 */
public final class WirelessWorld {
	private static final int WAKE_TICKS = 40;
	/** Radius 1 is the least at which the scheduled ticks of the chunk run, so a repeater beside the receiver moves. */
	private static final int WAKE_RADIUS = 1;

	/** The chunk ticket that wakes a far receiver, {@code good-old-times:wireless_wake}: 40 ticks, not saved. */
	public static final TicketType WAKE = Registry.register(BuiltInRegistries.TICKET_TYPE, GoodOldTimes.id("wireless_wake"),
			new TicketType(WAKE_TICKS, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION));

	private record LoadedNode(Node node, int frequency, boolean receiver) {
	}

	/** Chunks whose emitters are to be verified, block entities that loaded, receivers to wake, each with the ticks it may still wait. */
	private static final Map<LevelChunk, Integer> LOADED_CHUNKS = new LinkedHashMap<>();
	private static final Map<LoadedNode, Integer> LOADED_NODES = new LinkedHashMap<>();
	private static final Map<Node, Integer> WAKES = new LinkedHashMap<>();
	/** Far blocks whose jam ended; they wait until their chunk is there, as its ticket does. */
	private static final Set<Node> FREED = new LinkedHashSet<>();
	/** The receiver being registered after a load, which is told apart and wakes nothing. */
	private static @Nullable Node registering;

	private WirelessWorld() {
	}

	static void register() {
		ServerChunkEvents.CHUNK_LOAD.register((level, chunk, isNew) -> LOADED_CHUNKS.put(chunk, WAKE_TICKS));
		JamServer.register();
		BoltServer.register();
		ServerTickEvents.END_SERVER_TICK.register(WirelessWorld::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> clear());
	}

	static void queueLoaded(Node node, int frequency, boolean receiver) {
		LOADED_NODES.put(new LoadedNode(node, frequency, receiver), WAKE_TICKS);
	}

	/** Tells a receiver its frequency's state now, or wakes its chunk to tell it there. */
	static void tell(MinecraftServer server, Node node, boolean on) {
		ServerLevel level = EtherState.level(server, node);
		if (level == null || node.equals(registering)) {
			return;
		}
		BlockPos pos = pos(node);
		if (isTicking(level, pos)) {
			if (blockEntity(level, pos) instanceof Receiver receiver) {
				receiver.frequencyChanged(on);
			}
			return;
		}
		wake(level, pos);
		WAKES.put(node, WAKE_TICKS);
	}

	/** Wakes the chunk of a block whose jam ended, which enters the ether again when it is there. */
	static void wakeFreed(ServerLevel level, Node node) {
		wake(level, pos(node));
		FREED.add(node);
	}

	/** The block left the ether, or its own load has put it back. */
	static void forgetFreed(Node node) {
		FREED.remove(node);
	}

	private static void wake(ServerLevel level, BlockPos pos) {
		level.getChunkSource().addTicketWithRadius(WAKE, ChunkPos.containing(pos), WAKE_RADIUS);
	}

	private static void tick(MinecraftServer server) {
		verifyLoadedChunks(server);
		confirmLoadedNodes(server);
		returnFreed(server);
		tellWoken(server);
		JamServer.tick(server);
		BoltServer.tick();
	}

	private static void clear() {
		JamServer.clear();
		BoltServer.clear();
		LOADED_CHUNKS.clear();
		LOADED_NODES.clear();
		WAKES.clear();
		FREED.clear();
	}

	/** Drops the emitters of the chunks that loaded that have no block any more. */
	private static void verifyLoadedChunks(MinecraftServer server) {
		for (Map.Entry<LevelChunk, Integer> entry : take(LOADED_CHUNKS)) {
			LevelChunk chunk = entry.getKey();
			ServerLevel level = (ServerLevel) chunk.getLevel();
			ChunkPos at = chunk.getPos();
			// A chunk that unloaded meanwhile holds no block entity: verified, it would lose its emitters.
			if (level.getChunkSource().getChunkNow(at.x(), at.z()) != chunk) {
				waitMore(LOADED_CHUNKS, entry);
				continue;
			}
			Map<BlockPos, BlockEntity> blockEntities = chunk.getBlockEntities();
			EtherState.get(server).dropOrphans(level.dimension().identifier().toString(), at.x(), at.z(),
					(frequency, node) -> blockEntities.get(pos(node)) instanceof Transmitter transmitter && transmitter.frequency() == frequency);
		}
	}

	/** Puts the block entities that loaded back in the ether, the transmitters first: a receiver reads a settled ether. */
	private static void confirmLoadedNodes(MinecraftServer server) {
		List<Map.Entry<LoadedNode, Integer>> loaded = take(LOADED_NODES);
		loaded.stream().filter(entry -> !entry.getKey().receiver()).forEach(entry -> confirm(server, entry));
		loaded.stream().filter(entry -> entry.getKey().receiver()).forEach(entry -> confirm(server, entry));
	}

	/** A load forgets the jam, and a wait a jammer that loaded before it had started; near a working jammer the wait begins again. */
	private static void confirm(MinecraftServer server, Map.Entry<LoadedNode, Integer> entry) {
		Node node = entry.getKey().node();
		int frequency = entry.getKey().frequency();
		ServerLevel level = EtherState.level(server, node);
		if (level == null) {
			return;
		}
		BlockEntity blockEntity = blockEntity(level, pos(node));
		if (blockEntity == null) {
			waitMore(LOADED_NODES, entry);
		} else if (blockEntity instanceof Transmitter transmitter && transmitter.frequency() == frequency) {
			JamServer.forget(node);
			JamServer.entered(level, node);
			EtherState.get(server).setTransmitter(frequency, node, transmitter.transmits());
		} else if (blockEntity instanceof Receiver receiver && receiver.frequency() == frequency) {
			JamServer.forget(node);
			JamServer.entered(level, node);
			Ether ether = EtherState.get(server).ether();
			registering = node;
			try {
				ether.addReceiver(frequency, node);
			} finally {
				registering = null;
			}
			// Told here even where nothing ticks: a ticket at each load would wake a line of receivers chunk by chunk.
			receiver.frequencyChanged(ether.isOn(frequency));
		}
	}

	/** Puts the far blocks whose jam ended back in the ether, where their chunk did not have to load for that. */
	private static void returnFreed(MinecraftServer server) {
		List<Node> freed = List.copyOf(FREED);
		FREED.clear();
		for (Node node : freed) {
			ServerLevel level = EtherState.level(server, node);
			if (level == null || JamServer.isJammed(node)) {
				continue;
			}
			if (isPresent(level, node)) {
				JamServer.release(level, node);
			} else {
				FREED.add(node);
			}
		}
	}

	/** Tells the woken receivers whose chunk now ticks the state their frequency has by now. */
	private static void tellWoken(MinecraftServer server) {
		for (Map.Entry<Node, Integer> entry : take(WAKES)) {
			Node node = entry.getKey();
			ServerLevel level = EtherState.level(server, node);
			if (level == null) {
				continue;
			}
			BlockPos pos = pos(node);
			if (isTicking(level, pos)) {
				if (!JamServer.isJammed(node) && blockEntity(level, pos) instanceof Receiver receiver) {
					receiver.frequencyChanged(WirelessNode.isOn(server, receiver.frequency()));
				}
			} else if (chunk(level, pos) == null) {
				// The ticket's own time only runs once the chunk is there.
				WAKES.putIfAbsent(node, entry.getValue());
			} else if (!waitMore(WAKES, entry)) {
				GoodOldTimes.LOGGER.warn("Wireless ether: the receiver at {} was not woken in time; it is told when its chunk loads", node);
			}
		}
	}

	/** Empties a queue into a list, so that what the work queues waits for the next tick. */
	private static <T> List<Map.Entry<T, Integer>> take(Map<T, Integer> queue) {
		List<Map.Entry<T, Integer>> taken = new ArrayList<>();
		queue.forEach((key, ticks) -> taken.add(Map.entry(key, ticks)));
		queue.clear();
		return taken;
	}

	/** Puts an entry back for the next tick; false when its time is over. */
	private static <T> boolean waitMore(Map<T, Integer> queue, Map.Entry<T, Integer> entry) {
		if (entry.getValue() <= 0) {
			return false;
		}
		queue.putIfAbsent(entry.getKey(), entry.getValue() - 1);
		return true;
	}

	static BlockPos pos(Node node) {
		return new BlockPos(node.x(), node.y(), node.z());
	}

	/** The block entity at a position whose chunk is loaded, else null; never loads. */
	static @Nullable BlockEntity blockEntity(ServerLevel level, BlockPos pos) {
		LevelChunk chunk = chunk(level, pos);
		return chunk == null ? null : chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.IMMEDIATE);
	}

	static boolean isPresent(ServerLevel level, Node node) {
		return chunk(level, pos(node)) != null;
	}

	private static @Nullable LevelChunk chunk(ServerLevel level, BlockPos pos) {
		return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
	}

	private static boolean isTicking(ServerLevel level, BlockPos pos) {
		return chunk(level, pos) != null && level.shouldTickBlocksAt(ChunkPos.pack(pos));
	}
}
