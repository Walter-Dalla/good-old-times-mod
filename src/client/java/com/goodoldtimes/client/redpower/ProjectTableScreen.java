package com.goodoldtimes.client.redpower;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.ProjectTableMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The project table's screen (176 × 222), over the original texture: the table's name and the inventory label. */
public class ProjectTableScreen extends AbstractContainerScreen<ProjectTableMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/project_table.png");
	private static final int TEXTURE_SIZE = 256;
	private static final int WIDTH = 176;
	private static final int HEIGHT = 222;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF404040;
	private static final int TITLE_X = 60;
	private static final int TITLE_Y = 6;
	private static final int INVENTORY_LABEL_X = 8;
	private static final int INVENTORY_LABEL_Y = HEIGHT - 94;

	public ProjectTableScreen(ProjectTableMenu menu, Inventory inventory, Component title) {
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
