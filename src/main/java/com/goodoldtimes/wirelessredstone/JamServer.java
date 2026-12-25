package com.goodoldtimes.wirelessredstone;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.wirelessredstone.WirelessNode.Receiver;
import com.goodoldtimes.wirelessredstone.WirelessNode.Transmitter;
import com.goodoldtimes.wirelessredstone.WirelessNode.Tuned;
import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.goodoldtimes.wirelessredstone.ether.Ether.Node;
import com.goodoldtimes.wirelessredstone.ether.JamRule;
import com.goodoldtimes.wirelessredstone.ether.RepRule;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Who is jammed, and for how long: wireless blocks by position, living creatures by id. Nothing is
 * saved, and a block whose chunk loads again is free.
 *
 * <p>A jammed block is out of the ether: a transmitter drives nothing and a receiver hears nothing.
 * When its term ends it enters again with the signal it has then.
 *
 * <p>The working jammer blocks are known here by position, each with the point its bolts leave from.
 * They are not saved either: each says so again when it loads.
 */
public final class JamServer {
	/** The damage of a bolt, {@code good-old-times:bolt}. */
	public static final ResourceKey<DamageType> BOLT = ResourceKey.create(Registries.DAMAGE_TYPE, GoodOldTimes.id("bolt"));

	/** The clock of a creature, {@link JamRule#PLAYER} or {@link JamRule#MOB}. */
	private record CreatureClock(JamRule rule, int clock) {
	}

	/**
	 * The clock of a wireless block.
	 *
	 * @param isOut whether a jam took it out of the ether, so that the end of the clock puts it back
	 */
	private record NodeClock(int clock, boolean isOut) {
	}

	/** What {@link #inRange} finds. Jammed blocks are among the nodes. */
	public record InRange(List<BlockPos> nodes, List<LivingEntity> creatures) {
	}

	private static final Map<Node, NodeClock> NODES = new LinkedHashMap<>();
	private static final Map<UUID, CreatureClock> CREATURES = new HashMap<>();
	/** The working jammers, each with the point its bolts leave from; of two as near as each other the first acts, as in 1.2.5. */
	private static final SortedMap<Node, Vec3> JAMMERS = new TreeMap<>();

	private JamServer() {
	}

