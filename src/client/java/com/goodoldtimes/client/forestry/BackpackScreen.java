package com.goodoldtimes.client.forestry;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.BackpackItem;
import com.goodoldtimes.forestry.BackpackMenu;
import com.goodoldtimes.forestry.BeePages;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of a backpack: one sheet for each tier and no text, as in the original. The apiarist's bag has the
 * pages of {@link BeePagesPanel} and the {@link BeeInventoryPanel}.
 */
public final class BackpackScreen extends AbstractContainerScreen<BackpackMenu> {
	private static final int WIDTH = 176;
	private static final int TIER_1_HEIGHT = 166;
	private static final int TIER_2_HEIGHT = 192;
	private static final Identifier TIER_1 = GoodOldTimes.id("textures/gui/container/forestry_factory/backpack.png");
	private static final Identifier TIER_2 = GoodOldTimes.id("textures/gui/container/forestry_factory/backpack_t2.png");

	/** Used only by the apiarist's bag. */
	private final BeeInventoryPanel panel = new BeeInventoryPanel();

	public BackpackScreen(BackpackMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, menu.pages() == null ? WIDTH : BeePagesPanel.WIDTH, height(menu));
	}

	private static int height(BackpackMenu menu) {
		if (menu.pages() != null) {
			return BeePagesPanel.HEIGHT;
		}
		return isTier2(menu) ? TIER_2_HEIGHT : TIER_1_HEIGHT;
	}

	private static boolean isTier2(BackpackMenu menu) {
		return menu.type().slots() == BackpackItem.TIER_2_SLOTS;
	}

	@Override
	protected void init() {
		super.init();
		if (menu.pages() != null) {
			BeePagesPanel.addButtons(leftPos, topPos, this::addRenderableWidget, this::press);
		}
	}

	private void press(int button) {
		if (minecraft.gameMode != null) {
			minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
		}
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		boolean handled = super.mouseReleased(event);
		panel.released(getHoveredSlot());
		return handled;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		if (menu.pages() != null) {
			BeePagesPanel.drawSheet(graphics, leftPos, topPos);
		} else {
			graphics.blit(GuiPipeline.TEXTURED, isTier2(menu) ? TIER_2 : TIER_1, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight,
					PeatEngineScreen.TEXTURE_SIZE, PeatEngineScreen.TEXTURE_SIZE);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		BeePages pages = menu.pages();
		if (pages != null) {
			BeePagesPanel.drawPage(graphics, font, pages);
			panel.draw(graphics, font, pages);
		}
	}
}
