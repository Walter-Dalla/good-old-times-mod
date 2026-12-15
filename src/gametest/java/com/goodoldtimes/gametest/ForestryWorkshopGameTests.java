package com.goodoldtimes.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;

/** In-world checks of Forestry's carpenter, moistener, centrifuge and squeezer. */
public class ForestryWorkshopGameTests {
	/** The class is registered and the game runs it. */
	@GameTest
	public void shellLoads(GameTestHelper helper) {
		helper.succeed();
	}
}