	static void register() {
		// The original forgets a creature that dies or leaves.
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> CREATURES.remove(entity.getUUID()));
		ServerPlayConnectionEvents.DISCONNECT.register((listener, server) -> CREATURES.remove(listener.getPlayer().getUUID()));
	}

	/**
	 * A jammer block works, which it does with no redstone signal, or stands still. It is called when the
	 * block is placed, when its input changes, when it turns, and from its loaded notice with the input
	 * that was saved: this only takes note, and never asks the level for a chunk.
	 *
	 * <p>The unload of its chunk is no call. In 1.2.5 it takes the block entity off the world's list and
	 * nothing more ({@code WorldChunk.java:646-647}, {@code World.java:1338-1345}, {@code :1743-1745}); the
	 * jammer leaves only when it gets a signal or is really removed ({@code TileRPJammer.java:38-59},
	 * {@code :135-143}).
	 *
	 * @param focus the point its bolts leave from
	 */
	public static void setJammer(ServerLevel level, BlockPos pos, Vec3 focus, boolean working) {
		if (working) {
			JAMMERS.put(EtherState.node(level, pos), focus);
		} else {
			removeJammer(level, pos);
		}
	}

	/** The jammer block left the world, which an unload is not. The jams it made end with their terms. */
	public static void removeJammer(ServerLevel level, BlockPos pos) {
		JAMMERS.remove(EtherState.node(level, pos));
	}

	/**
	 * Starts the wait for a bolt at a wireless block within a jammer's range. One already jammed waits
	 * as well, as in 1.2.5: it no longer counts as jammed, but stays out of the ether until the next
	 * bolt or the end of the wait.
	 */
	public static void jamNodeSometime(ServerLevel level, BlockPos pos) {
		Node node = EtherState.node(level, pos);
		NodeClock now = NODES.get(node);
		NODES.put(node, new NodeClock(JamRule.BLOCK.start(level.getRandom()::nextInt), now != null && now.isOut()));
	}

	/**
	 * Jams a wireless block. Where there is none, or it is tuned to nothing, a jam there is ended.
	 *
	 * <p>A jammed block tuned to another frequency calls this again after it left the old one: leaving
	 * forgets the jam. One whose chunk is not loaded keeps the clock it has, see {@link #fireAt(MinecraftServer, Node)}.
	 *
	 * @param ticks how long; a bolt gives {@link JamRule#term}
	 */
	public static void jamNode(ServerLevel level, BlockPos pos, int ticks) {
		Node node = EtherState.node(level, pos);
		if (!WirelessWorld.isPresent(level, node)) {
			return;
		}
		if (!(WirelessWorld.blockEntity(level, pos) instanceof Tuned tuned) || tuned.frequency() == Ether.NO_FREQUENCY) {
			freeNode(level, pos);
			return;
		}
		NODES.put(node, new NodeClock(ticks, true));
		EtherState state = EtherState.get(level.getServer());
		if (tuned instanceof Transmitter) {
			state.removeTransmitter(tuned.frequency(), node);
		}
		if (tuned instanceof Receiver) {
			state.ether().removeReceiver(tuned.frequency(), node);
		}
		tuned.jammed(true);
	}

	/** Ends the jam of a wireless block, or its wait for a bolt. */
	public static void freeNode(ServerLevel level, BlockPos pos) {
		Node node = EtherState.node(level, pos);
		NodeClock clock = NODES.remove(node);
		if (clock != null && clock.isOut()) {
			release(level, node);
		}
	}

	/** Whether the wireless block at a position is jammed. */
	public static boolean isJammed(ServerLevel level, BlockPos pos) {
		return isJammed(EtherState.node(level, pos));
	}

	static boolean isJammed(Node node) {
		NodeClock clock = NODES.get(node);
		return clock != null && JamRule.isJammed(clock.clock());
	}

	/** Forgets a block that left the ether or loaded again, telling it nothing. */
	static void forget(Node node) {
		NODES.remove(node);
		WirelessWorld.forgetFreed(node);
	}

	/**
	 * Jams a living creature: the devices in the hand of a jammed player stop. Only a bolt that hurts it
	 * does this; a dead one is not marked.
	 */
	public static void jamEntity(LivingEntity entity, int ticks) {
		if (entity.isAlive()) {
			CREATURES.put(entity.getUUID(), new CreatureClock(entity instanceof Player ? JamRule.PLAYER : JamRule.MOB, ticks));
		}
	}

	/** Whether a living creature is jammed. */
	public static boolean isJammed(LivingEntity entity) {
		CreatureClock creature = CREATURES.get(entity.getUUID());
		return creature != null && JamRule.isJammed(creature.clock());
	}

	/**
	 * The wireless blocks nearer than 10 blocks to a point, the highest x first, and the living
	 * creatures up to 10 blocks from it. The place of a player is that of the eyes, as in 1.2.5.
	 */
	public static InRange inRange(ServerLevel level, Vec3 point) {
		Ether ether = EtherState.get(level.getServer()).ether();
		String dimension = level.dimension().identifier().toString();
		SortedSet<Node> nodes = new TreeSet<>();
		for (int frequency = 1; frequency <= Ether.MAX_FREQUENCY; frequency++) {
			nodes.addAll(ether.emitters(frequency).keySet());
			nodes.addAll(ether.receivers(frequency));
		}
		nodes.addAll(NODES.keySet());
		List<BlockPos> blocks = nodes.stream()
				.filter(node -> node.dimension().equals(dimension) && JamRule.isInRange(point.distanceToSqr(node.x(), node.y(), node.z())))
				.map(WirelessWorld::pos)
				.toList();
		AABB box = new AABB(point, point).inflate(RepRule.RANGE);
		List<LivingEntity> creatures = level.getEntitiesOfClass(LivingEntity.class, box,
				entity -> entity.isAlive() && !entity.isSpectator() && RepRule.reachesCreature(point.distanceToSqr(aim(entity))));
		return new InRange(blocks, creatures);
	}

	/** Where a bolt aims at a creature: the feet, or a player's eyes. */
	public static Vec3 aim(LivingEntity entity) {
		return entity instanceof Player ? entity.getEyePosition() : entity.position();
	}

	/** Runs every clock one tick. */
	static void tick(MinecraftServer server) {
		for (Map.Entry<Node, NodeClock> entry : List.copyOf(NODES.entrySet())) {
			Node node = entry.getKey();
			if (!NODES.containsKey(node)) {
				continue;
			}
			JamRule.Step step = JamRule.BLOCK.tick(entry.getValue().clock(), () -> isJammerNear(node));
			if (step.event() != JamRule.Event.FREE) {
				NODES.put(node, new NodeClock(step.clock(), entry.getValue().isOut()));
				if (step.event() == JamRule.Event.BOLT) {
					fireAt(server, node);
				}
				continue;
			}
			NODES.remove(node);
			ServerLevel level = EtherState.level(server, node);
			if (entry.getValue().isOut() && level != null) {
				release(level, node);
			}
		}
		for (Map.Entry<UUID, CreatureClock> entry : new ArrayList<>(CREATURES.entrySet())) {
			JamRule rule = entry.getValue().rule();
			JamRule.Step step = rule.tick(entry.getValue().clock(), () -> isJammerNear(entity(server, entry.getKey())));
			if (step.event() == JamRule.Event.FREE) {
				CREATURES.remove(entry.getKey());
			} else {
				CREATURES.put(entry.getKey(), new CreatureClock(rule, step.clock()));
				if (step.event() == JamRule.Event.BOLT) {
					fireAt(entity(server, entry.getKey()));
				}
			}
		}
	}

	static void clear() {
		NODES.clear();
		CREATURES.clear();
		JAMMERS.clear();
	}

	/** Whether a working jammer has a wireless block in range: its jam is then renewed when the term is over. */
	private static boolean isJammerNear(Node node) {
		return nearestJammer(node) != null;
	}

	/** Whether a working jammer has a creature in range; one that is in no loaded place is near none. */
	private static boolean isJammerNear(@Nullable LivingEntity entity) {
		return entity != null && nearestJammer(entity) != null;
	}

	/**
	 * Fires a bolt from the nearest jammer at a wireless block, which it jams on arrival ({@code TileRPJammer.java:119-123}).
	 *
	 * <p>Nothing here loads a chunk, and that is a difference: in 1.2.5 the look at the block loaded it, and
	 * the bolt flew with nobody near ({@code RedstoneEther.java:297-316}). Here no bolt flies at a block whose
	 * chunk is not loaded. One already jammed stays so for another {@link JamRule#TIMEOUT}, as after a bolt;
	 * one that still waits goes on waiting, and is hit only once its chunk is loaded.
	 */
	private static void fireAt(MinecraftServer server, Node node) {
		ServerLevel level = EtherState.level(server, node);
		Vec3 from = nearestJammer(node);
		BlockPos pos = WirelessWorld.pos(node);
		if (level != null && from != null && WirelessWorld.blockEntity(level, pos) instanceof Tuned tuned) {
			BoltServer.fire(level, from, tuned.focus(pos), pos);
		}
	}

	/** Fires a bolt from the nearest jammer at a creature, which it jams only by hurting it ({@code TileRPJammer.java:125-129}). */
	private static void fireAt(@Nullable LivingEntity entity) {
		if (entity != null && entity.level() instanceof ServerLevel level) {
			Vec3 from = nearestJammer(entity);
			if (from != null) {
				BoltServer.fire(level, from, aim(entity), null);
			}
		}
	}

	private static @Nullable Vec3 nearestJammer(Node node) {
		return nearestJammer(node.dimension(), new Vec3(node.x(), node.y(), node.z()));
	}

	private static @Nullable Vec3 nearestJammer(LivingEntity entity) {
		return nearestJammer(entity.level().dimension().identifier().toString(), aim(entity));
	}

	/**
	 * The point the bolts of the nearest working jammer leave from, or null with none nearer than
	 * {@link JamRule#RANGE}. The distance is between the corners of the two blocks, or from the corner of
	 * the jammer to the place of a creature ({@code RedstoneEther.java:82-88}, {@code :418-446}).
	 */
	private static @Nullable Vec3 nearestJammer(String dimension, Vec3 target) {
		Vec3 focus = null;
		double nearest = Double.POSITIVE_INFINITY;
		for (Map.Entry<Node, Vec3> jammer : JAMMERS.entrySet()) {
			Node at = jammer.getKey();
			double distance = target.distanceToSqr(at.x(), at.y(), at.z());
			if (at.dimension().equals(dimension) && JamRule.isInRange(distance) && distance < nearest) {
				focus = jammer.getValue();
				nearest = distance;
			}
		}
		return focus;
	}

	/** The creature of an id in any level, or null while it is in none. */
	private static @Nullable LivingEntity entity(MinecraftServer server, UUID id) {
		return server.overworld().getEntityInAnyDimension(id) instanceof LivingEntity entity ? entity : null;
	}

	/** Puts a block whose jam ended back in the ether. The chunk of a far one is woken first, and it comes back at the end of a tick. */
	static void release(ServerLevel level, Node node) {
		if (!WirelessWorld.isPresent(level, node)) {
			WirelessWorld.wakeFreed(level, node);
			return;
		}
		if (!(WirelessWorld.blockEntity(level, WirelessWorld.pos(node)) instanceof Tuned tuned)) {
			return;
		}
		tuned.jammed(false);
		EtherState state = EtherState.get(level.getServer());
		if (tuned instanceof Transmitter transmitter) {
			state.setTransmitter(tuned.frequency(), node, transmitter.transmits());
		}
		if (tuned instanceof Receiver) {
			state.ether().addReceiver(tuned.frequency(), node);
		}
	}
}
