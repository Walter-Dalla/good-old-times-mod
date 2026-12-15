package com.goodoldtimes.client.logisticspipes;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.logisticspipes.CraftingPipeMenu;
import com.goodoldtimes.logisticspipes.GhostMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * The template of a crafting pipe (195 × 187): the inputs in a row, the result below them and, in
 * the panel behind the last three inputs, the satellite they go to, with a square that tells
 * whether it is in reach.
 */
public class CraftingPipeScreen extends AbstractContainerScreen<CraftingPipeMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/logistics_crafting.png");
	private static final Identifier LINKED = GoodOldTimes.id("textures/block/logistics_pipe_routed.png");
	private static final Identifier NOT_LINKED = GoodOldTimes.id("textures/block/logistics_pipe_not_routed.png");
	private static final int TEXTURE_SIZE = 256;
	private static final int WIDTH = 195;
	private static final int HEIGHT = 187;
	private static final String KEY = "container.good-old-times.logistics.crafting.";
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF404040;

	private static final int INPUTS_X = 18;
	private static final int INPUTS_Y = 7;
	private static final int OUTPUT_X = 48;
	private static final int OUTPUT_Y = 67;
	private static final int INVENTORY_X = 18;
	private static final int INVENTORY_Y = 86;
	/** The satellite's text ends at the right edge of its panel, as it may be wider than the panel. */
	private static final int SATELLITE_RIGHT = 178;
	private static final int SATELLITE_Y = 7;

	private static final int BUTTON_HEIGHT = 10;
	private static final int STEP_WIDTH = 10;
	private static final int STEP_Y = 50;
	private static final int PREVIOUS_X = 129;
	private static final int NEXT_X = 164;
	private static final int SHOW_X = 138;
	private static final int SHOW_Y = 75;
	private static final int SHOW_WIDTH = 30;
	private static final int IMPORT_X = 47;
	private static final int IMPORT_Y = 50;
	private static final int IMPORT_WIDTH = 37;

	/** The square of the link, between the two step buttons. */
	private static final int LINK_X = 147;
	private static final int LINK_SIZE = 10;
	/** Where the square is cut from the pipe texture, stretched to {@link #TEXTURE_SIZE}. */
	private static final float LINK_U = 120.0F;

	public CraftingPipeScreen(CraftingPipeMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	@Override
	protected void init() {
		super.init();
		addMenuButton(Component.literal(">"), NEXT_X, STEP_Y, STEP_WIDTH, CraftingPipeMenu.BUTTON_NEXT_SATELLITE);
		addMenuButton(Component.literal("<"), PREVIOUS_X, STEP_Y, STEP_WIDTH, CraftingPipeMenu.BUTTON_PREVIOUS_SATELLITE);
		addMenuButton(text("show"), SHOW_X, SHOW_Y, SHOW_WIDTH, CraftingPipeMenu.BUTTON_SHOW);
		addMenuButton(text("import"), IMPORT_X, IMPORT_Y, IMPORT_WIDTH, CraftingPipeMenu.BUTTON_IMPORT);
	}

	private void addMenuButton(Component message, int x, int y, int width, int menuButton) {
		addRenderableWidget(Button.builder(message, button -> press(menuButton))
				.bounds(leftPos + x, topPos + y, width, BUTTON_HEIGHT).build());
	}

	private void press(int menuButton) {
		if (minecraft != null && minecraft.gameMode != null) {
			minecraft.gameMode.handleInventoryButtonClick(menu.containerId, menuButton);
		}
	}

	private static Component text(String key, Object... values) {
		return Component.translatable(KEY + key, values);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
		if (menu.satelliteId() != 0) {
			graphics.blit(GuiPipeline.TEXTURED, menu.satelliteLinked() ? LINKED : NOT_LINKED, leftPos + LINK_X, topPos + STEP_Y,
					LINK_U, 0.0F, LINK_SIZE, LINK_SIZE, TEXTURE_SIZE, TEXTURE_SIZE);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		label(graphics, text("inputs"), INPUTS_X, INPUTS_Y);
		label(graphics, text("output"), OUTPUT_X, OUTPUT_Y);
		label(graphics, text("inventory"), INVENTORY_X, INVENTORY_Y);
		Component satellite = text("satellite", menu.satelliteId() == 0 ? text("off") : Component.literal(Integer.toString(menu.satelliteId())));
		label(graphics, satellite, SATELLITE_RIGHT - font.width(satellite), SATELLITE_Y);
	}

	private void label(GuiGraphicsExtractor graphics, Component text, int x, int y) {
		graphics.text(font, text, x, y, LABEL_COLOUR, false);
	}

	/** The stack of a ghost slot is always one item: its count is drawn here. */
	@Override
	protected void extractSlots(GuiGraphicsExtractor graphics) {
		super.extractSlots(graphics);
		for (Slot slot : menu.slots) {
			int count = GhostMenu.ghostCount(slot);
			if (count > 1) {
				graphics.itemDecorations(font, slot.getItem(), leftPos + slot.x, topPos + slot.y, Integer.toString(count));
			}
		}
	}
}
