package com.goodoldtimes.client.redpower;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.DisplayMenu;
import com.goodoldtimes.redpower.DisplayPayloads;
import com.goodoldtimes.redpower.control.DisplayRule;
import com.goodoldtimes.redpower.control.MonitorKeys;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of the monitor: 80 by 50 characters of the original's font, drawn at half their size, in green. Every key but
 * Escape goes to the computer as the byte {@link MonitorKeys} gives.
 */
final class DisplayScreen extends AbstractContainerScreen<DisplayMenu> {
	private static final Identifier SHEET = GoodOldTimes.id("textures/gui/redpower/monitor.png");
	private static final int SHEET_WIDTH = 512;
	private static final int SHEET_HEIGHT = 256;
	private static final int WIDTH = 350;
	private static final int HEIGHT = 230;
	/** From the corner of the panel to the first character. */
	private static final int MARGIN = 15;
	private static final int CELL = 4;
	/** On the sheet the font starts to the right of the panel, 16 characters to a row. */
	private static final int GLYPH = 8;
	private static final int GREEN = 0xFF00FF00;
	private static final int BLANK = ' ';
	private static final int INVERTED = 128;
	private static final int STEADY = 1;
	private static final int BLINKING = 2;

	private final MonitorKeys keys = new MonitorKeys();

	DisplayScreen(DisplayMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	/** The game gives no typed character to a screen that does not ask for them. */
	@Override
	protected void init() {
		super.init();
		minecraft.textInputManager().startTextInput(this);
	}

	@Override
	public void removed() {
		minecraft.textInputManager().stopTextInput(this);
		super.removed();
	}

	/** Escape closes the screen; no other key does anything in the game, the one of the inventory included. */
	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.isEscape()) {
			return super.keyPressed(event);
		}
		boolean control = event.hasControlDown() && !event.hasAltDown();
		send(keys.pressed(key(event.key()), event.shortcutKey(), control, event.repeat()));
		return true;
	}

	private static MonitorKeys.Key key(int place) {
		return switch (place) {
			case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> MonitorKeys.Key.ENTER;
			case InputConstants.KEY_BACKSPACE -> MonitorKeys.Key.BACKSPACE;
			case InputConstants.KEY_TAB -> MonitorKeys.Key.TAB;
			case InputConstants.KEY_SPACE -> MonitorKeys.Key.SPACE;
			default -> MonitorKeys.Key.OTHER;
		};
	}

	@Override
	public boolean keyReleased(KeyEvent event) {
		keys.released();
		return true;
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		send(keys.typed(event.codepoint()));
		return true;
	}

	private void send(int key) {
		if (key != MonitorKeys.NOTHING && ClientPlayNetworking.canSend(DisplayPayloads.Key.TYPE)) {
			ClientPlayNetworking.send(new DisplayPayloads.Key(menu.containerId, (byte) key));
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, SHEET, leftPos, topPos, 0.0F, 0.0F, WIDTH, HEIGHT, SHEET_WIDTH, SHEET_HEIGHT);
		for (int row = 0; row < DisplayRule.ROWS; row++) {
			for (int column = 0; column < DisplayRule.COLUMNS; column++) {
				int character = menu.character(column, row);
				if (menu.isCursor(column, row) && isCursorLit()) {
					character ^= INVERTED;
				}
				if (character != BLANK) {
					graphics.blit(GuiPipeline.TEXTURED, SHEET, leftPos + MARGIN + column * CELL, topPos + MARGIN + row * CELL,
							WIDTH + character % 16 * GLYPH, character / 16 * GLYPH, CELL, CELL, GLYPH, GLYPH, SHEET_WIDTH, SHEET_HEIGHT, GREEN);
				}
			}
		}
	}

	/** A blinking cursor is lit four ticks out of eight. */
	private boolean isCursorLit() {
		return switch (menu.cursorMode()) {
			case STEADY -> true;
			case BLINKING -> minecraft.level != null && (minecraft.level.getGameTime() >> 2 & 1) != 0;
			default -> false;
		};
	}

	/** No title and no name of the inventory. */
	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
	}
}
