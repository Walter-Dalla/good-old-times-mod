package com.goodoldtimes.client.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.PumpMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The pump's screen (176 × 166): the container slot, the charge slot, an energy gauge between them
 * that fills from the bottom, and on the right a tank whose bar rises with the pump charge, a level
 * mark riding its top and a glass with a scale drawn over it.
 * <p>
 * The gauge, bar, mark and glass positions below are drawn by {@code tools/textures/ic2_mining.py}
 * ({@code ENERGY_FRAME}, {@code ENERGY_SPRITE}, {@code TANK_FRAME}, {@code BAR_SPRITE},
 * {@code MARK_SPRITE}, {@code GLASS_SPRITE}); the slots are {@link PumpMenu}'s. Change both together.
 */
public class PumpScreen extends AbstractContainerScreen<PumpMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/ic2_pump.png");
	private static final int TEXTURE_SIZE = 256;
	private static final int WIDTH = 176;
	private static final int HEIGHT = 166;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	private static final int INVENTORY_LABEL_Y = 72;
	/** The empty gauge in the background, and the full one in the sheet; drawn from the bottom up. */
	static final int ENERGY_X = 62;
	static final int ENERGY_Y = 36;
	static final int ENERGY_U = 176;
	static final int ENERGY_V = 0;
	static final int ENERGY_SIZE = 14;
	/** The bar inside the tank, drawn from the bottom up. */
	static final int BAR_X = 99;
	static final int BAR_Y = 25;
	static final int BAR_U = 176;
	static final int BAR_V = 14;
	static final int BAR_WIDTH = 12;
	static final int BAR_HEIGHT = 41;
	/** The level mark, its top at the bar's top less {@link #MARK_LIFT}, so it sits on the bar. */
	static final int MARK_U = 176;
	static final int MARK_V = 55;
	static final int MARK_HEIGHT = 5;
	static final int MARK_LIFT = 5;
	/** The glass over the tank. */
	static final int GLASS_X = 98;
	static final int GLASS_Y = 19;
	static final int GLASS_U = 188;
	static final int GLASS_V = 14;
	static final int GLASS_WIDTH = 13;
	static final int GLASS_HEIGHT = 47;

	public PumpScreen(PumpMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
		int energy = ElectricMachineScreen.scaled(menu.energyLevel(), ENERGY_SIZE);
		if (energy > 0) {
			graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos + ENERGY_X, topPos + ENERGY_Y + ENERGY_SIZE - energy,
					ENERGY_U, ENERGY_V + ENERGY_SIZE - energy, ENERGY_SIZE, energy, TEXTURE_SIZE, TEXTURE_SIZE);
		}
		int charge = ElectricMachineScreen.scaled(menu.chargeLevel(), BAR_HEIGHT);
		int barTop = BAR_Y + BAR_HEIGHT - charge;
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos + BAR_X, topPos + barTop - MARK_LIFT, MARK_U, MARK_V,
				BAR_WIDTH, MARK_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
		if (charge > 0) {
			graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos + BAR_X, topPos + barTop, BAR_U, BAR_V + BAR_HEIGHT - charge,
					BAR_WIDTH, charge, TEXTURE_SIZE, TEXTURE_SIZE);
		}
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos + GLASS_X, topPos + GLASS_Y, GLASS_U, GLASS_V,
				GLASS_WIDTH, GLASS_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, (imageWidth - font.width(title)) / 2, 6, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, 8, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
	}
}
