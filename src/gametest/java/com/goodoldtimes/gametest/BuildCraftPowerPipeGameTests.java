package com.goodoldtimes.gametest;

import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.transport.PipeTransport;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;

/** In-world checks of the BuildCraft pipes that carry MJ. */
public class BuildCraftPowerPipeGameTests {
	/** Every power pipe, placed, has a {@code power_pipe} block entity of its own kind. */
	@GameTest
	public void powerPipesHaveTheirBlockEntity(GameTestHelper helper) {
		BuildCraftTransportGameTests.checkBlockEntities(helper, PipeTransport.POWER, BuildCraftTransport.POWER_PIPE);
		helper.succeed();
	}
}
