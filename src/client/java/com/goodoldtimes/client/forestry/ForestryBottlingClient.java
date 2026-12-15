package com.goodoldtimes.client.forestry;

import com.goodoldtimes.client.forestry.FactoryMachineGeometry.Tanks;
import com.goodoldtimes.forestry.ForestryBottling;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** Client registration of the Forestry bottling area: bottler and the rain tank. */
final class ForestryBottlingClient {
	private ForestryBottlingClient() {
	}

	static void register() {
		BlockEntityRenderers.register(ForestryClient.renderers(), ForestryBottling.RAIN_TANK_ENTITY,
				context -> new FactoryMachineRenderer(ForestryBottling.RAIN_TANK_ID, Tanks.RESOURCE));
		MenuScreens.register(ForestryClient.screens(), ForestryBottling.RAIN_TANK_MENU, RainTankScreen::new);
		BlockEntityRenderers.register(ForestryClient.renderers(), ForestryBottling.BOTTLER_ENTITY,
				context -> new FactoryMachineRenderer(ForestryBottling.BOTTLER_ID, Tanks.RESOURCE));
		MenuScreens.register(ForestryClient.screens(), ForestryBottling.BOTTLER_MENU, BottlerScreen::new);
	}
}
