package com.goodoldtimes.client.buildcraft;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftFluids;
import com.goodoldtimes.buildcraft.EngineKind;
import com.goodoldtimes.buildcraft.EngineMenu;
import com.goodoldtimes.buildcraft.energy.CombustionEngineRule;
import com.goodoldtimes.buildcraft.energy.EngineFuel;
import com.goodoldtimes.client.core.LiquidGauge;
import com.goodoldtimes.forestry.ForestryFluids;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * The screen of the steam engine and of the combustion engine (176 × 166). Steam: a flame over the
 * fuel slot, filled from the bottom by the burn time left. Combustion: the fuel and the coolant
 * gauges (16 × 58), drawn by {@link LiquidGauge}: lava, oil, fuel or biofuel, and water.
 * <p>
 * Every number here is the same in {@code tools/textures/buildcraft.py} ({@code ENGINE_SCREENS},
 * {@code FLAME}, {@code GAUGES}; {@code MARKS} is the scale of {@link LiquidGauge}), which draws
 * {@code gui/container/<id>.png}: the empty frames on the panel and the flame and the marks beside
 * it. Change both together.
 */
public class EngineScreen extends AbstractContainerScreen<EngineMenu> {
	private static final int TEXTURE_SIZE = 256;
	private static final int WIDTH = 176;
	private static final int HEIGHT = 166;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	private static final int TITLE_Y = 6;
	private static final int INVENTORY_LABEL_Y = HEIGHT - 96 + 2;
	/** Steam: the flame, 14 wide, at (80, 24); 12 rows follow the burn time, the last two always drawn. */
	static final int FLAME_X = 80;
	static final int FLAME_Y = 24;
	static final int FLAME_WIDTH = 14;
	static final int FLAME_ROWS = 12;
	/** The flame's sprite on the sheet: (176, 0), 14 × 14. */
	private static final int FLAME_U = 176;
	private static final int FLAME_V = 0;
	/** Combustion: the fuel and the coolant gauges, 16 × 58, their tops at y 19. */
	static final int FUEL_GAUGE_X = 104;
	static final int COOLANT_GAUGE_X = 122;
	static final int GAUGE_Y = 19;
	static final int GAUGE_WIDTH = 16;
	static final int GAUGE_HEIGHT = 58;

	private final Identifier background;
	private final int titleX;

	public EngineScreen(EngineMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
		this.background = GoodOldTimes.id("textures/gui/container/" + menu.kind().id() + ".png");
		this.titleX = menu.kind() == EngineKind.COMBUSTION ? 50 : 60;
	}

	/** {@code size} × value ÷ full, rounded down, from 0 to {@code size}; 0 with no full mark. */
	static int scaled(int value, int full, int size) {
		if (value <= 0 || full <= 0) {
			return 0;
		}
		return (int) Math.min(size, (long) value * size / full);
	}

	/** The fuel in the tank ({@code EngineMenu.DATA_FUEL_KIND}: ordinal + 1, 0 none). */
	private static @Nullable Fluid fuel(int fuelKind) {
		if (fuelKind <= 0 || fuelKind > EngineFuel.values().length) {
			return null;
		}
		return switch (EngineFuel.values()[fuelKind - 1]) {
			case LAVA -> Fluids.LAVA;
			case OIL -> BuildCraftFluids.OIL;
			case FUEL -> BuildCraftFluids.FUEL;
			case BIOFUEL -> ForestryFluids.BIOFUEL;
		};
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, background, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
		if (menu.kind() == EngineKind.COMBUSTION) {
			gauge(graphics, FUEL_GAUGE_X, fuel(menu.data(EngineMenu.DATA_FUEL_KIND)), menu.data(EngineMenu.DATA_FUEL_QTY));
			gauge(graphics, COOLANT_GAUGE_X, Fluids.WATER, menu.data(EngineMenu.DATA_COOLANT_QTY));
		} else {
			int rows = scaled(menu.data(EngineMenu.DATA_BURN_TIME), menu.data(EngineMenu.DATA_TOTAL_BURN_TIME), FLAME_ROWS);
			if (rows > 0) {
				graphics.blit(GuiPipeline.TEXTURED, background, leftPos + FLAME_X, topPos + FLAME_Y + FLAME_ROWS - rows, FLAME_U,
						FLAME_V + FLAME_ROWS - rows, FLAME_WIDTH, rows + 2, TEXTURE_SIZE, TEXTURE_SIZE);
			}
		}
	}

	private void gauge(GuiGraphicsExtractor graphics, int gaugeX, @Nullable Fluid fluid, int quantity) {
		LiquidGauge.draw(graphics, leftPos + gaugeX, topPos + GAUGE_Y, GAUGE_WIDTH, GAUGE_HEIGHT, fluid, quantity, CombustionEngineRule.TANK,
				background);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, titleX, TITLE_Y, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, 8, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
	}
}
