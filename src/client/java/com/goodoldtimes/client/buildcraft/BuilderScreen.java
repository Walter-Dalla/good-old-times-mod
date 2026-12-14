package com.goodoldtimes.client.buildcraft;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BlueprintItem;
import com.goodoldtimes.buildcraft.BuilderBlockEntity;
import com.goodoldtimes.buildcraft.BuilderMenu;
import com.goodoldtimes.buildcraft.builders.Blueprint;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * The screen of the builder (176 × 225), as the 3.1.5 one: the template or blueprint slot, the 27
 * material slots, the player's inventory and, while a blueprint sits in slot 0, a wider panel
 * ({@code builder_blueprint.png}, 256 wide, the slots staying where they are) listing on its right
 * the items the build still needs: four columns of seven, most needed first, each with its count
 * and its name under the mouse. The panels are the original {@code gui/container/builder.png} and
 * {@code builder_blueprint.png}; every place below is the original's.
 * <p>
 * The needed items come from the builder at the menu's position ({@link BuilderMenu#builder()}),
 * as its update tag left them.
 */
public class BuilderScreen extends AbstractContainerScreen<BuilderMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/builder.png");
	private static final Identifier BLUEPRINT_BACKGROUND = GoodOldTimes.id("textures/gui/container/builder_blueprint.png");
	private static final int TEXTURE_SIZE = 256;
	static final int WIDTH = 176;
	static final int HEIGHT = 225;
	/** Width of the panel while a blueprint is in slot 0. */
	static final int BLUEPRINT_WIDTH = 256;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	static final int TITLE_X = 73;
	static final int TITLE_Y = 12;
	/** Right margin a title keeps when a long translation pulls it left of {@link #TITLE_X}. */
	static final int TITLE_MARGIN = 8;
	static final int LABEL_X = 8;
	static final int RESOURCES_LABEL_Y = 60;
	static final int INVENTORY_LABEL_Y = HEIGHT - 97;
	static final int NEEDED_LABEL_X = 185;
	static final int NEEDED_LABEL_Y = 7;
	static final String RESOURCES_KEY = "container.good-old-times.builder.resources";
	static final String NEEDED_KEY = "container.good-old-times.builder.needed";
	/** The needed items: columns of seven, four of them, from this corner. */
	static final int NEEDED_X = 179;
	static final int NEEDED_Y = 18;
	static final int NEEDED_PITCH = 18;
	static final int NEEDED_ROWS = 7;
	static final int NEEDED_COLUMNS = 4;
	static final int NEEDED_SHOWN = NEEDED_ROWS * NEEDED_COLUMNS;
	/** Side of an item; the hover area reaches one pixel further, as the original's. */
	static final int ICON = 16;

	private final Component resources = Component.translatable(RESOURCES_KEY);
	private final Component needed = Component.translatable(NEEDED_KEY);

	public BuilderScreen(BuilderMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	/** Whether slot 0 holds a blueprint (written or blank), the case where the panel widens. */
	private boolean buildingBlueprint() {
		ItemStack stack = menu.getSlot(BuilderBlockEntity.TEMPLATE_SLOT).getItem();
		return stack.getItem() instanceof BlueprintItem item && item.kind() == Blueprint.Kind.BLUEPRINT;
	}

	/** The needed items shown, at most {@link #NEEDED_SHOWN}. */
	private List<ItemStack> shown() {
		BuilderBlockEntity builder = menu.builder();
		if (builder == null || !buildingBlueprint()) {
			return List.of();
		}
		List<ItemStack> items = builder.neededItems();
		return items.size() > NEEDED_SHOWN ? items.subList(0, NEEDED_SHOWN) : items;
	}

	/** Place of the needed item at {@code index}, in the original's order: four to a row, seven rows. */
	static int neededX(int index) {
		return NEEDED_X + index % NEEDED_COLUMNS * NEEDED_PITCH;
	}

	static int neededY(int index) {
		return NEEDED_Y + index / NEEDED_COLUMNS * NEEDED_PITCH;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		boolean blueprint = buildingBlueprint();
		graphics.blit(GuiPipeline.TEXTURED, blueprint ? BLUEPRINT_BACKGROUND : BACKGROUND, leftPos, topPos, 0.0F, 0.0F,
				blueprint ? BLUEPRINT_WIDTH : imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
		List<ItemStack> shown = shown();
		for (int index = 0; index < shown.size(); index++) {
			ItemStack stack = shown.get(index);
			int x = leftPos + neededX(index);
			int y = topPos + neededY(index);
			graphics.item(stack, x, y);
			graphics.itemDecorations(font, stack, x, y);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		int titleX = Math.min(TITLE_X, imageWidth - TITLE_MARGIN - font.width(title));
		graphics.text(font, title, titleX, TITLE_Y, LABEL_COLOUR, false);
		graphics.text(font, resources, LABEL_X, RESOURCES_LABEL_Y, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, LABEL_X, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
		if (buildingBlueprint()) {
			graphics.text(font, needed, NEEDED_LABEL_X, NEEDED_LABEL_Y, LABEL_COLOUR, false);
		}
	}

	/** The name of the needed item under the mouse. */
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		List<ItemStack> shown = shown();
		int x = graphics.mouseX() - leftPos;
		int y = graphics.mouseY() - topPos;
		for (int index = 0; index < shown.size(); index++) {
			int left = neededX(index);
			int top = neededY(index);
			if (x >= left && x <= left + ICON && y >= top && y <= top + ICON) {
				graphics.setTooltipForNextFrame(font, shown.get(index).getHoverName(), graphics.mouseX(), graphics.mouseY());
				return;
			}
		}
	}

	/** The wide panel counts as inside, so a click on the needed list drops nothing. */
	@Override
	protected boolean hasClickedOutside(double mouseX, double mouseY) {
		if (buildingBlueprint() && mouseX >= leftPos && mouseX < leftPos + BLUEPRINT_WIDTH && mouseY >= topPos && mouseY < topPos + imageHeight) {
			return false;
		}
		return super.hasClickedOutside(mouseX, mouseY);
	}
}
