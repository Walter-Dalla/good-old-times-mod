package com.goodoldtimes.client.logisticspipes;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.logisticspipes.GhostMenu;
import com.goodoldtimes.logisticspipes.StockMenu;
import com.goodoldtimes.logisticspipes.request.ExtractionMode;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * The screen of a {@link StockMenu} (194 × 186), each {@link StockMenu.Variant} with its own
 * buttons, at the places of the 0.2.5B ones. What the buttons change comes back from the server.
 */
public class StockScreen extends AbstractContainerScreen<StockMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/logistics_stock.png");
	private static final int TEXTURE_SIZE = 256;
	private static final int WIDTH = 194;
	private static final int HEIGHT = 186;
	private static final String KEY = "container.good-old-times.logistics.";
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF404040;

	private static final int TITLE_Y = 6;
	private static final int INVENTORY_LABEL_X = 18;
	private static final int INVENTORY_LABEL_Y = HEIGHT - 102;
	private static final int BUTTON_HEIGHT = 20;
	/** The include or exclude text, to the right of the items, over its button. */
	private static final int FILTER_X = 137;
	private static final int FILTER_TEXT_Y = 24;
	private static final int FILTER_BUTTON_Y = 34;
	private static final int FILTER_BUTTON_WIDTH = 45;
	/** The extraction mode, below its button at the left edge. */
	private static final int MODE_BUTTON_X = 7;
	private static final int MODE_BUTTON_Y = 52;
	private static final int SMALL_BUTTON_WIDTH = 38;
	private static final int MODE_TEXT_X = 9;
	private static final int SETTING_TEXT_Y = HEIGHT - 112;
	/** The partial requests: the text ends just before the button. */
	private static final int PARTIAL_BUTTON_X = 142;
	private static final int PARTIAL_BUTTON_Y = 68;
	private static final int PARTIAL_TEXT_RIGHT = PARTIAL_BUTTON_X - 4;

	public StockScreen(StockMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	@Override
	protected void init() {
		super.init();
		if (menu.variant() == StockMenu.Variant.PROVIDER) {
			addSwitch(FILTER_X, FILTER_BUTTON_Y, FILTER_BUTTON_WIDTH, StockMenu.BUTTON_FLAG);
			addSwitch(MODE_BUTTON_X, MODE_BUTTON_Y, SMALL_BUTTON_WIDTH, StockMenu.BUTTON_MODE);
		} else {
			addSwitch(PARTIAL_BUTTON_X, PARTIAL_BUTTON_Y, SMALL_BUTTON_WIDTH, StockMenu.BUTTON_FLAG);
		}
	}

	private void addSwitch(int x, int y, int width, int menuButton) {
		addRenderableWidget(Button.builder(text("switch"), button -> press(menuButton))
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
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		label(graphics, title, (WIDTH - font.width(title)) / 2, TITLE_Y);
		label(graphics, playerInventoryTitle, INVENTORY_LABEL_X, INVENTORY_LABEL_Y);
		if (menu.variant() == StockMenu.Variant.PROVIDER) {
			label(graphics, text(menu.flag() ? "provider.exclude" : "provider.include"), FILTER_X, FILTER_TEXT_Y);
			label(graphics, text("provider.mode", modeName(menu.mode())), MODE_TEXT_X, SETTING_TEXT_Y);
		} else {
			Component partial = text("supplier.partial", text(menu.flag() ? "yes" : "no"));
			label(graphics, partial, PARTIAL_TEXT_RIGHT - font.width(partial), SETTING_TEXT_Y);
		}
	}

	private void label(GuiGraphicsExtractor graphics, Component text, int x, int y) {
		graphics.text(font, text, x, y, LABEL_COLOUR, false);
	}

	private static Component modeName(ExtractionMode mode) {
		return text(switch (mode) {
			case NORMAL -> "mode.normal";
			case LEAVE_FIRST -> "mode.leave_first";
			case LEAVE_LAST -> "mode.leave_last";
			case LEAVE_FIRST_AND_LAST -> "mode.leave_first_and_last";
			case LEAVE_ONE -> "mode.leave_one";
		});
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
