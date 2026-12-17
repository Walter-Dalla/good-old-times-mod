package com.goodoldtimes.portalgun;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Some devices of the mod drop their item whatever removes them, a player in creative included
 * ({@code docs/modpack/portal-gun-dispositivos.md}). Such a block has an empty loot table, or a
 * survival break would drop two, and calls this once, when it is removed: from
 * {@code affectNeighborsAfterRemoval}, or from its block entity's {@code preRemoveSideEffects} when
 * the saved data decides.
 */
public final class RemovalDrop {
	private RemovalDrop() {
	}

	/** One {@code item} drops at {@code pos}. Nothing happens on the client. */
	public static void drop(Level level, BlockPos pos, ItemLike item) {
		Block.popResource(level, pos, new ItemStack(item));
	}
}
