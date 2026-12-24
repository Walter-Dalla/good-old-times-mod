package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.ee2.Ee2Materials;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;

/** In-world checks of Equivalent Exchange 2; each area has its own class. */
public class Ee2GameTests {
	private static final BlockPos PUSHED = new BlockPos(3, 2, 3);

	/** The original's matter blocks carried a tile entity, which the 1.2.5 piston never moves. */
	@GameTest
	public void pistonsDoNotMoveTheMatterBlocks(GameTestHelper helper) {
		helper.assertTrue(pushable(helper, Blocks.COBBLESTONE), "a piston moves cobblestone");
		for (Block block : List.of(Ee2Materials.DARK_MATTER_BLOCK, Ee2Materials.RED_MATTER_BLOCK)) {
			helper.assertFalse(pushable(helper, block), "a piston moves " + block);
		}
		helper.succeed();
	}

	@GameTest
	public void matterBlocksKeepTheOriginalStrength(GameTestHelper helper) {
		assertStrength(helper, Ee2Materials.DARK_MATTER_BLOCK, 1000000.0F);
		assertStrength(helper, Ee2Materials.RED_MATTER_BLOCK, 2000000.0F);
		helper.succeed();
	}

	private static void assertStrength(GameTestHelper helper, Block block, float strength) {
		helper.assertValueEqual(block.defaultDestroyTime(), strength, "hardness of " + block);
		helper.assertValueEqual(block.getExplosionResistance(), strength, "explosion resistance of " + block);
	}

	/** Whether a piston pushing east would move {@code block}. */
	private static boolean pushable(GameTestHelper helper, Block block) {
		helper.setBlock(PUSHED, block);
		return PistonBaseBlock.isPushable(block.defaultBlockState(), helper.getLevel(), helper.absolutePos(PUSHED), Direction.EAST, false, Direction.EAST);
	}
}
