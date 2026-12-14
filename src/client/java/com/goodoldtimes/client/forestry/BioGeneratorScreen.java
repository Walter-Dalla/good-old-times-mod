package com.goodoldtimes.client.forestry;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.BioGeneratorMenu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;

/**
 * The screen of the bio generator (176 x 166): the sheet {@code gui/container/bio_generator}, the
 * energy bar growing rightwards with the store, and the tank gauge (16 x 58) filled from the
 * bottom with the still sprite of its liquid in 16-pixel tiles, the scale drawn over it, only
 * while the tank holds something. The title is the only text: the original draws no inventory
 * label.
 */
public class BioGeneratorScreen extends AbstractContainerScreen<BioGeneratorMenu> {
	private static final int TITLE_X = 60;
	private static final int ENERGY_X = 108;
	private static final int ENERGY_Y = 38;
	private static final int ENERGY_HEIGHT = 18;
	/** The full energy bar on the sheet. */
	private static final int ENERGY_U = 176;
	private static final int ENERGY_V = 91;
	private static final int GAUGE_X = 49;
	private static final int GAUGE_Y = 17;
	private static final int GAUGE_WIDTH = 16;
	private static final int GAUGE_HEIGHT = ForestryEngineGeometry.GAUGE_HEIGHT;
	/** The liquid sprites are drawn in tiles of this height, from the bottom of the gauge. */
	private static final int TILE = 16;
	/** The scale drawn over the gauge: (176, 0) on the sheet, 16 x 60. */
	private static final int SCALE_U = 176;
	private static final int SCALE_V = 0;
	private static final int SCALE_HEIGHT = 60;
	/** Biomass and biofuel, the only liquids the tank takes, are drawn as their sprites are. */
	private static final int NO_TINT = -1;
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/bio_generator.png");

	public BioGeneratorScreen(BioGeneratorMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, PeatEngineScreen.WIDTH, PeatEngineScreen.HEIGHT);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight,
				PeatEngineScreen.TEXTURE_SIZE, PeatEngineScreen.TEXTURE_SIZE);
		int energy = BioGeneratorGeometry.energyBarWidth(menu.stored(), menu.capacity());
		if (energy > 0) {
			graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos + ENERGY_X, topPos + ENERGY_Y, ENERGY_U, ENERGY_V,
					energy, ENERGY_HEIGHT, PeatEngineScreen.TEXTURE_SIZE, PeatEngineScreen.TEXTURE_SIZE);
		}
		gauge(graphics);
	}

	/**
	 * The gauge, when the tank holds a liquid: the lowest rows, the units scaled to 58, filled with
	 * 16 x 16 tiles of the liquid's still sprite from the bottom up (the scissor cuts the top tile),
	 * then the scale over it.
	 */
	private void gauge(GuiGraphicsExtractor graphics) {
		int rows = BioGeneratorGeometry.gaugeRows(menu.fuelQty());
		Fluid fluid = menu.fuelFluid();
		if (rows <= 0 || fluid == null) {
			return;
		}
		int x = leftPos + GAUGE_X;
		TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getFluidStateModelSet()
				.get(fluid.defaultFluidState()).stillMaterial().sprite();
		int bottom = topPos + GAUGE_Y + GAUGE_HEIGHT;
		graphics.enableScissor(x, bottom - rows, x + GAUGE_WIDTH, bottom);
		for (int y = bottom - TILE; y + TILE > bottom - rows; y -= TILE) {
			graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, GAUGE_WIDTH, TILE, NO_TINT);
		}
		graphics.disableScissor();
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, x, topPos + GAUGE_Y, SCALE_U, SCALE_V, GAUGE_WIDTH, SCALE_HEIGHT,
				PeatEngineScreen.TEXTURE_SIZE, PeatEngineScreen.TEXTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, TITLE_X, PeatEngineScreen.TITLE_Y, PeatEngineScreen.LABEL_COLOUR, false);
	}
}
