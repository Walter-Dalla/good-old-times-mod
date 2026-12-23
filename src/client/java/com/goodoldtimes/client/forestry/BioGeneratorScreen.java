package com.goodoldtimes.client.forestry;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.core.LiquidGauge;
import com.goodoldtimes.forestry.BioGeneratorMenu;
import com.goodoldtimes.forestry.energy.BioGeneratorRule;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of the bio generator (176 x 166): the sheet {@code gui/container/bio_generator}, the
 * energy bar growing rightwards with the store, and the tank gauge (16 x 58), drawn by
 * {@link LiquidGauge}. The title is the only text: the original draws no inventory label.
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
		LiquidGauge.draw(graphics, leftPos + GAUGE_X, topPos + GAUGE_Y, GAUGE_WIDTH, GAUGE_HEIGHT, menu.fuelFluid(), menu.fuelQty(),
				BioGeneratorRule.TANK_CAPACITY, BACKGROUND);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, TITLE_X, PeatEngineScreen.TITLE_Y, PeatEngineScreen.LABEL_COLOUR, false);
	}
}
