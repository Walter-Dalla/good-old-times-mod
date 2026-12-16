package com.goodoldtimes.client.buildcraft;

import com.goodoldtimes.buildcraft.BuildCraftGates;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.transport.PipeTransport;
import com.goodoldtimes.client.ClientRegistries;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/**
 * Client registration of the Gates area of BuildCraft: the structure pipe's renderer, which draws
 * its wires and gate (the other pipe renderers draw them beside what they carry), and the gate
 * screen. Called from {@link BuildCraftClient#register()}.
 */
final class BuildCraftGatesClient {
	private BuildCraftGatesClient() {
	}

	static void register() {
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), BuildCraftTransport.blockEntityType(PipeTransport.STRUCTURE),
				StructurePipeRenderer::new);
		MenuScreens.register(ClientRegistries.menuScreens(), BuildCraftGates.gateMenu(), GateScreen::new);
	}
}
