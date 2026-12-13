package com.goodoldtimes.client.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.CropnalyzerMenu;
import com.goodoldtimes.ic2.crop.CropCard;
import com.goodoldtimes.ic2.crop.ScanRule;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The cropnalyzer's screen (176 × 166): the three slots at the top, the title beside them, and on
 * the dark display what the scanned bag of the output shows at its level ({@link ScanRule#lines}):
 * on the left the name, tier, discoverer and attributes in white; on the right growth (green),
 * gain (gold) and resistance (cyan), each label above its value.
 * <p>
 * The display is drawn by {@code tools/textures/ic2_crops.py} ({@code CROPNALYZER_DISPLAY}); the
 * slots are {@link CropnalyzerMenu}'s. Change both together.
 */
public class CropnalyzerScreen extends AbstractContainerScreen<CropnalyzerMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/cropnalyzer.png");
	private static final int TEXTURE_SIZE = 256;
	private static final int WIDTH = 176;
	private static final int HEIGHT = 166;
	private static final int TITLE_X = 74;
	private static final int TITLE_Y = 11;
	private static final int TITLE_COLOUR = 0xFF000000;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int GROWTH_COLOUR = 0xFFADFF2F;
	private static final int GAIN_COLOUR = 0xFFEEC900;
	private static final int RESISTANCE_COLOUR = 0xFF00CED1;
	private static final int LEFT_X = 8;
	private static final int RIGHT_X = 118;
	private static final String KEY = "container.good-old-times.cropnalyzer.";

	public CropnalyzerScreen(CropnalyzerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, TITLE_X, TITLE_Y, TITLE_COLOUR, false);
		CropCard.Seed seed = menu.shown();
		if (seed == null) {
			return;
		}
		for (ScanRule.Line line : ScanRule.lines(seed)) {
			String value = line.value();
			switch (line.field()) {
				case UNKNOWN -> text(graphics, Component.translatable(KEY + "unknown"), LEFT_X, 37, WHITE);
				case NAME -> text(graphics, Component.literal(value), LEFT_X, 37, WHITE);
				case TIER -> text(graphics, Component.translatable(KEY + "tier", value), LEFT_X, 50, WHITE);
				case DISCOVERER -> {
					text(graphics, Component.translatable(KEY + "discovered_by"), LEFT_X, 73, WHITE);
					text(graphics, Component.literal(value), LEFT_X, 86, WHITE);
				}
				case ATTRIBUTES_1 -> text(graphics, Component.literal(value), LEFT_X, 109, WHITE);
				case ATTRIBUTES_2 -> text(graphics, Component.literal(value), LEFT_X, 122, WHITE);
				case GROWTH -> labelled(graphics, "growth", value, 37, GROWTH_COLOUR);
				case GAIN -> labelled(graphics, "gain", value, 73, GAIN_COLOUR);
				case RESISTANCE -> labelled(graphics, "resistance", value, 109, RESISTANCE_COLOUR);
			}
		}
	}

	private void labelled(GuiGraphicsExtractor graphics, String label, String value, int y, int colour) {
		text(graphics, Component.translatable(KEY + label), RIGHT_X, y, colour);
		text(graphics, Component.literal(value), RIGHT_X, y + 13, colour);
	}

	private void text(GuiGraphicsExtractor graphics, Component text, int x, int y, int colour) {
		graphics.text(font, text, x, y, colour, false);
	}
}
