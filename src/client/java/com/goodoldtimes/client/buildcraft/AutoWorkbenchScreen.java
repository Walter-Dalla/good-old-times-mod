package com.goodoldtimes.client.buildcraft;

import com.goodoldtimes.buildcraft.AutoWorkbenchMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of the automatic crafting table (176 × 166), as the 1.2.5 one: the crafting grid, the
 * result and the player's inventory on a crafting-table panel, the title at the left margin. The
 * slots are the menu's; the screen only draws the panel and the labels.
 * <p>
 * The panel is the game's own crafting table one, as in 1.2.5: it draws the frames where
 * {@link AutoWorkbenchMenu} has its slots.
 */
public class AutoWorkbenchScreen extends AbstractContainerScreen<AutoWorkbenchMenu> {
	/** The crafting table's panel in the game's resources; the mod has no copy of it. */
	static final String PANEL = "minecraft:textures/gui/container/crafting_table.png";
	private static final Identifier BACKGROUND = Identifier.parse(PANEL);
	private static final int TEXTURE_SIZE = 256;
	static final int WIDTH = 176;
	static final int HEIGHT = 166;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	/**
	 * The 1.2.5 screen put its short "Crafting" at x 28; the translated titles are longer (the
	 * Portuguese one is 145 pixels), so the title starts at the panel's left margin to fit.
	 */
	static final int TITLE_X = 8;
	static final int TITLE_Y = 6;
	static final int INVENTORY_LABEL_X = 8;
	static final int INVENTORY_LABEL_Y = HEIGHT - 96 + 2;

	public AutoWorkbenchScreen(AutoWorkbenchMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, TITLE_X, TITLE_Y, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, INVENTORY_LABEL_X, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
	}
}
