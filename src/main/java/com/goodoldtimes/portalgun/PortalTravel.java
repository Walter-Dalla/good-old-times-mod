package com.goodoldtimes.portalgun;

import java.util.Optional;

import com.goodoldtimes.portalgun.rule.PortalPlane;
import com.goodoldtimes.portalgun.rule.TravelRule;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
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

	/** Whether {@code entity} may go through a portal at all. */
	static boolean travels(Entity entity) {
		return !(entity instanceof Player) && !entity.isRemoved();
	}

	private static void travel(ServerLevel level, BlockPos pos, PortalPlane plane, PortalNetwork.Target target, Entity entity) {
		Vec3 speed = entity.getDeltaMovement();
		AABB box = entity.getBoundingBox();
		TravelRule.Body body = new TravelRule.Body(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, speed.x, speed.y, speed.z);
		if (!TravelRule.passes(plane, pos.getX(), pos.getY(), pos.getZ(), body)) {
			return;
		}
		TravelRule.Exit exit = TravelRule.exit(new TravelRule.Entry(plane, cell(pos), new PortalPlane(target.set(), target.type(), false),
				cell(target.cell()), cell(target.topCell()), body, entity.getY(), entity.getYRot(), 0.0F, entity instanceof LivingEntity,
				entity.onGround()));
		Entity moved = entity.teleport(new TeleportTransition(level, new Vec3(exit.x(), exit.feetY(), exit.z()),
				new Vec3(exit.vx(), exit.vy(), exit.vz()), exit.yaw(), entity.getXRot(), TeleportTransition.DO_NOTHING));
		if (exit.jump() && moved instanceof LivingEntity living) {
			living.jumpFromGround();
		}
	}

	private static TravelRule.Cell cell(BlockPos pos) {
		return new TravelRule.Cell(pos.getX(), pos.getY(), pos.getZ());
	}
}
