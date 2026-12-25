package com.goodoldtimes.wirelessredstone;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
import net.minecraft.world.entity.decoration.ArmorStand;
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

	/** The box in which a jammer draws creatures, from its corner: 10 blocks around the middle of it ({@code RedstoneEther.java:377-379}). */
	private static final double BOX_BELOW = JamRule.RANGE - 0.5;
	private static final double BOX_ABOVE = JamRule.RANGE + 0.5;

	/** What {@link #inRange} finds. Jammed blocks are among the nodes. */
	public record InRange(List<BlockPos> nodes, List<LivingEntity> creatures) {
	}

	private static final Map<Node, NodeClock> NODES = new LinkedHashMap<>();
	private static final Map<UUID, CreatureClock> CREATURES = new HashMap<>();
	/** The working jammers, each with the point its bolts leave from; of two as near as each other the first acts, as in 1.2.5. */
	private static final SortedMap<Node, Vec3> JAMMERS = new TreeMap<>();
	/** Those of them that began to work since the last tick, whose range is still to be looked at. */
	private static final Set<Node> STARTED = new HashSet<>();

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
	 * that was saved: this only takes note, and never asks the level for a chunk. One that begins to work
	 * starts, at the end of the tick, the wait of the wireless blocks in its range ({@code RedstoneEther.java:221-226}).
	 * So does one that loads again, as in 1.2.5 ({@code TileRPJammer.java:34-36}): that is a call with the
	 * focus it already had, while a turn moves the focus and starts no wait.
	 *
	 * <p>The unload of its chunk is no call. In 1.2.5 it takes the block entity off the world's list and
	 * nothing more ({@code WorldChunk.java:646-647}, {@code World.java:1338-1345}, {@code :1743-1745}); the
	 * jammer leaves only when it gets a signal or is really removed ({@code TileRPJammer.java:38-59},
	 * {@code :135-143}).
	 *
	 * @param focus the point its bolts leave from
	 */
	public static void setJammer(ServerLevel level, BlockPos pos, Vec3 focus, boolean working) {
		if (!working) {
			removeJammer(level, pos);
			return;
		}
		Node jammer = EtherState.node(level, pos);
		Vec3 before = JAMMERS.put(jammer, focus);
		if (before == null || before.equals(focus)) {
			STARTED.add(jammer);
		}
	}

	/** The jammer block left the world, which an unload is not. The jams it made end with their terms. */
	public static void removeJammer(ServerLevel level, BlockPos pos) {
		Node jammer = EtherState.node(level, pos);
		JAMMERS.remove(jammer);
		STARTED.remove(jammer);
	}

	/**
	 * Starts the wait for a bolt at a wireless block within a jammer's range. One already jammed waits
	 * as well, as in 1.2.5: it no longer counts as jammed, but stays out of the ether until the next
	 * bolt or the end of the wait.
	 */
	public static void jamNodeSometime(ServerLevel level, BlockPos pos) {
		waitForBolt(level, EtherState.node(level, pos));
	}

	/**
	 * Starts the wait of a block that enters the ether, or changes its signal in it, where a working jammer
	 * reaches it ({@code RedstoneEther.java:179-189}, {@code :200-210}).
	 */
	static void entered(ServerLevel level, Node node) {
		if (isJammerNear(node)) {
			waitForBolt(level, node);
		}
	}

	private static void waitForBolt(ServerLevel level, Node node) {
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

	/** Whether a jam took the block out of the ether, which lasts until {@link #release}: longer than the jam when it was made to wait again. */
	static boolean isOut(Node node) {
		NodeClock clock = NODES.get(node);
		return clock != null && clock.isOut();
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
			CREATURES.put(entity.getUUID(), new CreatureClock(rule(entity), ticks));
		}
	}

	private static JamRule rule(LivingEntity entity) {
		return entity instanceof Player ? JamRule.PLAYER : JamRule.MOB;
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
		String dimension = level.dimension().identifier().toString();
		SortedSet<Node> nodes = etherNodes(level.getServer());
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

	/** Every wireless block in the ether, of any dimension; a jammed one is out of it. */
	private static SortedSet<Node> etherNodes(MinecraftServer server) {
		Ether ether = EtherState.get(server).ether();
		SortedSet<Node> nodes = new TreeSet<>();
		for (int frequency = 1; frequency <= Ether.MAX_FREQUENCY; frequency++) {
			nodes.addAll(ether.emitters(frequency).keySet());
			nodes.addAll(ether.receivers(frequency));
		}
		return nodes;
	}

	/** Where a bolt aims at a creature: the feet, or a player's eyes. */
	public static Vec3 aim(LivingEntity entity) {
		return entity instanceof Player ? entity.getEyePosition() : entity.position();
	}

	/** Runs every clock one tick. */
	static void tick(MinecraftServer server) {
		if (!STARTED.isEmpty()) {
			Set<Node> started = Set.copyOf(STARTED);
			STARTED.clear();
			for (Node node : etherNodes(server)) {
				if (started.stream().anyMatch(jammer -> isInRange(jammer, node))) {
					drawNode(server, node);
				}
			}
		}
		// The nodes and not their clocks: a block set free may change its surroundings, and so the clocks still to be run.
		for (Node node : List.copyOf(NODES.keySet())) {
			NodeClock now = NODES.get(node);
			if (now == null) {
				continue;
			}
			JamRule.Step step = JamRule.BLOCK.tick(now.clock(), () -> isJammerNear(node));
			if (step.event() != JamRule.Event.FREE) {
				NODES.put(node, new NodeClock(step.clock(), now.isOut()));
				if (step.event() == JamRule.Event.BOLT) {
					fireAt(server, node);
				}
				continue;
			}
			NODES.remove(node);
			ServerLevel level = EtherState.level(server, node);
			if (now.isOut() && level != null) {
				release(level, node);
			}
		}
		drawNodesAgain(server);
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
		drawCreatures(server);
	}

	/**
	 * Now and then every block in the ether within a jammer's range starts its wait over, one that has no
	 * clock included ({@code RedstoneEther.java:324-336}, {@code :486-502}). It comes after the clocks of
	 * the same tick ({@code :244-250}).
	 */
	private static void drawNodesAgain(MinecraftServer server) {
		// Any clock that is not jammed answers for the time alone.
		if (JAMMERS.isEmpty() || !JamRule.BLOCK.isDrawnAgain(server.overworld().getGameTime(), 0)) {
			return;
		}
		for (Node node : etherNodes(server)) {
			if (isJammerNear(node)) {
				drawNode(server, node);
			}
		}
	}

	private static void drawNode(MinecraftServer server, Node node) {
		ServerLevel level = EtherState.level(server, node);
		if (level != null && !isJammed(node)) {
			waitForBolt(level, node);
		}
	}

	/**
	 * Now and then the creatures in the box around each jammer start their wait over, but for a player who
	 * is jammed: any other creature loses its jam by it ({@code RedstoneEther.java:372-386}). It comes after
	 * the clocks of the same tick. A bolt has the round range: one in a corner of the box is drawn and never hit.
	 */
	private static void drawCreatures(MinecraftServer server) {
		for (Node jammer : JAMMERS.keySet()) {
			ServerLevel level = EtherState.level(server, jammer);
			// Both rules are drawn at the same times, and any clock that is not jammed answers for the time alone.
			if (level == null || !JamRule.MOB.isDrawnAgain(level.getGameTime(), 0)) {
				continue;
			}
			AABB box = new AABB(jammer.x() - BOX_BELOW, jammer.y() - BOX_BELOW, jammer.z() - BOX_BELOW,
					jammer.x() + BOX_ABOVE, jammer.y() + BOX_ABOVE, jammer.z() + BOX_ABOVE);
			for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box,
					entity -> entity.isAlive() && !entity.isSpectator() && !(entity instanceof ArmorStand))) {
				JamRule rule = rule(entity);
				CreatureClock now = CREATURES.get(entity.getUUID());
				if (rule.isDrawnAgain(level.getGameTime(), now == null ? 0 : now.clock())) {
					CREATURES.put(entity.getUUID(), new CreatureClock(rule, rule.start(level.getRandom()::nextInt)));
				}
			}
		}
	}

	static void clear() {
		NODES.clear();
		CREATURES.clear();
		JAMMERS.clear();
		STARTED.clear();
	}

	private static boolean isInRange(Node jammer, Node node) {
		return jammer.dimension().equals(node.dimension())
				&& JamRule.isInRange(new Vec3(node.x(), node.y(), node.z()).distanceToSqr(jammer.x(), jammer.y(), jammer.z()));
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

	/**
	 * Puts a block whose jam ended back in the ether. The chunk of a far one is woken first, and it comes
	 * back at the end of a tick. One freed by a cut bolt is still in range, and waits for the next.
	 */
	static void release(ServerLevel level, Node node) {
		if (!WirelessWorld.isPresent(level, node)) {
			WirelessWorld.wakeFreed(level, node);
			return;
		}
		if (!(WirelessWorld.blockEntity(level, WirelessWorld.pos(node)) instanceof Tuned tuned)) {
			return;
		}
		tuned.jammed(false);
		entered(level, node);
		EtherState state = EtherState.get(level.getServer());
		if (tuned instanceof Transmitter transmitter) {
			state.setTransmitter(tuned.frequency(), node, transmitter.transmits());
		}
		if (tuned instanceof Receiver) {
			state.ether().addReceiver(tuned.frequency(), node);
		}
	}
}
