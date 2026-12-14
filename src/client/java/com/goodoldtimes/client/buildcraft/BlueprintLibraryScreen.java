package com.goodoldtimes.client.buildcraft;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BlueprintLibraryBlockEntity;
import com.goodoldtimes.buildcraft.BlueprintLibraryMenu;
import com.goodoldtimes.buildcraft.BuildCraftBlueprints;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * The screen of the blueprint library (176 × 225), as the 3.1.5 one: a page of up to twelve names
 * of the player's templates and blueprints, the selected one on a light band, the previous and
 * next page buttons, the delete and lock buttons, the four slots with the two progress arrows, and
 * the player's inventory. The panel is the original {@code gui/container/blueprint_library_rw.png},
 * the only one the original screen draws; every place below is the original's.
 * <p>
 * The page is the last one the server sent ({@link BlueprintLibraryMenu#page()}). A click on a
 * name selects it and the buttons page, delete and lock: each is a menu button
 * ({@link BlueprintLibraryMenu#BUTTON_SELECT_FIRST} + row, {@link BlueprintLibraryMenu#BUTTON_PREVIOUS},
 * {@link BlueprintLibraryMenu#BUTTON_NEXT}, {@link BlueprintLibraryMenu#BUTTON_DELETE},
 * {@link BlueprintLibraryMenu#BUTTON_LOCK}); the server answers with a new page. Under the mouse a
 * name shows whether it is a template or a blueprint, by the item's name.
 */
public class BlueprintLibraryScreen extends AbstractContainerScreen<BlueprintLibraryMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/blueprint_library_rw.png");
	private static final int TEXTURE_SIZE = 256;
	static final int WIDTH = 176;
	static final int HEIGHT = 225;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	/** White at half opacity, the band under the selected name. */
	private static final int SELECTED_COLOUR = 0x80FFFFFF;
	static final int TITLE_X = 6;
	static final int TITLE_Y = 6;
	/** The list: rows of {@link #ROW_HEIGHT} from {@link #LIST_Y}; names cut to {@link #NAME_WIDTH} pixels. */
	static final int LIST_X = 8;
	static final int LIST_Y = 24;
	static final int ROW_HEIGHT = 9;
	static final int NAME_X = 9;
	static final int NAME_Y = 25;
	static final int NAME_WIDTH = 88;
	/** Right edge of the click area of a name, as the original's. */
	static final int LIST_CLICK_RIGHT = 88;
	/** The buttons. */
	static final int PAGE_BUTTON_Y = 23;
	static final int PREVIOUS_X = 100;
	static final int NEXT_X = 122;
	static final int PAGE_BUTTON_SIZE = 20;
	static final int ACTION_BUTTON_Y = 114;
	static final int DELETE_X = 100;
	static final int DELETE_WIDTH = 25;
	static final int LOCK_X = 127;
	static final int LOCK_WIDTH = 40;
	static final int BUTTON_HEIGHT = 20;
	static final String DELETE_KEY = "container.good-old-times.blueprint_library.delete";
	static final String LOCK_KEY = "container.good-old-times.blueprint_library.lock";
	static final String UNLOCK_KEY = "container.good-old-times.blueprint_library.unlock";
	/** The two arrows, each 22 long: the in arrow grows leftward toward the stored slot, the out arrow rightward. */
	static final int ARROW_LENGTH = 22;
	static final int ARROW_HEIGHT = 16;
	static final int ARROW_X = 128;
	static final int IN_ARROW_Y = 61;
	static final int OUT_ARROW_Y = 78;
	static final int IN_ARROW_U_END = 198;
	static final int IN_ARROW_V = 16;
	static final int OUT_ARROW_U = 176;
	static final int OUT_ARROW_V = 0;

	private Button lock;

	public BlueprintLibraryScreen(BlueprintLibraryMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	/** Length of an arrow for {@code ticks} counted out of {@link BlueprintLibraryBlockEntity#PROGRESS_TICKS}, as the original scaled it. */
	static int arrowLength(int ticks) {
		return (int) (ticks / (double) BlueprintLibraryBlockEntity.PROGRESS_TICKS * ARROW_LENGTH);
	}

	/** The row of the list at {@code (x, y)} in the panel, or -1. */
	static int rowAt(double x, double y, int rows) {
		if (x < LIST_X || x > LIST_CLICK_RIGHT || y < LIST_Y) {
			return -1;
		}
		int row = (int) ((y - LIST_Y) / ROW_HEIGHT);
		return row < Math.min(rows, BlueprintLibraryMenu.PAGE_SIZE) ? row : -1;
	}

	@Override
	protected void init() {
		super.init();
		addRenderableWidget(Button.builder(Component.literal("<"), button -> press(BlueprintLibraryMenu.BUTTON_PREVIOUS))
				.bounds(leftPos + PREVIOUS_X, topPos + PAGE_BUTTON_Y, PAGE_BUTTON_SIZE, PAGE_BUTTON_SIZE).build());
		addRenderableWidget(Button.builder(Component.literal(">"), button -> press(BlueprintLibraryMenu.BUTTON_NEXT))
				.bounds(leftPos + NEXT_X, topPos + PAGE_BUTTON_Y, PAGE_BUTTON_SIZE, PAGE_BUTTON_SIZE).build());
		addRenderableWidget(Button.builder(Component.translatable(DELETE_KEY), button -> press(BlueprintLibraryMenu.BUTTON_DELETE))
				.bounds(leftPos + DELETE_X, topPos + ACTION_BUTTON_Y, DELETE_WIDTH, BUTTON_HEIGHT).build());
		lock = addRenderableWidget(Button.builder(lockMessage(), button -> press(BlueprintLibraryMenu.BUTTON_LOCK))
				.bounds(leftPos + LOCK_X, topPos + ACTION_BUTTON_Y, LOCK_WIDTH, BUTTON_HEIGHT).build());
	}

	private Component lockMessage() {
		return Component.translatable(menu.locked() ? UNLOCK_KEY : LOCK_KEY);
	}

	private void press(int button) {
		if (minecraft != null && minecraft.gameMode != null) {
			minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
		}
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		lock.setMessage(lockMessage());
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
		int in = arrowLength(menu.progressIn());
		if (in > 0) {
			graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos + ARROW_X + ARROW_LENGTH - in, topPos + IN_ARROW_Y, IN_ARROW_U_END - in, IN_ARROW_V,
					in, ARROW_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
		}
		int out = arrowLength(menu.progressOut());
		if (out > 0) {
			graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos + ARROW_X, topPos + OUT_ARROW_Y, OUT_ARROW_U, OUT_ARROW_V, out, ARROW_HEIGHT,
					TEXTURE_SIZE, TEXTURE_SIZE);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, TITLE_X, TITLE_Y, LABEL_COLOUR, false);
		BlueprintLibraryMenu.PagePayload page = menu.page();
		List<BlueprintLibraryMenu.Line> lines = page.lines();
		for (int row = 0; row < lines.size(); row++) {
			BlueprintLibraryMenu.Line line = lines.get(row);
			if (page.selected() != 0 && line.number() == page.selected()) {
				graphics.fill(LIST_X, LIST_Y + ROW_HEIGHT * row, LIST_X + NAME_WIDTH, LIST_Y + ROW_HEIGHT * (row + 1), SELECTED_COLOUR);
			}
			graphics.text(font, font.plainSubstrByWidth(line.name(), NAME_WIDTH), NAME_X, NAME_Y + ROW_HEIGHT * row, LABEL_COLOUR, false);
		}
	}

	/** Under the mouse, a name shows its kind. */
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		List<BlueprintLibraryMenu.Line> lines = menu.page().lines();
		int row = rowAt(graphics.mouseX() - leftPos, graphics.mouseY() - topPos, lines.size());
		if (row >= 0) {
			ItemStack kind = new ItemStack(lines.get(row).template() ? BuildCraftBlueprints.TEMPLATE : BuildCraftBlueprints.BLUEPRINT);
			graphics.setTooltipForNextFrame(font, kind.getHoverName(), graphics.mouseX(), graphics.mouseY());
		}
	}

	/** A click on a name selects it; any other click is the widgets' or the container's. */
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int row = rowAt(event.x() - leftPos, event.y() - topPos, menu.page().lines().size());
		if (row >= 0) {
			press(BlueprintLibraryMenu.BUTTON_SELECT_FIRST + row);
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}
}
