package com.goodoldtimes.gametest;

import com.goodoldtimes.core.CoreBlocks;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

/** In-world checks of the shared core: the tin blocks. */
public class CoreGameTests {
	/** The tin ore resists like the game's iron ore (1.2.5 gave both 5, on the old scale). */
	@GameTest
	public void tinOreResistsLikeIronOre(GameTestHelper helper) {
		helper.assertValueEqual(Blocks.IRON_ORE.getExplosionResistance(), CoreBlocks.TIN_ORE.getExplosionResistance(), "explosion resistance");
		helper.assertValueEqual(Blocks.IRON_ORE.defaultDestroyTime(), CoreBlocks.TIN_ORE.defaultDestroyTime(), "hardness");
		helper.succeed();
	}
}
