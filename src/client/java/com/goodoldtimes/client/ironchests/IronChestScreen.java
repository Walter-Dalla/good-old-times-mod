package com.goodoldtimes.client.ironchests;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ironchests.ChestVariant;
import com.goodoldtimes.ironchests.IronChestMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of an Iron Chests chest: the background of its variant, sized
 * {@code screenWidth() × screenHeight()}, with no title and no inventory label (the original
 * drew none). The slots come from the menu; the texture only frames them.
 */
public class IronChestScreen extends AbstractContainerScreen<IronChestMenu> {
	private static final int TEXTURE_SIZE = 256;

	private final Identifier background;

	public IronChestScreen(IronChestMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, menu.variant().screenWidth(), menu.variant().screenHeight());
		this.background = background(menu.variant());
	}

	/** {@code textures/gui/container/<variant>_chest.png}; the crystal chest shares the diamond one. */
	static Identifier background(ChestVariant variant) {
		ChestVariant drawn = variant == ChestVariant.CRYSTAL ? ChestVariant.DIAMOND : variant;
		return GoodOldTimes.id("textures/gui/container/" + drawn.id() + ".png");
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int left = (width - imageWidth) / 2;
		int top = (height - imageHeight) / 2;
		graphics.blit(GuiPipeline.TEXTURED, background, left, top, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
	}
}
