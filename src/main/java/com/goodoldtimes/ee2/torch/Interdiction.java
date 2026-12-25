package com.goodoldtimes.ee2.torch;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.phys.AABB;

/** Pushes monsters, arrows and fireballs away from a block. */
final class Interdiction {
	/** The classes the original searches, by their names of today: slimes, ghasts and the dragon were never among them. */
	private static final List<Class<? extends Entity>> PUSHED =
			List.of(Monster.class, AbstractArrow.class, AbstractHurtingProjectile.class);

	private Interdiction() {
	}

	/** One push of everything whose box touches the {@code reach} blocks around the corner of {@code pos}. */
	static void push(ServerLevel level, BlockPos pos, double reach) {
		AABB box = new AABB(pos.getX() - reach, pos.getY() - reach, pos.getZ() - reach,
				pos.getX() + reach, pos.getY() + reach, pos.getZ() + reach);
		for (Class<? extends Entity> type : PUSHED) {
			for (Entity entity : level.getEntitiesOfClass(type, box)) {
				push(entity, pos);
			}
		}
	}

	private static void push(Entity entity, BlockPos pos) {
		InterdictionRule.Push push = InterdictionRule.push(entity.getX() - pos.getX(), entity.getY() - pos.getY(), entity.getZ() - pos.getZ());
		if (push == null) {
			return;
		}
		if (entity instanceof Projectile) {
			// The game leaves out an arrow stuck in a block: given a speed, it would come loose on the client.
			entity.push(push.x(), push.y(), push.z());
		} else {
			// Not Entity.push, which a monster may refuse.
			entity.addDeltaMovement(push.x(), push.y(), push.z());
			entity.needsSync = true;
		}
	}
}
