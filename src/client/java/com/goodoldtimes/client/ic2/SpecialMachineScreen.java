package com.goodoldtimes.client.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.CanningMachineBlockEntity;
import com.goodoldtimes.ic2.ElectrolyzerBlockEntity;
import com.goodoldtimes.ic2.InductionFurnaceBlockEntity;
import com.goodoldtimes.ic2.MassFabricatorBlockEntity;
import com.goodoldtimes.ic2.SpecialMachineMenu;
import com.goodoldtimes.ic2.machine.CannerRule;
import com.goodoldtimes.ic2.machine.ElectrolyzerRule;
import com.goodoldtimes.ic2.machine.InductionRule;
import com.goodoldtimes.ic2.machine.MassFabricatorRule;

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
 * <li>canning machine: a charge gauge above the lower slot (energy ÷ 600, the work of 12 points of
 * food value, as in 1.2.5) and a bar that fills with the progress of the food in the slot, or of
 * the whole filling in fuel mode (the machine's ticks value). As in 1.2.5 there is no gauge of the
 * fuel gathered.</li>
 * <li>electrolyzer: the arrow of {@link ElectricMachineScreen} between its slots, filled with the
 * EU held inside ÷ the EU of one cell.</li>
 * <li>mass fabricator: the progress as a percentage of the EU of one UU-matter (at most 100), and
 * the amplifier left while there is some.</li>
 * </ul>
 * The backgrounds are the original's own sheets ({@code tools/tables/sprites/guia.json}), with the
 * empty gauge, arrow and bar in the panel and the full ones beside it.
 */
public class SpecialMachineScreen extends AbstractContainerScreen<SpecialMachineMenu> {
	private static final int TEXTURE_SIZE = 256;
	static final int WIDTH = 176;
	static final int HEIGHT = 166;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	private static final int INVENTORY_LABEL_Y = 72;
	/** The heat label of the induction furnace and its value under it. */
	static final int HEAT_X = 10;
	static final int HEAT_Y = 36;
	static final int LINE = 8;
	/** The mass fabricator's texts: progress, then amplifier, each a label with its value under it. */
	static final int FABRICATOR_TEXT_X = 16;
	static final int FABRICATOR_PROGRESS_Y = 20;
	static final int FABRICATOR_AMPLIFIER_Y = 44;
	/** The amplifier's value sits lower under its label than the progress's, as in 1.2.5. */
	static final int FABRICATOR_AMPLIFIER_LINE = 12;
	/** The canning machine's gauge (the bolt of the sheet) above its lower slot. */
	static final int CANNER_CHARGE_X = 31;
	static final int CANNER_CHARGE_Y = 27;
	/** The canning machine's progress bar, empty in the background and full in the sheet; drawn from the left. */
	static final int CANNER_BAR_X = 74;
	static final int CANNER_BAR_Y = 36;
	static final int CANNER_BAR_U = 176;
	static final int CANNER_BAR_V = 15;
	static final int CANNER_BAR_WIDTH = 34;
	static final int CANNER_BAR_HEIGHT = 13;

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
			case CANNING_MACHINE -> {
				gauge(graphics, CANNER_CHARGE_X, CANNER_CHARGE_Y, level(menu.value(CanningMachineBlockEntity.VALUE_ENERGY), CannerRule.STORAGE));
				int bar = ElectricMachineScreen.scaled(level(menu.value(CanningMachineBlockEntity.VALUE_PROGRESS),
						menu.value(CanningMachineBlockEntity.VALUE_TICKS)), CANNER_BAR_WIDTH);
				if (bar > 0) {
					graphics.blit(GuiPipeline.TEXTURED, background, leftPos + CANNER_BAR_X, topPos + CANNER_BAR_Y, CANNER_BAR_U, CANNER_BAR_V,
							bar, CANNER_BAR_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
				}
			}
			case ELECTROLYZER -> {
				int energy = menu.value(ElectrolyzerBlockEntity.VALUE_ENERGY);
				if (energy > 0) {
					arrow(graphics, level(energy, ElectrolyzerRule.CELL_ENERGY));
				}
			}
		}
	}

	/** {@code value} ÷ {@code full}, 0 to 1. */
	private static float level(int value, int full) {
		return full <= 0 ? 0.0F : Math.clamp((float) value / full, 0.0F, 1.0F);
	}

	/** The charge gauge of the electric machines at their place, filled from the bottom to {@code level}. */
	private void gauge(GuiGraphicsExtractor graphics, float level) {
		gauge(graphics, ElectricMachineScreen.CHARGE_X, ElectricMachineScreen.CHARGE_Y, level);
	}

	/** The charge gauge of the electric machines at ({@code x}, {@code y}), filled from the bottom to {@code level}. */
	private void gauge(GuiGraphicsExtractor graphics, int x, int y, float level) {
		int size = ElectricMachineScreen.CHARGE_SIZE;
		int charge = ElectricMachineScreen.scaled(level, size);
		if (charge > 0) {
			graphics.blit(GuiPipeline.TEXTURED, background, leftPos + x, topPos + y + size - charge, ElectricMachineScreen.CHARGE_U,
					ElectricMachineScreen.CHARGE_V + size - charge, size, charge, TEXTURE_SIZE, TEXTURE_SIZE);
		}
	}

	/** The arrow of the electric machines, filled from the left to {@code level}, one column even at 0, as in 1.2.5. */
	private void arrow(GuiGraphicsExtractor graphics, float level) {
		int columns = ElectricMachineScreen.arrow(ElectricMachineScreen.scaled(level, ElectricMachineScreen.ARROW_WIDTH));
		graphics.blit(GuiPipeline.TEXTURED, background, leftPos + ElectricMachineScreen.ARROW_X, topPos + ElectricMachineScreen.ARROW_Y,
				ElectricMachineScreen.ARROW_U, ElectricMachineScreen.ARROW_V, columns, ElectricMachineScreen.ARROW_HEIGHT,
				TEXTURE_SIZE, TEXTURE_SIZE);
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
			case MASS_FABRICATOR -> {
				long energy = Integer.toUnsignedLong(menu.value(MassFabricatorBlockEntity.VALUE_ENERGY));
				long progress = Math.min(100, energy * 100 / MassFabricatorRule.UU_MATTER_ENERGY);
				graphics.text(font, Component.translatable("container.good-old-times.mass_fabricator.progress"), FABRICATOR_TEXT_X,
						FABRICATOR_PROGRESS_Y, LABEL_COLOUR, false);
				graphics.text(font, Component.translatable("container.good-old-times.percent", progress), FABRICATOR_TEXT_X,
						FABRICATOR_PROGRESS_Y + LINE, LABEL_COLOUR, false);
				int amplifier = menu.value(MassFabricatorBlockEntity.VALUE_AMPLIFIER);
				if (amplifier > 0) {
					graphics.text(font, Component.translatable("container.good-old-times.mass_fabricator.amplifier"), FABRICATOR_TEXT_X,
							FABRICATOR_AMPLIFIER_Y, LABEL_COLOUR, false);
					graphics.text(font, Component.literal(Integer.toString(amplifier)), FABRICATOR_TEXT_X,
							FABRICATOR_AMPLIFIER_Y + FABRICATOR_AMPLIFIER_LINE, LABEL_COLOUR, false);
				}
			}
		}
	}
}
