package com.goodoldtimes.ee2.pedestal.effect;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

/** What the effects of the items on a pedestal have in common. */
public final class ItemReach {
	/** Ticks a pedestal cannot be switched again after most effects start. */
	public static final int COOLDOWN = 20;
	private static final int REACH = 10;

	private ItemReach() {
	}

	/** Ten blocks to each side of the lowest corner of the pedestal's block, not of its middle. */
	public static AABB box(BlockPos pedestal) {
		return new AABB(pedestal.getX() - REACH, pedestal.getY() - REACH, pedestal.getZ() - REACH,
				pedestal.getX() + REACH, pedestal.getY() + REACH, pedestal.getZ() + REACH);
	}
}
