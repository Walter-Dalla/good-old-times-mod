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
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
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
	/** The upward speed of a creature's jump, for one the game does not let jump: the radio. */
	private static final double CREATURE_JUMP = 0.42;
	/** The original's height of a player's {@code y} above its feet ({@link TravelRule.Entry#legacyOffset}). */
	private static final float PLAYER_OFFSET = 1.62F;
	/** The height of a boat in 1.2.5; today's is a little lower. */
	private static final float BOAT_HEIGHT = 0.6F;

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
	 * Whether {@code entity} may go through a portal at all: never the gun's shot, a gun pedestal,
	 * what a player holds, a painting or another hanging entity, nor a passenger (its vehicle carries it); a spectator does not either,
	 * as with the game's own portals.
	 */
	public static boolean travels(Entity entity) {
		return !(entity instanceof PortalProjectileEntity) && !(entity instanceof GunPedestalEntity) && !(entity instanceof HangingEntity)
				&& !entity.isPassenger() && !entity.isRemoved() && !entity.isSpectator() && !GrabHolding.isHeld(entity);
	}

	/**
	 * {@link TravelRule.Entry#legacyOffset} of {@code entity}, the height of the original's position
	 * above the feet: the travel's exit and every distance of the moon pull ({@link MoonPull}) read it.
	 * 1.2.5 kept a player's position at the eyes, these things' at half their height, and a creature's,
	 * the radio's, a shot's, an arrow's, a thrown thing's and the pellet's at the feet. All but the boat
	 * are as high today as they were. The gun pedestal was a creature in 1.2.5, set down with its feet
	 * on the top of the block under it, so its position was its feet too; it never travels, and only
	 * the moon pull reads its case.
	 */
	static float legacyOffset(Entity entity) {
		return switch (entity) {
			case Player player -> PLAYER_OFFSET;
			case AbstractBoat boat -> BOAT_HEIGHT / 2.0F;
			case GrabbedBlockEntity block -> block.getBbHeight() / 2.0F;
			case CubeEntity cube -> cube.getBbHeight() / 2.0F;
			case ItemEntity item -> item.getBbHeight() / 2.0F;
			case ExperienceOrb orb -> orb.getBbHeight() / 2.0F;
			case FallingBlockEntity falling -> falling.getBbHeight() / 2.0F;
			case PrimedTnt tnt -> tnt.getBbHeight() / 2.0F;
			case AbstractMinecart cart -> cart.getBbHeight() / 2.0F;
			case EndCrystal crystal -> crystal.getBbHeight() / 2.0F;
			default -> 0.0F;
		};
	}

	/**
	 * The speed per tick the rule reads: the server does not simulate a player's movement, so for a
	 * player it is the movement its client last reported.
	 */
	static Vec3 movement(Entity entity) {
		return entity instanceof ServerPlayer player ? player.getKnownMovement() : entity.getDeltaMovement();
	}

	/** Whether the original made {@code entity} a creature: anything living, and the radio. */
	static boolean isCreature(Entity entity) {
		return entity instanceof LivingEntity || entity instanceof RadioEntity;
	}

	private static void travel(ServerLevel level, BlockPos pos, PortalPlane plane, PortalNetwork.Target target, Entity entity) {
		Vec3 speed = movement(entity);
		AABB box = entity.getBoundingBox();
		TravelRule.Body body = new TravelRule.Body(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, speed.x, speed.y, speed.z);
		if (!TravelRule.passes(plane, pos.getX(), pos.getY(), pos.getZ(), body)) {
			return;
		}
		TravelRule.Entry entry = new TravelRule.Entry(plane, cell(pos), new PortalPlane(target.set(), target.type(), false),
				cell(target.cell()), cell(target.topCell()), body, entity.getY(), entity.getYRot(), legacyOffset(entity),
				isCreature(entity), entity.onGround(), entity instanceof PelletEntity);
		TravelRule.Exit exit = TravelRule.exit(entry);
		TravelRule.Cell exitCell = TravelRule.exitCell(entry);
		boolean silent = entity instanceof PelletEntity || entity instanceof TurretBulletEntity;
		if (!silent) {
			sound(level, entity, PortalGunSounds.ENTER, PortalGunSounds.VOLUME_ENTER);
		}
		Entity moved = entity.teleport(new TeleportTransition(level, new Vec3(exit.x(), exit.feetY(), exit.z()),
				new Vec3(exit.vx(), exit.vy(), exit.vz()), exit.yaw(), entity.getXRot(), TeleportTransition.DO_NOTHING));
		if (moved == null) {
			return;
		}
		if (moved instanceof TurretEntity turret) {
			turret.leftAPortal();
		} else if (moved instanceof PelletEntity pellet) {
			pellet.leftAPortal();
		}
		if (exit.jump() && moved instanceof LivingEntity living) {
			living.jumpFromGround();
		} else if (exit.jump()) {
			Vec3 now = moved.getDeltaMovement();
			moved.setDeltaMovement(now.x, CREATURE_JUMP, now.z);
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
		if (exit.rising() && level.getBlockEntity(new BlockPos(exitCell.x(), exitCell.y(), exitCell.z())) instanceof PortalBlockEntity out) {
			out.remember(moved);
		}
		if (!silent) {
			sound(level, moved, PortalGunSounds.EXIT, PortalGunSounds.VOLUME_EXIT);
		}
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

	/** {@code sound} at the entity, as the original played it on the entity, at normal pitch. */
	private static void sound(ServerLevel level, Entity entity, SoundEvent sound, float volume) {
		level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), sound, entity.getSoundSource(), volume, 1.0F);
	}

	private static TravelRule.Cell cell(BlockPos pos) {
		return new TravelRule.Cell(pos.getX(), pos.getY(), pos.getZ());
	}
}
