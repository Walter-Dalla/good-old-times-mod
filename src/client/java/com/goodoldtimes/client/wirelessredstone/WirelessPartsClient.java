package com.goodoldtimes.client.wirelessredstone;

import java.util.List;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.client.redpower.MicroModels;
import com.goodoldtimes.wirelessredstone.WirelessParts;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** Client side of the wireless blocks: how the transmitter, the receiver and the jammer are drawn. */
final class WirelessPartsClient {
	private WirelessPartsClient() {
	}

	static void register() {
		WirelessPartDraw draw = new WirelessPartDraw();
		List.of(WirelessParts.TRANSMITTER, WirelessParts.RECEIVER, WirelessParts.JAMMER).forEach(block -> MicroModels.registerCore(block, draw));
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), WirelessParts.TRANSMITTER_ENTITY, WirelessPartRenderer::new);
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), WirelessParts.RECEIVER_ENTITY, WirelessPartRenderer::new);
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), WirelessParts.JAMMER_ENTITY, WirelessPartRenderer::new);
		WirelessPartItemModel.register();
	}
}
