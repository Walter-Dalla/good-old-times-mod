package com.goodoldtimes.client.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.MinerMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The miner's screen (176 × 166), as 1.95b drew it: the title centred, the inventory label, the
 * four slots and an energy gauge between the pipe slot and the charge slot that fills from the
 * bottom. What the miner is stuck on is saved but never shown, as in 1.95b.
 * <p>
 * The gauge position below is drawn by {@code tools/textures/ic2_mining.py}
 * ({@code MINER_ENERGY_FRAME}, {@code MINER_ENERGY_SPRITE}); the slots are {@link MinerMenu}'s.
 * Change both together.
 */
public class MinerScreen extends AbstractContainerScreen<MinerMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/miner.png");
	private static final int TEXTURE_SIZE = 256;
	private static final int WIDTH = 176;
	private static final int HEIGHT = 166;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	private static final int INVENTORY_LABEL_Y = 72;
	/** The empty gauge in the background, and the full one in the sheet; drawn from the bottom up. */
	static final int ENERGY_X = 81;
	static final int ENERGY_Y = 41;
	static final int ENERGY_U = 176;
	static final int ENERGY_V = 0;
	static final int ENERGY_SIZE = 14;

	public MinerScreen(MinerMenu menu, Inventory inventory, Component title) {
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
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, (imageWidth - font.width(title)) / 2, 6, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, 8, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
	}
}
