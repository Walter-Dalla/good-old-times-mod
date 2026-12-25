package com.goodoldtimes.client.redpower;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.redpower.GatePayloads;
import com.goodoldtimes.redpower.RedPowerLogic;
import com.goodoldtimes.redpower.logic.GateSettings;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** Client side of RedPower 2's logic gates. */
public final class RedPowerLogicClient {
	private RedPowerLogicClient() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(GatePayloads.Open.TYPE, (payload, context) -> open(payload));
		GateDraw.register();
		MicroModels.registerCore(RedPowerLogic.GATE_BLOCK, new GateDraw());
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), RedPowerLogic.GATE_ENTITY, GatePointerRenderer::new);
		GateItemModel.register();
	}

	/** Opens the screen of a gate; does nothing when the client sees no gate there or the values are of no screen. */
	private static void open(GatePayloads.Open payload) {
		Minecraft client = Minecraft.getInstance();
		if (client.level != null && client.level.getBlockEntity(payload.pos()) instanceof GatePayloads.Target
				&& GateSettings.hasScreen(payload.values().length)) {
			client.setScreenAndShow(new GateScreen(client.level.getBlockState(payload.pos()).getBlock().getName(), payload.pos(), payload.values()));
		}
	}
}
