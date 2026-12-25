package com.goodoldtimes.wirelessredstone;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.LoadedLevel;
import com.goodoldtimes.wirelessredstone.ether.BoltRule;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Bolt;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Obstacle;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Obstacles;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Point;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Segment;
import com.goodoldtimes.wirelessredstone.ether.JamRule;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The bolts in the air: each is a {@link BoltRule.Bolt} that advances with the server's ticks, hurts
 * and jams who it touches, and jams or frees the wireless block it was fired at. The players near
 * get its ends and its seed, and draw the same bolt.
 */
public final class BoltServer {
	/** A block whose resistance to a bolt, an explosion or a mining laser depends on the place; asked instead of its explosion resistance. */
	public interface SpecialResistance {
		/** The resistance on the scale of {@code getExplosionResistance}, to what comes from {@code from}. */
		float blastResistance(BlockGetter level, BlockPos pos, Vec3 from);
	}

	/** A bolt to draw. Id {@code good-old-times:wireless_bolt}, server to client. */
	public record BoltPayload(Vec3 from, Vec3 to, long seed) implements CustomPacketPayload {
		public static final Type<BoltPayload> TYPE = new Type<>(GoodOldTimes.id("wireless_bolt"));
		public static final StreamCodec<ByteBuf, BoltPayload> CODEC = StreamCodec.composite(
				Vec3.STREAM_CODEC, BoltPayload::from,
				Vec3.STREAM_CODEC, BoltPayload::to,
				ByteBufCodecs.LONG, BoltPayload::seed,
				BoltPayload::new);

		@Override
		public Type<BoltPayload> type() {
			return TYPE;
		}
	}

	private static final class Flight {
		final ServerLevel level;
		final Bolt bolt;
		final @Nullable BlockPos target;
		int tick;

		Flight(ServerLevel level, Bolt bolt, @Nullable BlockPos target) {
			this.level = level;
			this.bolt = bolt;
			this.target = target;
		}
	}

	private static final List<Flight> FLIGHTS = new ArrayList<>();

	private BoltServer() {
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(BoltPayload.TYPE, BoltPayload.CODEC);
	}

	/**
	 * Fires a bolt.
	 *
	 * @param targetNode the wireless block it is fired at, jammed when the bolt arrives and freed when it
	 *                   is cut; null for a bolt at a creature or at nothing, which jams only who it hurts
	 */
	public static void fire(ServerLevel level, Vec3 from, Vec3 to, @Nullable BlockPos targetNode) {
		fire(level, from, to, targetNode, level.getRandom().nextLong());
	}

	/** Fires the bolt of a seed, and returns it. */
	public static Bolt fire(ServerLevel level, Vec3 from, Vec3 to, @Nullable BlockPos targetNode, long seed) {
		Bolt bolt = bolt(level, from, to, seed);
		FLIGHTS.add(new Flight(level, bolt, targetNode == null ? null : targetNode.immutable()));
		BoltPayload payload = new BoltPayload(from, to, seed);
		for (ServerPlayer player : PlayerLookup.tracking(level, BlockPos.containing(from))) {
			if (ServerPlayNetworking.canSend(player, BoltPayload.TYPE)) {
				ServerPlayNetworking.send(player, payload);
			}
		}
		return bolt;
	}

	/** The bolt of a seed among the blocks of a level, the same on the server and on the client. */
	public static Bolt bolt(Level level, Vec3 from, Vec3 to, long seed) {
		return BoltRule.bolt(point(from), point(to), seed, obstacles(level, from));
	}

	/** What a bolt fired from a place meets in a level; an unloaded chunk is empty. */
	private static Obstacles obstacles(Level level, Vec3 from) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		return (x, y, z) -> {
			pos.set(x, y, z);
			return LoadedLevel.isThere(level, pos) ? obstacle(level, pos, from) : null;
		};
	}

	private static @Nullable Obstacle obstacle(Level level, BlockPos pos, Vec3 from) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.getBlock() instanceof BaseFireBlock) {
			return null;
		}
		VoxelShape outline = state.getShape(level, pos);
		if (outline.isEmpty()) {
			return null;
		}
		float resistance = state.getBlock() instanceof SpecialResistance special ? special.blastResistance(level, pos.immutable(), from)
				: state.getBlock().getExplosionResistance();
		AABB box = outline.bounds();
		return new Obstacle(resistance, inCell(box.minX), inCell(box.minY), inCell(box.minZ), inCell(box.maxX), inCell(box.maxY), inCell(box.maxZ));
	}

	private static double inCell(double edge) {
		return Math.clamp(edge, 0.0, 1.0);
	}

	private static Point point(Vec3 at) {
		return new Point(at.x, at.y, at.z);
	}

	/** Runs every bolt one tick. */
	static void tick() {
		for (Flight flight : List.copyOf(FLIGHTS)) {
			flight.tick++;
			hurt(flight);
			if (flight.target != null && flight.bolt.isArrival(flight.tick)) {
				arrive(flight.level, flight.target, flight.bolt.arrives());
			}
		}
		FLIGHTS.removeIf(flight -> flight.bolt.isLastTick(flight.tick));
	}

	static void clear() {
		FLIGHTS.clear();
	}

	private static void arrive(ServerLevel level, BlockPos target, boolean whole) {
		if (whole) {
			JamServer.jamNode(level, target, JamRule.term(level.getRandom()::nextInt));
		} else {
			JamServer.freeNode(level, target);
		}
	}

	/** Hurts and jams the creatures that hold an end of a piece the bolt has reached; the game's pause after a blow limits the damage. */
	private static void hurt(Flight flight) {
		Bolt bolt = flight.bolt;
		ServerLevel level = flight.level;
		int newest = bolt.newestSegment(flight.tick);
		AABB around = new AABB(vec(bolt.start()), vec(bolt.end())).inflate(bolt.length() / 2.0);
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, around, entity -> entity.isAlive() && !entity.isSpectator())) {
			AABB body = entity.getBoundingBox();
			if (bolt.segments().stream().anyMatch(segment -> segment.number() <= newest && touches(body, segment))) {
				entity.hurtServer(level, level.damageSources().source(JamServer.BOLT),
						entity instanceof Player ? BoltRule.PLAYER_DAMAGE : BoltRule.CREATURE_DAMAGE);
				JamServer.jamEntity(entity, JamRule.term(level.getRandom()::nextInt));
			}
		}
	}

	private static boolean touches(AABB body, Segment segment) {
		return holds(body, segment.start()) || holds(body, segment.end());
	}

	/** Whether the point is inside the box, its faces left out, as in 1.2.5: a bolt that ends at the soles only touches nobody there. */
	private static boolean holds(AABB body, Point at) {
		return at.x() > body.minX && at.x() < body.maxX && at.y() > body.minY && at.y() < body.maxY && at.z() > body.minZ && at.z() < body.maxZ;
	}

	private static Vec3 vec(Point at) {
		return new Vec3(at.x(), at.y(), at.z());
	}
}
