package com.goodoldtimes.client.buildcraft;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.ArchitectBlockEntity;
import com.goodoldtimes.buildcraft.ArchitectMenu;
import com.goodoldtimes.buildcraft.BuildCraftBlueprints;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of the architect table (175 × 225), as the 3.1.5 one: the blank and the written slot,
 * the computing arrow between them, the name field under them and the player's inventory. The
 * panel is the original {@code gui/container/architect_table.png}; every place below is the
 * original's.
 * <p>
 * The name field starts with the table's name ({@link ArchitectMenu#table()}), takes letters,
 * digits and spaces, and refuses a character once the text would be wider than
 * {@link #NAME_WIDTH} pixels; each change sends the whole text to the server
 * ({@link BuildCraftBlueprints.BlueprintNamePayload}). A click on the field starts typing; Enter
 * or a click elsewhere ends it.
 */
public class ArchitectScreen extends AbstractContainerScreen<ArchitectMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/architect_table.png");
	private static final int TEXTURE_SIZE = 256;
	static final int WIDTH = 175;
	static final int HEIGHT = 225;
	/** Dark grey of the labels and the name, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	static final int TITLE_X = 8;
	static final int TITLE_Y = 6;
	static final int INVENTORY_LABEL_X = 8;
	static final int INVENTORY_LABEL_Y = HEIGHT - 152;
	/** The name: its text starts here, and grows at most this many pixels wide. */
	static final int NAME_X = 51;
	static final int NAME_Y = 62;
	static final int NAME_WIDTH = 88;
	/** Room right of the widest name for the cursor. */
	static final int CURSOR_ROOM = 6;
	/** Height of one line of text. */
	static final int NAME_HEIGHT = 8;
	/** The computing arrow: fills left to right, one pixel at rest. */
	static final int ARROW_X = 79;
	static final int ARROW_Y = 34;
	static final int ARROW_U = 176;
	static final int ARROW_V = 14;
	static final int ARROW_WIDTH = 24;
	static final int ARROW_HEIGHT = 16;

	private EditBox name;

	public ArchitectScreen(ArchitectMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	/** Width of the computing arrow for {@code ticks} computed: the original's scale, plus one pixel. */
	static int arrowWidth(int ticks) {
		return ticks * ARROW_WIDTH / ArchitectBlockEntity.COMPUTING_TICKS + 1;
	}

	/** The characters the original let the player type in a name. */
	static boolean typable(int codepoint) {
		return Character.isLetterOrDigit(codepoint) || codepoint == ' ';
	}

	@Override
	protected void init() {
		super.init();
		String current = name == null ? null : name.getValue();
		name = new NameField(font, leftPos + NAME_X, topPos + NAME_Y, NAME_WIDTH + CURSOR_ROOM, NAME_HEIGHT, Component.empty());
		name.setBordered(false);
		name.setTextShadow(false);
		name.setTextColor(LABEL_COLOUR);
		name.setMaxWidth(NAME_WIDTH);
		ArchitectBlockEntity table = menu.table();
		if (current != null) {
			name.setValue(current);
		} else if (table != null) {
			name.setValue(table.name());
		}
		name.setResponder(ArchitectScreen::send);
		addRenderableWidget(name);
	}

	private static void send(String text) {
		if (ClientPlayNetworking.canSend(BuildCraftBlueprints.BlueprintNamePayload.TYPE)) {
			ClientPlayNetworking.send(new BuildCraftBlueprints.BlueprintNamePayload(text));
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos + ARROW_X, topPos + ARROW_Y, ARROW_U, ARROW_V, arrowWidth(menu.progress()),
				ARROW_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, TITLE_X, TITLE_Y, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, INVENTORY_LABEL_X, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
	}

	/** While typing, keys go to the name (Enter ends it); Escape still closes the screen. */
	@Override
	public boolean keyPressed(KeyEvent event) {
		if (name.isFocused() && !event.isEscape()) {
			if (event.isConfirmation()) {
				name.setFocused(false);
				setFocused(null);
				return true;
			}
			return name.keyPressed(event) || name.canConsumeInput() || super.keyPressed(event);
		}
		return super.keyPressed(event);
	}

	/** The name field: only the characters the original accepted. */
	private static final class NameField extends EditBox {
		NameField(Font font, int x, int y, int width, int height, Component message) {
			super(font, x, y, width, height, message);
		}

		@Override
		public boolean charTyped(CharacterEvent event) {
			return typable(event.codepoint()) && super.charTyped(event);
		}
	}
}
