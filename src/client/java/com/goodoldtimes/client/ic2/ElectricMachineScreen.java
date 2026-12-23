package com.goodoldtimes.client.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.ElectricMachineMenu;
import com.goodoldtimes.ic2.machine.MachineKind;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of an electric machine of the common cycle (176 × 166): the input, the lower slot,
 * the output, four upgrade slots, a charge gauge between the input and the lower slot that fills
 * from the bottom, and an arrow that fills with the progress.
 * <p>
 * Each machine has the original's own sheet, {@code gui/container/<id>.png}
 * ({@code tools/tables/sprites/guia.json}): the same places on all five, the arrow's picture differs.
 * The machine is the menu's {@link ElectricMachineMenu#kind()}; until it arrives, the electric
 * furnace's sheet, with the plain arrow, stands in.
 */
public class ElectricMachineScreen extends AbstractContainerScreen<ElectricMachineMenu> {
	private static final int TEXTURE_SIZE = 256;
	static final int WIDTH = 176;
	static final int HEIGHT = 166;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	private static final int INVENTORY_LABEL_Y = 72;
	/** The empty gauge in the background, and the full one in the sheet; drawn from the bottom up. */
	static final int CHARGE_X = 56;
	static final int CHARGE_Y = 36;
	static final int CHARGE_U = 176;
	static final int CHARGE_V = 0;
	static final int CHARGE_SIZE = 14;
	/** The empty arrow in the background, and the full one in the sheet; drawn from the left, in 24 steps. */
	static final int ARROW_X = 79;
	static final int ARROW_Y = 34;
	static final int ARROW_U = 176;
	static final int ARROW_V = 14;
	static final int ARROW_WIDTH = 24;
	static final int ARROW_HEIGHT = 16;

	public ElectricMachineScreen(ElectricMachineMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	/** The sheet of a machine; the electric furnace's while the kind is not known. */
	private static Identifier sheet(@Nullable MachineKind kind) {
		return GoodOldTimes.id("textures/gui/container/" + (kind == null ? MachineKind.ELECTRIC_FURNACE : kind).id() + ".png");
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		Identifier background = sheet(menu.kind());
		graphics.blit(GuiPipeline.TEXTURED, background, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
		int charge = scaled(menu.chargeLevel(), CHARGE_SIZE);
		if (charge > 0) {
			graphics.blit(GuiPipeline.TEXTURED, background, leftPos + CHARGE_X, topPos + CHARGE_Y + CHARGE_SIZE - charge,
					CHARGE_U, CHARGE_V + CHARGE_SIZE - charge, CHARGE_SIZE, charge, TEXTURE_SIZE, TEXTURE_SIZE);
		}
		int progress = startedArrow(scaled(menu.progressLevel(), ARROW_WIDTH));
		if (progress > 0) {
			graphics.blit(GuiPipeline.TEXTURED, background, leftPos + ARROW_X, topPos + ARROW_Y, ARROW_U, ARROW_V,
					progress, ARROW_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
		}
	}

	/** {@code level} (0 to 1) of {@code size} pixels, cut to an int, from 0 to {@code size}. */
	static int scaled(float level, int size) {
		return Math.clamp((int) (size * level), 0, size);
	}

	/** Columns of the arrow at a step of its 24: one more than the step, so one even at 0, as in 1.2.5. */
	static int arrow(int step) {
		return Math.clamp(step, 0, ARROW_WIDTH) + 1;
	}

	/** The arrow of these machines and of 1.2.5's: nothing before the first step, then as {@link #arrow}. */
	static int startedArrow(int step) {
		return step <= 0 ? 0 : arrow(step);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, (imageWidth - font.width(title)) / 2, 6, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, 8, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
	}
}
