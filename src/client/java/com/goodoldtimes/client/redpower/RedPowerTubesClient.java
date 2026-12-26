package com.goodoldtimes.client.redpower;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.redpower.RedPowerTubes;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** Client side of RedPower 2's pneumatic tubes. */
public final class RedPowerTubesClient {
	private RedPowerTubesClient() {
	}

	public static void register() {
		MicroModels.registerCore(RedPowerTubes.TUBE_BLOCK, new TubeDraw());
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), RedPowerTubes.TUBE_ENTITY, TubeItemsRenderer::new);
		TubeItemModel.register();
	}
}
