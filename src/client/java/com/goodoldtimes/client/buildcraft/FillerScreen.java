package com.goodoldtimes.client.buildcraft;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.FillerMenu;
import com.goodoldtimes.buildcraft.builders.FillerPattern;
import com.goodoldtimes.buildcraft.builders.FillerRecipes;
import com.goodoldtimes.buildcraft.builders.FillerRule;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * The screen of the filler (175 × 240), as the 3.1.5 one: the pattern grid, an arrow to the icon
 * of the pattern the grid selects, the 27 material slots and the player's inventory. The slots are
 * the menu's; the panel is the original {@code gui/container/filler.png}, every place below the
 * original's.
 * <p>
 * The pattern is read from the grid the menu shows, by the same recipes the filler uses each tick
 * ({@link FillerRecipes}): the menu carries no position, so the screen does not reach the block
 * entity, and the grid is what picks the pattern on the server too.
 */
public class FillerScreen extends AbstractContainerScreen<FillerMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/filler.png");
	private static final int TEXTURE_SIZE = 256;
	static final int WIDTH = 175;
	static final int HEIGHT = 240;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	static final int TITLE_X = 75;
	static final int TITLE_Y = 6;
	/** Right margin a title keeps when a long translation pulls it left of {@link #TITLE_X}. */
	static final int TITLE_MARGIN = 8;
	static final int LABEL_X = 8;
	static final int RESOURCES_LABEL_Y = 74;
	static final int INVENTORY_LABEL_Y = 142;
	static final String RESOURCES_KEY = "container.good-old-times.filler.resources";
	/** The pattern's icon, a whole 16 × 16 texture of its own. */
	static final int ICON_X = 125;
	static final int ICON_Y = 34;
	static final int ICON = 16;
	private static final Map<FillerPattern, Identifier> ICONS = icons();

	private final Component resources = Component.translatable(RESOURCES_KEY);

	public FillerScreen(FillerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	private static Map<FillerPattern, Identifier> icons() {
		Map<FillerPattern, Identifier> icons = new EnumMap<>(FillerPattern.class);
		for (FillerPattern pattern : FillerPattern.values()) {
			icons.put(pattern, GoodOldTimes.id("textures/gui/filler/pattern_" + pattern.name().toLowerCase(Locale.ROOT) + ".png"));
		}
		return icons;
	}

	/** The pattern the grid slots of the menu select, or null. */
	private @Nullable FillerPattern pattern() {
		List<FillerRecipes.Ingredient> grid = new ArrayList<>(FillerRule.FIRST_MATERIAL_SLOT);
		for (int slot = 0; slot < FillerRule.FIRST_MATERIAL_SLOT; slot++) {
			grid.add(ingredient(menu.getSlot(slot).getItem()));
		}
		return FillerRecipes.match(grid).orElse(null);
	}

	/** A grid slot as the recipes see it: brick blocks, glass, empty or anything else. */
	static FillerRecipes.Ingredient ingredient(ItemStack stack) {
		if (stack.isEmpty()) {
			return FillerRecipes.Ingredient.EMPTY;
		}
		if (stack.is(Items.BRICKS)) {
			return FillerRecipes.Ingredient.BRICKS;
		}
		if (stack.is(Items.GLASS)) {
			return FillerRecipes.Ingredient.GLASS;
		}
		return FillerRecipes.Ingredient.OTHER;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
		FillerPattern pattern = pattern();
		if (pattern != null) {
			graphics.blit(GuiPipeline.TEXTURED, ICONS.get(pattern), leftPos + ICON_X, topPos + ICON_Y, 0.0F, 0.0F, ICON, ICON, ICON, ICON);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		int titleX = Math.min(TITLE_X, imageWidth - TITLE_MARGIN - font.width(title));
		graphics.text(font, title, titleX, TITLE_Y, LABEL_COLOUR, false);
		graphics.text(font, resources, LABEL_X, RESOURCES_LABEL_Y, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, LABEL_X, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
	}
}
