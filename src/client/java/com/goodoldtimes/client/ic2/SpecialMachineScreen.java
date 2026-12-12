package com.goodoldtimes.client.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.InductionFurnaceBlockEntity;
import com.goodoldtimes.ic2.SpecialMachineMenu;
import com.goodoldtimes.ic2.machine.InductionRule;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of a machine outside the common cycle (176 × 166), one background per machine,
 * {@code textures/gui/container/<id>.png}:
 * <ul>
 * <li>induction furnace: the charge gauge of {@link ElectricMachineScreen} (energy ÷ storage), its
 * arrow (progress ÷ one operation) and the heat as a percentage of the maximum, on the left.</li>
 * </ul>
 * Gauge, arrow and text positions are drawn by {@code tools/textures/ic2_machines.py}; the slots
 * are {@link SpecialMachineMenu}'s. Change both together.
 */
public class SpecialMachineScreen extends AbstractContainerScreen<SpecialMachineMenu> {
	private static final int TEXTURE_SIZE = 256;
	private static final int WIDTH = 176;
	private static final int HEIGHT = 166;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	private static final int INVENTORY_LABEL_Y = 72;
	/** The heat label of the induction furnace and its value under it. */
	static final int HEAT_X = 10;
	static final int HEAT_Y = 36;
	static final int LINE = 8;

	private final Identifier background;

	public SpecialMachineScreen(SpecialMachineMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
		this.background = GoodOldTimes.id("textures/gui/container/" + menu.kind().id() + ".png");
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, background, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
		switch (menu.kind()) {
			case INDUCTION_FURNACE -> {
				gauge(graphics, level(menu.value(InductionFurnaceBlockEntity.VALUE_ENERGY), InductionRule.STORAGE));
				arrow(graphics, level(menu.value(InductionFurnaceBlockEntity.VALUE_PROGRESS), InductionRule.PROGRESS));
			}
		}
	}

	/** {@code value} ÷ {@code full}, 0 to 1. */
	private static float level(int value, int full) {
		return full <= 0 ? 0.0F : Math.clamp((float) value / full, 0.0F, 1.0F);
	}

	/** The charge gauge of the electric machines, filled from the bottom to {@code level}. */
	private void gauge(GuiGraphicsExtractor graphics, float level) {
		int size = ElectricMachineScreen.CHARGE_SIZE;
		int charge = ElectricMachineScreen.scaled(level, size);
		if (charge > 0) {
			graphics.blit(GuiPipeline.TEXTURED, background, leftPos + ElectricMachineScreen.CHARGE_X,
					topPos + ElectricMachineScreen.CHARGE_Y + size - charge, ElectricMachineScreen.CHARGE_U,
					ElectricMachineScreen.CHARGE_V + size - charge, size, charge, TEXTURE_SIZE, TEXTURE_SIZE);
		}
	}

	/** The arrow of the electric machines, filled from the left to {@code level}. */
	private void arrow(GuiGraphicsExtractor graphics, float level) {
		int progress = ElectricMachineScreen.scaled(level, ElectricMachineScreen.ARROW_WIDTH);
		if (progress > 0) {
			graphics.blit(GuiPipeline.TEXTURED, background, leftPos + ElectricMachineScreen.ARROW_X, topPos + ElectricMachineScreen.ARROW_Y,
					ElectricMachineScreen.ARROW_U, ElectricMachineScreen.ARROW_V, progress, ElectricMachineScreen.ARROW_HEIGHT,
					TEXTURE_SIZE, TEXTURE_SIZE);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, (imageWidth - font.width(title)) / 2, 6, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, 8, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
		switch (menu.kind()) {
			case INDUCTION_FURNACE -> {
				int heat = menu.value(InductionFurnaceBlockEntity.VALUE_HEAT) * 100 / InductionRule.MAX_HEAT;
				graphics.text(font, Component.translatable("container.good-old-times.induction_furnace.heat"), HEAT_X, HEAT_Y,
						LABEL_COLOUR, false);
				graphics.text(font, Component.translatable("container.good-old-times.percent", heat), HEAT_X, HEAT_Y + LINE,
						LABEL_COLOUR, false);
			}
		}
	}
}
