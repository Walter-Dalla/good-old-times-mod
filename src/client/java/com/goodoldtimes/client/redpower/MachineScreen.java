package com.goodoldtimes.client.redpower;

import com.goodoldtimes.redpower.MachineMenu;
import com.goodoldtimes.redpower.MachinePayloads;
import com.goodoldtimes.redpower.MachineWork.Button;
import com.goodoldtimes.redpower.MachineWork.Mark;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The screen of every item machine, drawn from the layout of its menu over the original sheet. */
public class MachineScreen extends AbstractContainerScreen<MachineMenu> {
	private static final int TEXTURE_SIZE = 256;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF404040;
	private static final int TITLE_Y = 6;
	/** What a title too long for its place keeps free at the right. */
	private static final int TITLE_MARGIN = 8;
	/** How far above the player's slots their label is. */
	private static final int INVENTORY_LABEL_UP = 12;
	/** The side of the square that shows a colour, in the middle of its button. */
	private static final int SWATCH = 4;
	private static final int OPAQUE = 0xFF000000;
	/** The sixteen paints as the original's screens show them, in the order of the dyes. */
	private static final int[] PAINTS = {
			0xFFFFFF, 0xFF8000, 0xFF00FF, 0x6C80FF, 0xFFFF00, 0x00FF00, 0xFF6480, 0x535353,
			0x939393, 0x00FFFF, 0x8000FF, 0x0000FF, 0x4F2700, 0x008000, 0xFF0000, 0x1F1F1F
	};

	public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, menu.layout().width(), menu.layout().height());
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		draw(graphics, menu.layout().texture(), 0, 0, 0, 0, imageWidth, imageHeight);
		for (Mark mark : menu.layout().marks()) {
			if (menu.state(mark.id()) == mark.state()) {
				draw(graphics, mark.texture(), mark.x(), mark.y(), mark.u(), mark.v(), mark.width(), mark.height());
			}
		}
		for (Button button : menu.layout().buttons()) {
			if (button.states() == Button.COLOURS) {
				drawColour(graphics, button, menu.state(button.id()));
			} else if (button.u() >= 0) {
				draw(graphics, menu.layout().texture(), button.x(), button.y(), button.u(), button.v() + button.height() * menu.state(button.id()),
						button.width(), button.height());
			}
		}
	}

	private void drawColour(GuiGraphicsExtractor graphics, Button button, int colour) {
		int x = button.x() + (button.width() - SWATCH) / 2;
		int y = button.y() + (button.height() - SWATCH) / 2;
		if (colour == 0) {
			draw(graphics, menu.layout().texture(), x, y, button.u(), button.v(), SWATCH, SWATCH);
		} else {
			graphics.fill(leftPos + x, topPos + y, leftPos + x + SWATCH, topPos + y + SWATCH, OPAQUE | PAINTS[colour - 1]);
		}
	}

	private void draw(GuiGraphicsExtractor graphics, Identifier sheet, int x, int y, int u, int v, int width, int height) {
		graphics.blit(GuiPipeline.TEXTURED, sheet.withPath(path -> "textures/gui/container/" + path + ".png"), leftPos + x, topPos + y, u, v,
				width, height, TEXTURE_SIZE, TEXTURE_SIZE);
	}

	/** A title longer than the original's begins further to the left. */
	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		int titleX = Math.min(menu.layout().titleX(), imageWidth - TITLE_MARGIN - font.width(title));
		graphics.text(font, title, titleX, TITLE_Y, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, menu.layout().playerX(), menu.layout().playerY() - INVENTORY_LABEL_UP, LABEL_COLOUR, false);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		Button button = buttonAt(graphics.mouseX(), graphics.mouseY());
		if (button != null) {
			graphics.setTooltipForNextFrame(font, Component.translatable(button.key()), graphics.mouseX(), graphics.mouseY());
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		Button button = buttonAt(event.x(), event.y());
		if (button == null) {
			return super.mouseClicked(event, doubleClick);
		}
		ClientPlayNetworking.send(new MachinePayloads.Press(menu.containerId, button.id(), event.button() != 0));
		return true;
	}

	private @Nullable Button buttonAt(double x, double y) {
		return menu.layout().buttons().stream()
				.filter(button -> button.covers(x - leftPos, y - topPos) && menu.takesClick(button)).findFirst().orElse(null);
	}
}
