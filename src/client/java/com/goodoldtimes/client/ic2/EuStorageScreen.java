package com.goodoldtimes.client.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.EuStorageMenu;
import com.goodoldtimes.ic2.energy.StorageTier;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The screen of a storage block (176 × 166): the two slots, the charge bar, the stored and
 * maximum energy, the packet size, and a button with a redstone dust that moves to the next
 * redstone mode.
 * <p>
 * The sheet is the original one, which also holds the filled bar at ({@link #BAR_U}, {@link #BAR_V}).
 */
public class EuStorageScreen extends AbstractContainerScreen<EuStorageMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/eu_storage.png");
	private static final int TEXTURE_SIZE = 256;
	private static final int WIDTH = 176;
	private static final int HEIGHT = 166;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	/** The filled bar in the texture, and where it is drawn over the empty frame. */
	private static final int BAR_U = 176;
	private static final int BAR_V = 14;
	private static final int BAR_X = 79;
	private static final int BAR_Y = 34;
	private static final int BAR_HEIGHT = 16;
	/** Width of the filled bar in the sheet; the bar never draws wider. */
	private static final int BAR_MAX_WIDTH = 24;
	private static final int BUTTON_X = 152;
	private static final int BUTTON_Y = 4;
	private static final int BUTTON_SIZE = 20;

	private Button modeButton;

	public EuStorageScreen(EuStorageMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	@Override
	protected void init() {
		super.init();
		modeButton = addRenderableWidget(new ModeButton(leftPos + BUTTON_X, topPos + BUTTON_Y, modeMessage(),
				button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, EuStorageMenu.BUTTON_NEXT_MODE)));
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		modeButton.setMessage(modeMessage());
	}

	private Component modeMessage() {
		return Component.translatable(EuStorageMenu.modeMessageKey(menu.mode()));
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
		int energy = menu.energy();
		if (energy > 0) {
			graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos + BAR_X, topPos + BAR_Y, BAR_U, BAR_V,
					barWidth(energy, menu.tier().capacity()), BAR_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
		}
	}

	/** One pixel for any charge, then in proportion, capped at the frame's inside width. */
	static int barWidth(int energy, int capacity) {
		double level = Math.min(1.0, (double) energy / capacity);
		return Math.min(BAR_MAX_WIDTH, (int) (BAR_MAX_WIDTH * level) + 1);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		StorageTier tier = menu.tier();
		graphics.text(font, title, (imageWidth - font.width(title)) / 2, 6, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, 8, 72, LABEL_COLOUR, false);
		graphics.text(font, Component.translatable("container.good-old-times.eu_storage.level"), 79, 25, LABEL_COLOUR, false);
		graphics.text(font, " " + Math.min(menu.energy(), tier.capacity()), 110, 35, LABEL_COLOUR, false);
		graphics.text(font, "/" + tier.capacity(), 110, 45, LABEL_COLOUR, false);
		graphics.text(font, Component.translatable("container.good-old-times.eu_storage.output", tier.output()), 85, 60, LABEL_COLOUR, false);
	}

	/** A 20 × 20 button showing a redstone dust; its message names the current mode for narration. */
	private static final class ModeButton extends Button {
		private static final ItemStack ICON = new ItemStack(Items.REDSTONE);
		private static final int ICON_OFFSET = 2;

		ModeButton(int x, int y, Component message, OnPress onPress) {
			super(x, y, BUTTON_SIZE, BUTTON_SIZE, message, onPress, DEFAULT_NARRATION);
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor graphics) {
			extractDefaultSprite(graphics);
			graphics.item(ICON, getX() + ICON_OFFSET, getY() + ICON_OFFSET);
		}
	}
}
