package com.goodoldtimes.forestry;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * The flowers around an apiary: whether a bee finds one and which one it plants. {@code territory}
 * holds the three sizes, x, y and z, of the active territory allele.
 */
public final class BeeFlowers {
	private BeeFlowers() {
	}

	static boolean hasFlower(ServerLevel level, BlockPos apiary, String flowerProvider, int[] territory) {
		return false;
	}

	static boolean grow(ServerLevel level, BlockPos apiary, String flowerProvider, int flowering, int[] territory) {
		return false;
	}
}
