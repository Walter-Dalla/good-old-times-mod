package com.goodoldtimes.client.ic2;

import com.goodoldtimes.ic2.IronFurnaceMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The iron furnace's screen (176 × 166): the input, the fuel slot, the output, a flame between
 * the input and the fuel slot that burns down with the fuel, and an arrow filling with the progress.
 * As in the original, the pictures are the furnace's of the game itself.
 */
public class IronFurnaceScreen extends AbstractContainerScreen<IronFurnaceMenu> {
	public static final Identifier BACKGROUND = Identifier.withDefaultNamespace("textures/gui/container/furnace.png");
	public static final Identifier FLAME = Identifier.withDefaultNamespace("container/furnace/lit_progress");
	public static final Identifier ARROW = Identifier.withDefaultNamespace("container/furnace/burn_progress");
	private static final int TEXTURE_SIZE = 256;
	private static final int WIDTH = 176;
	private static final int HEIGHT = 166;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	private static final int INVENTORY_LABEL_Y = 72;
	private static final int FLAME_X = 56;
	private static final int FLAME_Y = 36;
	private static final int FLAME_SIZE = 14;
	/** The flame has 12 steps and two rows more than its step while any fuel burns, as in 1.2.5. */
	private static final int FLAME_STEPS = 12;
	private static final int ARROW_X = 79;
	private static final int ARROW_Y = 34;
	private static final int ARROW_WIDTH = 24;
	private static final int ARROW_HEIGHT = 16;

	public IronFurnaceScreen(IronFurnaceMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
		if (menu.fuel() > 0) {
			int flame = ElectricMachineScreen.scaled(menu.fuelLevel(), FLAME_STEPS) + FLAME_SIZE - FLAME_STEPS;
			graphics.blitSprite(GuiPipeline.TEXTURED, FLAME, FLAME_SIZE, FLAME_SIZE, 0, FLAME_SIZE - flame,
					leftPos + FLAME_X, topPos + FLAME_Y + FLAME_SIZE - flame, FLAME_SIZE, flame);
		}
		// One column even at 0, as in 1.2.5.
		int progress = Math.min(ARROW_WIDTH, ElectricMachineScreen.scaled(menu.progressLevel(), ARROW_WIDTH) + 1);
		graphics.blitSprite(GuiPipeline.TEXTURED, ARROW, ARROW_WIDTH, ARROW_HEIGHT, 0, 0,
				leftPos + ARROW_X, topPos + ARROW_Y, progress, ARROW_HEIGHT);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, (imageWidth - font.width(title)) / 2, 6, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, 8, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
	}
}
