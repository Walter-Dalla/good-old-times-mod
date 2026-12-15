package com.goodoldtimes.client.logisticspipes;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.logisticspipes.ChassisMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * The module slots of a chassis (194 × 186; 194 × 256 for the Mk5): beside each, the name of its
 * module and, for a module with a screen of its own, the button that opens it. No title, as in the original.
 */
public class ChassisScreen extends AbstractContainerScreen<ChassisMenu> {
	private static final int TEXTURE_SIZE = 256;
	private static final int WIDTH = 194;
	private static final int HEIGHT = 186;
	private static final int TALL_HEIGHT = 256;
	/** The background of the Mk5, the one whose number is not its count of slots. */
	private static final int TALL_MARK = 5;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF404040;
	private static final int NAME_X = 40;
	private static final int NAME_Y = 14;
	private static final int BUTTON_X = 5;
	private static final int BUTTON_Y = 12;
	private static final int BUTTON_SIZE = 10;

	private final Identifier background;
	/** One per slot, in order. */
	private final List<Button> buttons = new ArrayList<>();

	public ChassisScreen(ChassisMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, menu.tall() ? TALL_HEIGHT : HEIGHT);
		background = GoodOldTimes.id("textures/gui/container/logistics_chassis_mk" + (menu.tall() ? TALL_MARK : menu.moduleSlots()) + ".png");
	}

	@Override
	protected void init() {
		super.init();
		buttons.clear();
		for (int i = 0; i < menu.moduleSlots(); i++) {
			int slot = i;
			buttons.add(addRenderableWidget(Button.builder(Component.literal("!"), button -> open(slot))
					.bounds(leftPos + BUTTON_X, topPos + BUTTON_Y + slot * ChassisMenu.ROW_PITCH, BUTTON_SIZE, BUTTON_SIZE).build()));
		}
		showButtons();
	}

	private void open(int slot) {
		if (minecraft != null && minecraft.gameMode != null) {
			minecraft.gameMode.handleInventoryButtonClick(menu.containerId, slot);
		}
	}

	private void showButtons() {
		for (int slot = 0; slot < buttons.size(); slot++) {
			buttons.get(slot).setVisible(menu.hasScreen(slot));
		}
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		showButtons();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, background, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		for (int slot = 0; slot < menu.moduleSlots(); slot++) {
			ItemStack module = menu.moduleItem(slot);
			if (!module.isEmpty()) {
				graphics.text(font, module.getHoverName(), NAME_X, NAME_Y + slot * ChassisMenu.ROW_PITCH, LABEL_COLOUR, false);
			}
		}
	}
}
