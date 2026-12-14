package com.goodoldtimes.client.forestry;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.BiogasEngineMenu;
import com.goodoldtimes.forestry.energy.BiogasEngineRule;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * The screen of the biogas engine (176 x 166): the sheet {@code gui/container/biogas_engine}, the
 * flame beside the tanks while the engine burns, and the fuel and the heating gauges (16 x 58),
 * filled from the bottom with the still sprite of their liquid (the heating tank holds lava) in
 * 16-pixel tiles, the scale drawn over a gauge that holds something.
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
	/** The liquid sprites are drawn in tiles of this height, from the bottom of the gauge. */
	private static final int TILE = 16;
	/** The scale drawn over a gauge: (176, 0) on the sheet, 16 x 60. */
	private static final int SCALE_U = 176;
	private static final int SCALE_V = 0;
	private static final int SCALE_HEIGHT = 60;
	/** The game's water sprite is grey and tinted by the biome: the default water colour. */
	private static final int WATER_TINT = 0xFF3F76E4;
	private static final int NO_TINT = -1;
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
		gauge(graphics, HEATING_GAUGE_X, Fluids.LAVA, menu.heatingQty());
	}

	/**
	 * The gauge at {@code gaugeX} when its tank holds something: the lowest rows, the units scaled to
	 * 58, filled with 16 x 16 tiles of the liquid's still sprite from the bottom up (the scissor
	 * cuts the top tile), then the scale over it.
	 */
	private void gauge(GuiGraphicsExtractor graphics, int gaugeX, @Nullable Fluid fluid, int units) {
		int rows = ForestryEngineGeometry.gaugeRows(units, BiogasEngineRule.TANK_CAPACITY);
		if (rows <= 0) {
			return;
		}
		int x = leftPos + gaugeX;
		if (fluid != null) {
			TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getFluidStateModelSet()
					.get(fluid.defaultFluidState()).stillMaterial().sprite();
			int tint = fluid == Fluids.WATER ? WATER_TINT : NO_TINT;
			int bottom = topPos + GAUGE_Y + GAUGE_HEIGHT;
			graphics.enableScissor(x, bottom - rows, x + GAUGE_WIDTH, bottom);
			for (int y = bottom - TILE; y + TILE > bottom - rows; y -= TILE) {
				graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, GAUGE_WIDTH, TILE, tint);
			}
			graphics.disableScissor();
		}
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, x, topPos + GAUGE_Y, SCALE_U, SCALE_V, GAUGE_WIDTH, SCALE_HEIGHT,
				PeatEngineScreen.TEXTURE_SIZE, PeatEngineScreen.TEXTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, TITLE_X, PeatEngineScreen.TITLE_Y, PeatEngineScreen.LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, PeatEngineScreen.LABEL_X, PeatEngineScreen.INVENTORY_LABEL_Y,
				PeatEngineScreen.LABEL_COLOUR, false);
	}
}
