package com.goodoldtimes.client.forestry;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.core.LiquidGauge;
import com.goodoldtimes.forestry.BiogasEngineMenu;
import com.goodoldtimes.forestry.energy.BiogasEngineRule;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;

/**
 * The screen of the biogas engine (176 x 166): the sheet {@code gui/container/biogas_engine}, the
 * flame beside the tanks while the engine burns, and the fuel and the heating gauges (16 x 58),
 * drawn by {@link LiquidGauge}.
 */
public class BiogasEngineScreen extends AbstractContainerScreen<BiogasEngineMenu> {
	private static final int TITLE_X = 58;
	private static final int FLAME_X = 32;
	private static final int FLAME_Y = 42;
	/** The flame on the sheet starts under the scale. */
	private static final int FLAME_V = 60;
	static final int FUEL_GAUGE_X = 78;
	static final int HEATING_GAUGE_X = 96;
	static final int GAUGE_Y = 19;
	static final int GAUGE_WIDTH = 16;
	static final int GAUGE_HEIGHT = ForestryEngineGeometry.GAUGE_HEIGHT;
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/biogas_engine.png");

	public BiogasEngineScreen(BiogasEngineMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, PeatEngineScreen.WIDTH, PeatEngineScreen.HEIGHT);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight,
				PeatEngineScreen.TEXTURE_SIZE, PeatEngineScreen.TEXTURE_SIZE);
		PeatEngineScreen.flame(graphics, BACKGROUND, leftPos + FLAME_X, topPos + FLAME_Y, FLAME_V, menu.burnTime(), menu.totalBurnTime());
		gauge(graphics, FUEL_GAUGE_X, menu.fuelFluid(), menu.fuelQty());
		gauge(graphics, HEATING_GAUGE_X, menu.heatingFluid(), menu.heatingQty());
	}

	private void gauge(GuiGraphicsExtractor graphics, int gaugeX, @Nullable Fluid fluid, int units) {
		LiquidGauge.draw(graphics, leftPos + gaugeX, topPos + GAUGE_Y, GAUGE_WIDTH, GAUGE_HEIGHT, fluid, units,
				BiogasEngineRule.TANK_CAPACITY, BACKGROUND);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, TITLE_X, PeatEngineScreen.TITLE_Y, PeatEngineScreen.LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, PeatEngineScreen.LABEL_X, PeatEngineScreen.INVENTORY_LABEL_Y,
				PeatEngineScreen.LABEL_COLOUR, false);
	}
}
