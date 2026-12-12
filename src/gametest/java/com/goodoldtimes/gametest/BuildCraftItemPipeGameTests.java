package com.goodoldtimes.gametest;

import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.transport.PipeTransport;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;

/** In-world checks of the BuildCraft pipes that carry items. */
public class BuildCraftItemPipeGameTests {
	/** Every item pipe, placed, has an {@code item_pipe} block entity of its own kind. */
	@GameTest
	public void itemPipesHaveTheirBlockEntity(GameTestHelper helper) {
		BuildCraftTransportGameTests.checkBlockEntities(helper, PipeTransport.ITEMS, BuildCraftTransport.ITEM_PIPE);
		helper.succeed();
	}
}
