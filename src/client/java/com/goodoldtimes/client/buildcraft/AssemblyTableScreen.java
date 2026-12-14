package com.goodoldtimes.client.buildcraft;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.AssemblyTableBlockEntity;
import com.goodoldtimes.buildcraft.AssemblyTableMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * The screen of the assembly table (175 × 207), as the 3.1.5 one: the table's twelve slots on the
 * left, the completion bar in the middle and, on the right, two columns of four outputs the
 * table's contents allow. Each output is its result's icon; a planned output sits on one frame,
 * the output being assembled on another. A click on an output plans it, or cancels it when
 * planned: a menu button whose id is the output's index in the table's potential outputs.
 * <p>
 * The outputs, the plan and the current recipe come from the table the menu found at the opening
 * position ({@link AssemblyTableMenu#table()}), as its update tag left them; the completion comes
 * from the menu's data slot. The panel is the original {@code gui/container/assembly_table.png}:
 * every place below is the original's.
 */
public class AssemblyTableScreen extends AbstractContainerScreen<AssemblyTableMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/assembly_table.png");
	private static final int TEXTURE_SIZE = 256;
	static final int WIDTH = 175;
	static final int HEIGHT = 207;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	static final int TITLE_X = 60;
	static final int TITLE_Y = 15;
	/** Right margin a title keeps when a long translation pulls it left of {@link #TITLE_X}. */
	static final int TITLE_MARGIN = 8;
	static final int INVENTORY_LABEL_X = 8;
	static final int INVENTORY_LABEL_Y = HEIGHT - 97;
	/** The outputs: two columns of four, the first column filled top to bottom before the second. */
	static final int OUTPUT_X = 134;
	static final int OUTPUT_Y = 36;
	static final int OUTPUT_PITCH = 18;
	static final int OUTPUT_ROWS = 4;
	static final int OUTPUT_COUNT = 8;
	/** Side of an output's icon; the click area takes one pixel more each way, as the original's. */
	static final int ICON = 16;
	/** The two frames in the panel's texture: under the output being assembled, under a planned one. */
	static final int CURRENT_FRAME_U = 196;
	static final int PLANNED_FRAME_U = 177;
	static final int FRAME_V = 1;
	/** The completion bar: fills upward from the bottom of a 70-pixel column. */
	static final int BAR_X = 95;
	static final int BAR_Y = 36;
	static final int BAR_HEIGHT = 70;
	static final int BAR_WIDTH = 4;
	static final int BAR_U = 176;
	static final int BAR_V = 18;

	public AssemblyTableScreen(AssemblyTableMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	/** Panel x of the output at {@code index}. */
	static int outputX(int index) {
		return OUTPUT_X + OUTPUT_PITCH * (index / OUTPUT_ROWS);
	}

	/** Panel y of the output at {@code index}. */
	static int outputY(int index) {
		return OUTPUT_Y + OUTPUT_PITCH * (index % OUTPUT_ROWS);
	}

	/** Pixels of the completion bar for a completion of 0 to {@link AssemblyTableMenu#COMPLETION_MAX}. */
	static int barHeight(int completion) {
		return (int) ((float) completion * BAR_HEIGHT / AssemblyTableMenu.COMPLETION_MAX);
	}

	/** The outputs shown, at most {@link #OUTPUT_COUNT}; none while the table is not loaded. */
	private List<AssemblyTableBlockEntity.Potential> shown() {
		AssemblyTableBlockEntity table = menu.table();
		if (table == null) {
			return List.of();
		}
		List<AssemblyTableBlockEntity.Potential> potentials = table.potentialOutputs();
		return potentials.subList(0, Math.min(OUTPUT_COUNT, potentials.size()));
	}

	/** Index of the shown output under the panel point, or -1. */
	private int outputAt(double panelX, double panelY, int shown) {
		for (int index = 0; index < shown; index++) {
			int x = outputX(index);
			int y = outputY(index);
			if (panelX >= x && panelX <= x + ICON && panelY >= y && panelY <= y + ICON) {
				return index;
			}
		}
		return -1;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
		AssemblyTableBlockEntity table = menu.table();
		List<AssemblyTableBlockEntity.Potential> shown = shown();
		for (int index = 0; index < shown.size(); index++) {
			AssemblyTableBlockEntity.Potential potential = shown.get(index);
			int x = leftPos + outputX(index);
			int y = topPos + outputY(index);
			if (table != null && potential.recipe().equals(table.currentRecipe())) {
				graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, x, y, CURRENT_FRAME_U, FRAME_V, ICON, ICON, TEXTURE_SIZE, TEXTURE_SIZE);
			} else if (table != null && table.isPlanned(potential.recipe())) {
				graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, x, y, PLANNED_FRAME_U, FRAME_V, ICON, ICON, TEXTURE_SIZE, TEXTURE_SIZE);
			}
		}
		int bar = barHeight(menu.completion());
		if (bar > 0) {
			graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos + BAR_X, topPos + BAR_Y + BAR_HEIGHT - bar, BAR_U, BAR_V, BAR_WIDTH, bar,
					TEXTURE_SIZE, TEXTURE_SIZE);
		}
		for (int index = 0; index < shown.size(); index++) {
			ItemStack result = shown.get(index).result();
			int x = leftPos + outputX(index);
			int y = topPos + outputY(index);
			graphics.item(result, x, y);
			graphics.itemDecorations(font, result, x, y);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		int titleX = Math.min(TITLE_X, imageWidth - TITLE_MARGIN - font.width(title));
		graphics.text(font, title, titleX, TITLE_Y, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, INVENTORY_LABEL_X, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
	}

	/** The name of the output under the mouse, as the original showed it. */
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		List<AssemblyTableBlockEntity.Potential> shown = shown();
		int index = outputAt(graphics.mouseX() - leftPos, graphics.mouseY() - topPos, shown.size());
		if (index >= 0) {
			graphics.setTooltipForNextFrame(font, shown.get(index).result().getHoverName(), graphics.mouseX(), graphics.mouseY());
		}
	}

	/** A click on an output plans it or cancels it; any other click is the container's. */
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int index = outputAt(event.x() - leftPos, event.y() - topPos, shown().size());
		if (index >= 0 && minecraft != null && minecraft.gameMode != null) {
			minecraft.gameMode.handleInventoryButtonClick(menu.containerId, index);
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}
}
