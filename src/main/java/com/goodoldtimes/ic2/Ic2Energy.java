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
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * Binds the EU network rules to the world: the lookup that finds the node of a block, one
 * {@link EuNetwork} per loaded level, the conversions between game and network positions, the
 * explosion of a machine that took a packet above its limit, and the shock of living things
 * beside a cable whose insulation a packet passed.
 */
public final class Ic2Energy {
	/** The EU node of a block, id {@code good-old-times:eu}; no context. */
	public static final BlockApiLookup<EuNode, Void> EU = BlockApiLookup.get(GoodOldTimes.id("eu"), EuNode.class, Void.class);

	/** Explosion power of a machine blown up by a packet above its limit. */
	private static final float EXPLOSION_POWER = 2.5F;
	/** Chance that a block this explosion destroys drops its items. */
	private static final float EXPLOSION_DROP_RATE = 0.75F;

	/** The damage type of a shock, id {@code good-old-times:electricity}; data in {@code data/good-old-times/damage_type}. */
	public static final ResourceKey<DamageType> ELECTRICITY = ResourceKey.create(Registries.DAMAGE_TYPE, GoodOldTimes.id("electricity"));

	/** Shock energy that makes one point of damage; the damage is rounded up. */
	private static final int SHOCK_PER_DAMAGE = 64;

	private static final Map<ServerLevel, EuNetwork> NETWORKS = new HashMap<>();
	/** Per level, the shock energy each living thing gathered in the current tick. */
	private static final Map<ServerLevel, Map<LivingEntity, Integer>> SHOCKS = new HashMap<>();

	private Ic2Energy() {
	}

	/** Called once from {@code Ic2.register()}. */
	static void register() {
		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register(Ic2Energy::onBlockEntityLoad);
		ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register(Ic2Energy::onBlockEntityUnload);
		ServerLevelEvents.UNLOAD.register((server, level) -> {
			NETWORKS.remove(level);
			SHOCKS.remove(level);
		});
		ServerTickEvents.END_LEVEL_TICK.register(Ic2Energy::applyShocks);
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
		}, excess -> shock(level, excess));
	}

	/**
	 * A delivery passed the insulation of the conductors in {@code excess}. Each living thing whose
	 * box touches the box of a listed conductor grown by one block on every side gathers, for this
	 * tick, the largest excess among the conductors it touches that way.
	 */
	private static void shock(ServerLevel level, Map<EuPos, Integer> excess) {
		if (excess.isEmpty()) {
			return;
		}
		int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
		for (EuPos pos : excess.keySet()) {
			minX = Math.min(minX, pos.x());
			minY = Math.min(minY, pos.y());
			minZ = Math.min(minZ, pos.z());
			maxX = Math.max(maxX, pos.x());
			maxY = Math.max(maxY, pos.y());
			maxZ = Math.max(maxZ, pos.z());
		}
		AABB area = new AABB(minX - 1, minY - 1, minZ - 1, maxX + 2, maxY + 2, maxZ + 2);
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area)) {
			AABB box = entity.getBoundingBox();
			int largest = 0;
			for (Map.Entry<EuPos, Integer> entry : excess.entrySet()) {
				EuPos pos = entry.getKey();
				if (entry.getValue() > largest
						&& box.intersects(pos.x() - 1, pos.y() - 1, pos.z() - 1, pos.x() + 2, pos.y() + 2, pos.z() + 2)) {
					largest = entry.getValue();
				}
			}
			if (largest > 0) {
				SHOCKS.computeIfAbsent(level, key -> new HashMap<>()).merge(entity, largest, Integer::sum);
			}
		}
	}

	/** End of the level tick: each living thing still alive takes one point of damage per 64 EU of shock, rounded up. */
	private static void applyShocks(ServerLevel level) {
		Map<LivingEntity, Integer> shocks = SHOCKS.remove(level);
		if (shocks == null) {
			return;
		}
		for (Map.Entry<LivingEntity, Integer> entry : shocks.entrySet()) {
			LivingEntity entity = entry.getKey();
			if (entity.isAlive()) {
				int damage = (entry.getValue() + SHOCK_PER_DAMAGE - 1) / SHOCK_PER_DAMAGE;
				entity.hurtServer(level, level.damageSources().source(ELECTRICITY), damage);
			}
		}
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
		Ic2Explosives.explode(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, EXPLOSION_POWER, EXPLOSION_DROP_RATE);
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
