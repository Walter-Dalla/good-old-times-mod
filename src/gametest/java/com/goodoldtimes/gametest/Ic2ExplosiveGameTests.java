package com.goodoldtimes.gametest;

import com.goodoldtimes.ic2.Ic2Explosives;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** In-world checks of the IndustrialCraft 2 explosive area. */
public class Ic2ExplosiveGameTests {
	/** Centre of a dirt box that spans the structure from x and z 0 to 6, y 1 to 7. */
	private static final BlockPos CENTRE = new BlockPos(3, 4, 3);

	/**
	 * Power 5.5 inside dirt: the rays cross about two dirt blocks, so the centre and its neighbours
	 * go (and drop dirt at drop rate 1), the obsidian beside the centre stays, and the box's corner,
	 * out of reach, stays.
	 */
	@GameTest
	public void explosionRemovesWeakBlocksAndKeepsObsidian(GameTestHelper helper) {
		for (int x = 0; x <= 6; x++) {
			for (int y = 1; y <= 7; y++) {
				for (int z = 0; z <= 6; z++) {
					helper.setBlock(new BlockPos(x, y, z), Blocks.DIRT);
				}
			}
		}
		BlockPos obsidian = CENTRE.east();
		helper.setBlock(obsidian, Blocks.OBSIDIAN);
		BlockPos at = helper.absolutePos(CENTRE);
		Ic2Explosives.explode(helper.getLevel(), readAs(at.getX()), readAs(at.getY()), readAs(at.getZ()), 5.5F, 1.0F);
		helper.assertBlockPresent(Blocks.AIR, CENTRE);
		helper.assertBlockPresent(Blocks.AIR, CENTRE.west());
		helper.assertBlockPresent(Blocks.AIR, CENTRE.above());
		helper.assertBlockPresent(Blocks.OBSIDIAN, obsidian);
		helper.assertBlockPresent(Blocks.DIRT, new BlockPos(0, 1, 0));
		helper.assertBlockPresent(Blocks.DIRT, new BlockPos(6, 7, 6));
		helper.assertItemEntityPresent(Items.DIRT, CENTRE, 5.0);
		helper.succeed();
	}

	/**
	 * A coordinate the explosion reads as block {@code block}: it truncates toward zero, so a
	 * negative block is read from half a block below it (where the test structure lands varies).
	 */
	private static double readAs(int block) {
		return block >= 0 ? block + 0.5 : block - 0.5;
	}
}
