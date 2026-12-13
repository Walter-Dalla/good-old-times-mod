package com.goodoldtimes.buildcraft;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

/**
 * A block entity the wooden item pipe pulls from in its own way, instead of its item storage: the
 * pipe asks it once per work tick for one whole pull and spends no MJ on it (the automatic
 * crafting table gives one craft this way).
 */
public interface WoodSpecialSource {
	/**
	 * One pull by the wooden pipe.
	 *
	 * @param pipeSide the face of this block the pipe touches
	 * @return the whole stack of the pull, or empty when there is nothing to give
	 */
	ItemStack extractForPipe(Direction pipeSide);
}
