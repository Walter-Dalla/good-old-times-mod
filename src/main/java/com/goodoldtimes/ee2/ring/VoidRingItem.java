package com.goodoldtimes.ee2.ring;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * The Void Ring: the Black Hole Band and the Gem of Eternal Density in one, and the release key takes the player to
 * where he looks. It keeps no time: it works in every tick it is switched on.
 */
public class VoidRingItem extends SwitchedItem {
	private static final double TELEPORT_REACH = 150;
	private static final int PARTICLES = 32;

	public VoidRingItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public void passive(ItemStack stack, ServerLevel level, ServerPlayer player) {
		if (isActive(stack)) {
			BlackHole.pull(level, player);
			Density.condense(stack, player);
		} else {
			Density.release(stack, player);
		}
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		return BlackHole.drain(level, player, hand);
	}

	/** Teleports even while switched off, to the corner of the block and not its middle, when there is air for the body. */
	@Override
	public void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
		BlockHitResult hit = BlackHole.look(level, player, TELEPORT_REACH);
		if (hit.getType() != HitResult.Type.BLOCK) {
			return;
		}
		BlockPos to = hit.getBlockPos().relative(hit.getDirection(), hit.getDirection() == Direction.DOWN ? 2 : 1);
		RandomSource random = level.getRandom();
		for (int i = 0; i < PARTICLES; i++) {
			// A count of 0 sends the offsets as the particle's speed.
			level.sendParticles(ParticleTypes.PORTAL, to.getX(), to.getY() + random.nextDouble() * 2, to.getZ(), 0, random.nextGaussian(), 0,
					random.nextGaussian(), 1);
		}
		if (level.getBlockState(to).isAir() && level.getBlockState(to.above()).isAir()) {
			player.teleportTo(to.getX(), to.getY(), to.getZ());
		}
		player.resetFallDistance();
	}
}
