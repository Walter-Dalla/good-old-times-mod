package com.goodoldtimes.client.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.GeneratorBlockEntity;
import com.goodoldtimes.ic2.GeneratorMenu;
import com.goodoldtimes.ic2.generator.GeneratorKind;
import com.goodoldtimes.ic2.generator.WindMillRule;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of a generator (176 × 166), laid out by its kind: the slots, a 14 × 14 gauge (the
 * flame of the fuel left, the lava or water in the tank, the sun, the wind mill's rotor with its
 * heat over it) and, for the fuel and geothermal generators, the storage bar.
 * <p>
 * Every number here is the same in {@code tools/textures/ic2_generators.py} ({@code GAUGES},
 * {@code BARS}, {@code GAUGE_SPRITE}, {@code HEAT_SPRITE}, {@code BAR_SPRITE}), which draws the
 * empty frames into {@code gui/container/<id>.png} and the filled sprites beside the panel: change
 * both together.
 */
public class GeneratorScreen extends AbstractContainerScreen<GeneratorMenu> {
	private static final int TEXTURE_SIZE = 256;
	private static final int WIDTH = 176;
	private static final int HEIGHT = 166;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	private static final int INVENTORY_LABEL_Y = HEIGHT - 96 + 2;
	/** The gauge is a 14 × 14 square; the filled sprite sits at (176, 0) on the sheet. */
	private static final int GAUGE_SIZE = 14;
	private static final int GAUGE_U = 176;
	private static final int GAUGE_V = 0;
	/** The wind mill's heat, drawn over its rotor; its sprite sits at (190, 0). */
	private static final int HEAT_U = 190;
	private static final int HEAT_V = 0;
	/** The filled storage bar sits at (176, 14), as wide and tall as the frame's inside. */
	private static final int BAR_U = 176;
	private static final int BAR_V = 14;

	/** Where the gauge and the storage bar of a kind sit; the bar is null for the kinds without one. */
	record Layout(int gaugeX, int gaugeY, @Nullable Bar bar) {
	}

	/** The inside of the storage bar's frame: the filled bar is never wider than {@code width}. */
	record Bar(int x, int y, int width, int height) {
	}

	private final Identifier background;
	private final Layout layout;

	public GeneratorScreen(GeneratorMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
		this.background = GoodOldTimes.id("textures/gui/container/" + menu.kind().id() + ".png");
		this.layout = layout(menu.kind());
	}

	static Layout layout(GeneratorKind kind) {
		return switch (kind) {
			case GENERATOR -> new Layout(66, 36, new Bar(94, 35, 24, 17));
			case GEOTHERMAL -> new Layout(66, 36, new Bar(89, 39, 22, 6));
			case WATER_MILL -> new Layout(80, 36, null);
			case SOLAR_PANEL, WIND_MILL -> new Layout(80, 45, null);
		};
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, background, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
		int x = leftPos + layout.gaugeX();
		int y = topPos + layout.gaugeY();
		int gauge = menu.gauge();
		int full = menu.gaugeFull();
		if (menu.kind() == GeneratorKind.SOLAR_PANEL) {
			if (gauge > 0) {
				fromBottom(graphics, x, y, GAUGE_U, GAUGE_V, GAUGE_SIZE);
			}
		} else {
			fromBottom(graphics, x, y, GAUGE_U, GAUGE_V, filled(gauge, full, GAUGE_SIZE));
		}
		if (menu.kind() == GeneratorKind.WIND_MILL) {
			fromBottom(graphics, x, y, HEAT_U, HEAT_V, heat(gauge));
		}
		Bar bar = layout.bar();
		if (bar != null && menu.stored() > 0) {
			int width = filled(menu.stored(), menu.kind().buffer(), bar.width());
			graphics.blit(GuiPipeline.TEXTURED, background, leftPos + bar.x(), topPos + bar.y(), BAR_U, BAR_V, width, bar.height(),
					TEXTURE_SIZE, TEXTURE_SIZE);
		}
	}

	/** The lowest {@code height} rows of the 14 × 14 sprite at (u, v), drawn at the bottom of the gauge at (x, y). */
	private void fromBottom(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int height) {
		if (height > 0) {
			graphics.blit(GuiPipeline.TEXTURED, background, x, y + GAUGE_SIZE - height, u, v + GAUGE_SIZE - height, GAUGE_SIZE, height,
					TEXTURE_SIZE, TEXTURE_SIZE);
		}
	}

	/** {@code size} × value ÷ full, rounded down, from 0 to {@code size}; 0 with no full mark. */
	static int filled(int value, int full, int size) {
		if (value <= 0 || full <= 0) {
			return 0;
		}
		return (int) Math.min(size, (long) value * size / full);
	}

	/** The heat rows: how far the wind value (in hundredths) is above 5 EU per tick, full 5 above it. */
	static int heat(int windHundredths) {
		int safe = (int) Math.round(WindMillRule.SAFE_VALUE * GeneratorBlockEntity.WIND_GAUGE_SCALE);
		return filled(windHundredths - safe, GeneratorBlockEntity.HEAT_SPAN * GeneratorBlockEntity.WIND_GAUGE_SCALE, GAUGE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, (imageWidth - font.width(title)) / 2, 6, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, 8, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
	}
}
