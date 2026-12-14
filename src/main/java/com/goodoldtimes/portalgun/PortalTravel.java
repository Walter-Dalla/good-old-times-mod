package com.goodoldtimes.portalgun;

import java.util.Iterator;
import java.util.Optional;

import com.goodoldtimes.portalgun.rule.PortalPlane;
import com.goodoldtimes.portalgun.rule.TravelRule;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Entities crossing linked portals, on the server ({@code docs/modpack/portal-gun-travessia.md}).
 * Each cell of a linked portal watches its column ({@link TravelRule#column}) every tick and moves
 * every entity that passes ({@link TravelRule#passes}) to where {@link TravelRule#exit} says, with
 * the speed the rule gives.
 */
public final class PortalTravel {
	/** The original's height of a player's {@code y} above its feet ({@link TravelRule.Entry#legacyOffset}). */
	private static final float PLAYER_OFFSET = 1.62F;

	private PortalTravel() {
	}

	/** One tick of the cell at {@code pos}: every entity in its column that passes leaves by the linked portal. */
	public static void tick(ServerLevel level, BlockPos pos, PortalBlockEntity portal) {
		Optional<PortalNetwork.Target> link = PortalNetwork.of(level).linkOf(pos);
		if (link.isEmpty()) {
			return;
		}
		PortalPlane plane = portal.plane();
		TravelRule.Column column = TravelRule.column(plane, pos.getX(), pos.getY(), pos.getZ());
		AABB box = new AABB(column.minX(), column.minY(), column.minZ(), column.maxX(), column.maxY(), column.maxZ());
		for (Entity entity : level.getEntities((Entity) null, box, PortalTravel::travels)) {
			travel(level, pos, plane, link.get(), entity);
		}
	}

	/**
	 * Whether {@code entity} may go through a portal at all: never the gun's shot, a painting or
	 * another hanging entity, nor a passenger (its vehicle carries it); a spectator does not either,
	 * as with the game's own portals.
	 */
	static boolean travels(Entity entity) {
		return !(entity instanceof PortalProjectileEntity) && !(entity instanceof HangingEntity) && !entity.isPassenger()
				&& !entity.isRemoved() && !entity.isSpectator();
	}

	/**
	 * The speed per tick the rule reads: the server does not simulate a player's movement, so for a
	 * player it is the movement its client last reported.
	 */
	static Vec3 movement(Entity entity) {
		return entity instanceof ServerPlayer player ? player.getKnownMovement() : entity.getDeltaMovement();
	}

	private static void travel(ServerLevel level, BlockPos pos, PortalPlane plane, PortalNetwork.Target target, Entity entity) {
		Vec3 speed = movement(entity);
		AABB box = entity.getBoundingBox();
		TravelRule.Body body = new TravelRule.Body(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, speed.x, speed.y, speed.z);
		if (!TravelRule.passes(plane, pos.getX(), pos.getY(), pos.getZ(), body)) {
			return;
		}
		float legacyOffset = entity instanceof Player ? PLAYER_OFFSET : 0.0F;
		TravelRule.Exit exit = TravelRule.exit(new TravelRule.Entry(plane, cell(pos), new PortalPlane(target.set(), target.type(), false),
				cell(target.cell()), cell(target.topCell()), body, entity.getY(), entity.getYRot(), legacyOffset,
				entity instanceof LivingEntity, entity.onGround()));
		sound(level, entity, PortalGunSounds.ENTER, PortalGunSounds.VOLUME_ENTER);
		Entity moved = entity.teleport(new TeleportTransition(level, new Vec3(exit.x(), exit.feetY(), exit.z()),
				new Vec3(exit.vx(), exit.vy(), exit.vz()), exit.yaw(), entity.getXRot(), TeleportTransition.DO_NOTHING));
		if (moved == null) {
			return;
		}
		if (exit.jump() && moved instanceof LivingEntity living) {
			living.jumpFromGround();
		}
		if (moved instanceof ServerPlayer player) {
			// The teleport already told the client its new speed; a jump changed it after that, so it goes again.
			if (exit.jump()) {
				player.connection.send(new ClientboundSetEntityMotionPacket(player));
			}
			// Until the client reports again, the server reads the speed the player leaves with, not the one it entered with.
			player.setKnownMovement(player.getDeltaMovement());
		}
		if (exit.clearFall()) {
			moved.resetFallDistance();
		}
		if (exit.rising() && level.getBlockEntity(exitCell(plane, target)) instanceof PortalBlockEntity out) {
			out.remember(moved);
		}
		sound(level, moved, PortalGunSounds.EXIT, PortalGunSounds.VOLUME_EXIT);
	}

	/**
	 * Every entity {@code portal} remembers as rising out of it that no longer rises, or is gone,
	 * has its fall distance cleared and is forgotten.
	 */
	static void settle(PortalBlockEntity portal) {
		Iterator<Entity> rising = portal.rising().iterator();
		while (rising.hasNext()) {
			Entity entity = rising.next();
			if (entity.isRemoved() || movement(entity).y <= 0.0) {
				entity.resetFallDistance();
				rising.remove();
			}
		}
	}

	/**
	 * The linked cell a body comes out of, as {@link TravelRule#exit} picks it: the cell of the same
	 * kind (top for top), except from a floor or a ceiling into a wall, always the wall's link cell.
	 */
	private static BlockPos exitCell(PortalPlane plane, PortalNetwork.Target target) {
		if (plane.set() != PortalPlane.WALL && target.set() == PortalPlane.WALL) {
			return target.cell();
		}
		return plane.top() ? target.topCell() : target.cell();
	}

	/** {@code sound} at the entity, as the original played it on the entity, at normal pitch. */
	private static void sound(ServerLevel level, Entity entity, SoundEvent sound, float volume) {
		level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), sound, entity.getSoundSource(), volume, 1.0F);
	}

	private static TravelRule.Cell cell(BlockPos pos) {
		return new TravelRule.Cell(pos.getX(), pos.getY(), pos.getZ());
	}
}
