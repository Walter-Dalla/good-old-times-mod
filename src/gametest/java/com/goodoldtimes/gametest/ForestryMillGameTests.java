package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.ForestryFarmKit.check;
import static com.goodoldtimes.gametest.ForestryFarmKit.place;
import static com.goodoldtimes.gametest.ForestryFarmKit.reload;

import com.goodoldtimes.forestry.ForesterBlockEntity;
import com.goodoldtimes.forestry.ForestryMills;
import com.goodoldtimes.forestry.cultivation.MillRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * In-world checks of Forestry's three mills: the forester, the rainmaker and the tree tap.
 */
public final class ForestryMillGameTests {
	private static final BlockPos MACHINE = new BlockPos(4, 2, 4);

	@GameTest
	public void millSavesChargeProgressStageAndSpeed(GameTestHelper helper) {
		ForesterBlockEntity mill = place(helper, MACHINE, ForestryMills.FORESTER, ForesterBlockEntity.class);
		mill.mill().arm(0.02F);
		while (mill.charge() < 3) {
			mill.mill().update();
		}
		MillRule.Saved turning = mill.mill().save();
		check(helper, turning.progress() > 0.5F && turning.stage() == 2, "the turn is " + turning);
		MillRule.Saved loaded = reload(helper, MACHINE, ForesterBlockEntity.class).mill().save();
		check(helper, loaded.equals(turning), loaded + " after " + turning);
		helper.succeed();
	}
}
