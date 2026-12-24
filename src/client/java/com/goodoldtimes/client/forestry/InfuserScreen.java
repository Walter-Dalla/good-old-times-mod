package com.goodoldtimes.client.forestry;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.InfuserMenu;
import com.goodoldtimes.forestry.storage.InfuserRule;
import com.goodoldtimes.forestry.storage.InfuserRule.Curative;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The screen of the infuser: beside each ingredient slot, what the item in it does. No title, as in the original. */
public final class InfuserScreen extends AbstractContainerScreen<InfuserMenu> {
	private static final int WIDTH = 176;
	private static final int HEIGHT = 185;
	private static final int TEXT_X = 32;
	/** From the top of an ingredient slot to its line of text. */
	private static final int TEXT_DOWN = 4;
	private static final int WHITE = 0xFFFFFFFF;
	private static final String LANG = "infuser.good-old-times.";
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/forestry_factory/infuser.png");

	public InfuserScreen(InfuserMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight,
				PeatEngineScreen.TEXTURE_SIZE, PeatEngineScreen.TEXTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		for (int slot = InfuserRule.FIRST_INGREDIENT; slot < InfuserRule.SLOTS; slot++) {
			int y = InfuserMenu.INGREDIENT_Y + TEXT_DOWN + (slot - InfuserRule.FIRST_INGREDIENT) * InfuserMenu.INGREDIENT_STEP;
			graphics.text(font, description(Curative.of(menu.item(slot))), TEXT_X, y, WHITE, false);
		}
	}

	private static Component description(Curative curative) {
		return Component.translatable(LANG + switch (curative) {
			case null -> "nothing";
			case STRONG -> "strong";
			case WEAK -> "weak";
		});
	}
}
