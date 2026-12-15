package com.goodoldtimes.client.logisticspipes;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.logisticspipes.GhostMenu;
import com.goodoldtimes.logisticspipes.ItemSinkMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;

/**
 * The list of a basic logistics pipe or of an item sink, terminus or passive supplier module
 * (175 × 142): nine ghost slots over the player's inventory, and for the item sink the button of
 * the default route between them. The title comes with the menu, by its variant.
 */
public class ItemSinkScreen extends AbstractContainerScreen<ItemSinkMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/logistics_item_sink.png");
	private static final int TEXTURE_SIZE = 256;
	private static final int WIDTH = 175;
	private static final int HEIGHT = 142;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF404040;
	private static final int COUNT_COLOUR = 0xFFFFFFFF;
	private static final int LABEL_X = 8;
	private static final int TITLE_Y = 6;
	private static final int INVENTORY_LABEL_Y = HEIGHT - 92;
	private static final int ROUTE_LABEL_X = 65;
	private static final int ROUTE_LABEL_Y = 45;
	private static final int BUTTON_X = 137;
	private static final int BUTTON_Y = 37;
	private static final int BUTTON_WIDTH = 30;
	private static final int BUTTON_HEIGHT = 20;
	/** Right and top of a count's last digit in its slot, where the game draws a stack's count. */
	private static final int COUNT_RIGHT = 17;
	private static final int COUNT_TOP = 9;
	private static final Component DEFAULT_ROUTE = Component.translatable("container.good-old-times.logistics.default_route");
	private static final Component YES = Component.translatable("container.good-old-times.logistics.yes");
	private static final Component NO = Component.translatable("container.good-old-times.logistics.no");

	/** Shows and flips the default route; null in the variants without one. */
	private @Nullable Button route;

	public ItemSinkScreen(ItemSinkMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	@Override
	protected void init() {
		super.init();
		if (menu.variant() == ItemSinkMenu.Variant.WANTED) {
			route = addRenderableWidget(Button.builder(routeMessage(), button -> flip())
					.bounds(leftPos + BUTTON_X, topPos + BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
		}
	}

	private Component routeMessage() {
		return menu.defaultRoute() ? YES : NO;
	}

	private void flip() {
		if (minecraft != null && minecraft.gameMode != null) {
			minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ItemSinkMenu.BUTTON_DEFAULT_ROUTE);
		}
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		if (route != null) {
			route.setMessage(routeMessage());
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, LABEL_X, TITLE_Y, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, LABEL_X, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
		if (route != null) {
			graphics.text(font, DEFAULT_ROUTE, ROUTE_LABEL_X, ROUTE_LABEL_Y, LABEL_COLOUR, false);
		}
	}

	/** The counts go over the items, which the game draws after the labels. */
	@Override
	protected void extractSlots(GuiGraphicsExtractor graphics) {
		super.extractSlots(graphics);
		for (Slot slot : menu.slots) {
			int count = GhostMenu.ghostCount(slot);
			if (count > 1) {
				String text = Integer.toString(count);
				graphics.text(font, text, leftPos + slot.x + COUNT_RIGHT - font.width(text), topPos + slot.y + COUNT_TOP, COUNT_COLOUR, true);
			}
		}
	}
}
