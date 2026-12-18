package com.goodoldtimes.portalgun;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.MoonRule;
import com.goodoldtimes.portalgun.rule.PlacementRule;
import com.goodoldtimes.portalgun.rule.PortalPlane;
import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;
import com.goodoldtimes.portalgun.rule.TravelRule;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * What one cell of a portal linked to a moon portal pulls toward it, on the server
 * ({@code docs/modpack/portal-gun-portais.md}, section "Portal lunar"; numbers in {@link MoonRule}):
 * blocks, which fly as {@link GrabbedBlockEntity}, and entities, players too; and what happens to what
 * reaches it. Kept by the cell's
 * {@link PortalBlockEntity} and never saved: after a reload everything is found again.
 *
 * <p>Cost: each cell draws {@link MoonRule#PICKS} block positions a tick and traces a ray only to those
 * that hold a block, so a portal makes at most 30 rays a tick; it looks for entities, a ray for each
 * one near, one tick in {@link MoonRule#ENTITY_SCAN_ODDS}.
 */
final class MoonPull {
	/** One smoke in this many is a large one. */
	private static final int LARGE_SMOKE_ODDS = 8;
	/** The part of the way to the portal the smoke moves in a tick. */
	private static final double SMOKE_SPEED = 0.1;
	/** A creature makes its sound one time in this many when the pull catches it. */
	private static final int VOICE_ODDS = 25;
	/** How far behind the cell's edge, in blocks, a thing is still in front of the portal. */
	private static final double BEHIND = 0.01;
	/** How far from the supporting block the middle of the portal is, for the sight of what is around. */
	private static final double PORTAL_DEPTH = 0.05;
	/** The original's height of a player's position above the feet. */
	private static final double PLAYER_OFFSET = 1.62;

	private final PortalBlockEntity portal;
	private final List<Entity> pulled = new ArrayList<>();

	MoonPull(PortalBlockEntity portal) {
		this.portal = portal;
	}

	/** One tick of the cell, which is linked to a moon portal. */
	void tick(ServerLevel level) {
		MoonPull other = other(level);
		if (!arrivals(level, other)) {
			return;
		}
		if (other != null) {
			pickBlocks(level);
			// A lifted block tells its neighbours, and one of them may have closed this portal.
			if (portal.isRemoved() || !PortalNetwork.of(level).moonLinked(portal.getBlockPos())) {
				return;
			}
			if (level.getRandom().nextInt(MoonRule.ENTITY_SCAN_ODDS) == 0) {
				findEntities(level, other);
			}
		}
		pull(level, other);
	}

	/**
	 * What passes the portal as it would pass any other, or is near the cell's centre in its column, has
	 * arrived, pulled or not: a player is sent up, anything else is gone, with no item and no sound. A
	 * shot, a pedestal, a painting and what a player holds stay.
	 *
	 * @return false when an arrival closed the moon portal
	 */
	private boolean arrivals(ServerLevel level, @Nullable MoonPull other) {
		BlockPos cell = portal.getBlockPos();
		PortalPlane plane = portal.plane();
		TravelRule.Column column = TravelRule.column(plane, cell.getX(), cell.getY(), cell.getZ());
		AABB box = new AABB(column.minX(), column.minY(), column.minZ(), column.maxX(), column.maxY(), column.maxZ());
		Vec3 centre = centre();
		for (Entity entity : level.getEntities((Entity) null, box, MoonPull::arrives)) {
			Vec3 speed = PortalTravel.movement(entity);
			AABB body = entity.getBoundingBox();
			if (!TravelRule.passes(plane, cell.getX(), cell.getY(), cell.getZ(),
					new TravelRule.Body(body.minX, body.minY, body.minZ, body.maxX, body.maxY, body.maxZ, speed.x, speed.y, speed.z))
					&& position(entity).distanceTo(centre) > MoonRule.ARRIVAL) {
				continue;
			}
			pulled.remove(entity);
			if (other != null) {
				other.pulled.remove(entity);
			}
			if (entity instanceof ServerPlayer player) {
				sendUp(level, player, speed);
				if (player.isDeadOrDying() && respawnsBeside(level, player)) {
					PortalNetwork.of(level).closeColour(level, portal.key(), portal.colour().other());
					return false;
				}
			} else {
				entity.discard();
			}
		}
		return true;
	}

	private static boolean arrives(Entity entity) {
		return PortalTravel.travels(entity) && !(entity instanceof GunPedestalEntity) && !GrabHolding.isHeld(entity)
				&& !(entity instanceof Player player && player.isDeadOrDying());
	}

	/**
	 * One point of health and a blow that takes it, unless something protects the player, who flies up
	 * high. A creative player keeps the one point, as in 1.2.5, whose blow did not reach an invulnerable player.
	 */
	private static void sendUp(ServerLevel level, ServerPlayer player, Vec3 speed) {
		player.setHealth(1.0F);
		player.hurtServer(level, level.damageSources().generic(), MoonRule.PLAYER_DAMAGE);
		player.teleport(new TeleportTransition(level, player.position().add(0.0, MoonRule.PLAYER_LIFT, 0.0),
				new Vec3(speed.x, MoonRule.PLAYER_RISE, speed.z), player.getYRot(), player.getXRot(), TeleportTransition.DO_NOTHING));
		// Until the client reports again, the server reads the speed the player leaves with.
		player.setKnownMovement(player.getDeltaMovement());
		player.fallDistance = MoonRule.PLAYER_FALL_DISTANCE;
		if (ServerPlayNetworking.canSend(player, PortalGunActions.MoonPayload.TYPE)) {
			ServerPlayNetworking.send(player, new PortalGunActions.MoonPayload());
		}
	}

	/** Whether the player comes back to life near enough to be pulled in again: at their own respawn point or the world's. */
	private boolean respawnsBeside(ServerLevel level, ServerPlayer player) {
		ServerPlayer.RespawnConfig own = player.getRespawnConfig();
		LevelData.RespawnData respawn = own == null ? level.getRespawnData() : own.respawnData();
		return respawn.dimension() == level.dimension()
				&& centre().distanceTo(Vec3.atLowerCornerOf(respawn.pos())) <= MoonRule.RESPAWN_GUARD;
	}

	/** Lets everything go, the pulled blocks falling from where they are. */
	void release() {
		pulled.forEach(MoonPull::letGo);
		pulled.clear();
	}

	private static void letGo(Entity entity) {
		if (entity instanceof GrabbedBlockEntity block) {
			block.setPulled(false);
		}
	}

	/** The pull of the portal's other cell, linked to the moon as this one is, or null when that one is not there. */
	private @Nullable MoonPull other(ServerLevel level) {
		BlockPos pair = portal.pair();
		return pair != null && level.hasChunkAt(pair) && level.getBlockEntity(pair) instanceof PortalBlockEntity other && other.hasData()
				? other.moonPull() : null;
	}

	/** The tick's picks, up to the first one whose ray meets a block: that block is lifted, if it may be. */
	private void pickBlocks(ServerLevel level) {
		BlockPos cell = portal.getBlockPos();
		PortalPlane plane = portal.plane();
		RandomSource random = level.getRandom();
		for (int i = 0; i < MoonRule.PICKS; i++) {
			Optional<PlacementRule.Pos> pick = MoonRule.pick(plane.set(), plane.type(), distance(random), distance(random), distance(random),
					random.nextBoolean(), random.nextBoolean(), random.nextBoolean());
			if (pick.isEmpty()) {
				continue;
			}
			BlockPos picked = cell.offset(pick.get().x(), pick.get().y(), pick.get().z());
			if (picked.equals(portal.pair()) || level.isOutsideBuildHeight(picked) || !level.hasChunkAt(picked)) {
				continue;
			}
			BlockState state = level.getBlockState(picked);
			if (state.isAir() || state.is(Blocks.BEDROCK)) {
				if (random.nextInt(MoonRule.SMOKE_ODDS) == 0) {
					smoke(level, cell, picked);
				}
				continue;
			}
			// A ray that stops at collision shapes only: water and the blocks with none are never lifted. It
			// loads no chunk it crosses.
			BlockHitResult hit = new PortalGunActions.LoadedBlocks(level).clip(new ClipContext(centre(), Vec3.atCenterOf(picked), ClipContext.Block.COLLIDER,
					ClipContext.Fluid.NONE, CollisionContext.empty()));
			if (hit.getType() == HitResult.Type.BLOCK) {
				lift(level, hit.getBlockPos());
				return;
			}
		}
	}

	private static int distance(RandomSource random) {
		return random.nextInt(MoonRule.PICK_REACH + 1);
	}

	private void lift(ServerLevel level, BlockPos pos) {
		if (!pulls(level.getBlockState(pos))) {
			return;
		}
		GrabbedBlockEntity block = GrabbedBlockEntity.lift(level, pos);
		// The neighbours were told: one of them may have closed the portal.
		if (block != null && !portal.isRemoved() && PortalNetwork.of(level).moonLinked(portal.getBlockPos())) {
			block.setPulled(true);
			pulled.add(block);
		}
	}

	/**
	 * Whether the pull lifts {@code state}. The original refuses air and bedrock only, so an end portal
	 * frame flies like any block. Ours is the rest: the blocks for operators and those no player can
	 * break, which 1.2.5 did not have or could not meet, stay too.
	 */
	static boolean pulls(BlockState state) {
		if (state.is(Blocks.END_PORTAL_FRAME)) {
			return true;
		}
		return !state.isAir() && !(state.getBlock() instanceof GameMasterBlock)
				&& state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) >= 0.0F;
	}

	/** A puff somewhere in the picked cell that drifts to the portal. */
	private static void smoke(ServerLevel level, BlockPos cell, BlockPos picked) {
		RandomSource random = level.getRandom();
		BlockPos way = cell.subtract(picked);
		// A count of 0 sends the offsets as the particle's speed.
		level.sendParticles(random.nextInt(LARGE_SMOKE_ODDS) == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE,
				picked.getX() + random.nextDouble(), picked.getY() + random.nextDouble(), picked.getZ() + random.nextDouble(), 0,
				way.getX() * SMOKE_SPEED, way.getY() * SMOKE_SPEED, way.getZ() * SMOKE_SPEED, 1.0);
	}

	/** Every entity near, in front of the portal and in its sight joins what is pulled, unless a cell pulls it already. */
	private void findEntities(ServerLevel level, MoonPull other) {
		Vec3 centre = centre();
		AABB around = AABB.ofSize(centre, 2.0 * MoonRule.RADIUS, 2.0 * MoonRule.RADIUS, 2.0 * MoonRule.RADIUS);
		Vec3 eye = eye();
		for (Entity entity : level.getEntities((Entity) null, around,
				found -> !(found instanceof PortalProjectileEntity) && !found.isSpectator())) {
			Vec3 at = position(entity);
			if (at.distanceTo(centre) > MoonRule.RADIUS || !inFront(at) || pulled.contains(entity) || other.pulled.contains(entity)
					|| !sees(level, eye, entity)) {
				continue;
			}
			if (entity instanceof Mob mob && level.getRandom().nextInt(VOICE_ODDS) == 0) {
				mob.playAmbientSound();
			}
			pulled.add(entity);
		}
	}

	private boolean inFront(Vec3 at) {
		BlockPos cell = portal.getBlockPos();
		return switch (PortalNetwork.faceOf(portal.plane())) {
			case DOWN -> at.y <= cell.getY() + 1.0 + BEHIND;
			case UP -> at.y >= cell.getY() - BEHIND;
			case NORTH -> at.z <= cell.getZ() + 1.0 + BEHIND;
			case SOUTH -> at.z >= cell.getZ() - BEHIND;
			case WEST -> at.x <= cell.getX() + 1.0 + BEHIND;
			case EAST -> at.x >= cell.getX() - BEHIND;
		};
	}

	/** Near the supporting block, in the cell of the two with the lower coordinates: both cells see from there. */
	private Vec3 eye() {
		BlockPos cell = portal.getBlockPos();
		return Vec3.atCenterOf(BlockPos.min(cell, portal.pair())).relative(PortalNetwork.faceOf(portal.plane()), PORTAL_DEPTH - 0.5);
	}

	/** Whether nothing with an outline, grass included, is between {@code eye} and the middle height of {@code entity}. */
	private static boolean sees(ServerLevel level, Vec3 eye, Entity entity) {
		Vec3 to = entity.position().with(Direction.Axis.Y, entity.getBoundingBox().getCenter().y);
		return new PortalGunActions.LoadedBlocks(level).clip(new ClipContext(eye, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, entity))
				.getType() == HitResult.Type.MISS;
	}

	/** Gives what is pulled its speed for the tick, and lets go of what is gone, too far or the other cell's. */
	private void pull(ServerLevel level, @Nullable MoonPull other) {
		Vec3 centre = centre();
		for (int i = pulled.size() - 1; i >= 0; i--) {
			Entity entity = pulled.get(i);
			if (other != null && other.pulled.contains(entity)) {
				pulled.remove(i);
				continue;
			}
			double distance = position(entity).distanceTo(centre);
			if (entity.isRemoved() || entity.level() != level || distance > MoonRule.RADIUS) {
				pulled.remove(i);
				letGo(entity);
				continue;
			}
			Vec3 speed = PortalTravel.movement(entity);
			Point next = MoonRule.pull(centre.x - entity.getX(), centre.y - entity.getBoundingBox().getCenter().y, centre.z - entity.getZ(),
					distance, speed.x, speed.y, speed.z);
			entity.setDeltaMovement(next.x(), next.y(), next.z());
			entity.needsSync = true;
			// A player moves on its own client, which has to be told.
			entity.syncVelocity |= entity instanceof Player;
		}
	}

	private Vec3 centre() {
		return Vec3.atCenterOf(portal.getBlockPos());
	}

	/**
	 * Where the original says {@code entity} is, for its distances: a player at the eyes, another creature
	 * at the feet, any other thing at the middle of its height.
	 */
	private static Vec3 position(Entity entity) {
		double offset = entity instanceof Player ? PLAYER_OFFSET : entity instanceof LivingEntity ? 0.0 : entity.getBbHeight() / 2.0;
		return entity.position().add(0.0, offset, 0.0);
	}
}
