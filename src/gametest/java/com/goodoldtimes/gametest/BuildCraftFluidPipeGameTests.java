package com.goodoldtimes.gametest;

import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.transport.PipeTransport;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;

/** In-world checks of the BuildCraft pipes that carry liquids. */
public class BuildCraftFluidPipeGameTests {
	/** Every liquid pipe, placed, has a {@code fluid_pipe} block entity of its own kind. */
	@GameTest
	public void fluidPipesHaveTheirBlockEntity(GameTestHelper helper) {
		BuildCraftTransportGameTests.checkBlockEntities(helper, PipeTransport.FLUIDS, BuildCraftTransport.FLUID_PIPE);
		helper.succeed();
	}
}
