package com.goodoldtimes.ee2.pedestal.effect;

import com.goodoldtimes.ee2.pedestal.PedestalContext;
import com.goodoldtimes.ee2.pedestal.PedestalEffect;
import com.goodoldtimes.ee2.ring.GrimArrowEntity;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The Archangel's Smite on a pedestal: in 4 ticks out of 39 it lets go of one arrow for each creature near, tame or not.
 * It works only for the player who switched it on, and stands still while that player is not in the server.
 */
public final class ArchangelEffect implements PedestalEffect {
	private static final int WAIT = 40;
	/** Below this the timer shoots, down to 0 and not included. */
	private static final int SHOOTING = 5;
	private static final double HEIGHT = 2.5;

	@Override
	public void tick(PedestalContext context) {
		ServerPlayer activator = context.activator();
		if (activator == null) {
			return;
		}
		if (context.justActivated()) {
			context.setTimer(WAIT);
			context.setCooldown(ItemReach.COOLDOWN);
		}
		if (!context.activated()) {
			return;
		}
		int timer = context.timer();
		if (timer < SHOOTING) {
			// Over the corner of the block; the arrow finds its own target.
			Vec3 from = Vec3.atLowerCornerOf(context.pos()).add(0.0, HEIGHT, 0.0);
			int creatures = context.level().getEntitiesOfClass(LivingEntity.class, ItemReach.box(context.pos()),
					entity -> entity.isAlive() && !(entity instanceof Player) && !(entity instanceof ArmorStand)).size();
			for (int i = 0; i < creatures; i++) {
				GrimArrowEntity.shootAt(context.level(), from, activator);
			}
			timer = timer <= 1 ? WAIT : timer - 1;
		}
		// The tick of the last arrows already counts for the next wait.
		context.setTimer(timer >= SHOOTING ? timer - 1 : timer);
	}
}
