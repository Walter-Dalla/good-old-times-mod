package com.goodoldtimes.client.buildcraft;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.EngineKind;
import com.goodoldtimes.buildcraft.EngineMenu;
import com.goodoldtimes.buildcraft.energy.CombustionEngineRule;
import com.goodoldtimes.buildcraft.energy.EngineFuel;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of the steam engine and of the combustion engine (176 × 166). Steam: a flame over the
 * fuel slot, filled from the bottom by the burn time left. Combustion: the fuel and the coolant
 * gauges (16 × 58), filled from the bottom with the still sprite of the liquid (lava, oil, fuel or
 * biofuel; water for the coolant) tiled every 16 pixels, the gauge marks over them.
 * <p>
 * Every number here is the same in {@code tools/textures/buildcraft.py} ({@code ENGINE_SCREENS},
 * {@code FLAME}, {@code GAUGES}, {@code MARKS}), which draws {@code gui/container/<id>.png}: the
 * empty frames on the panel and the flame and the marks beside it. Change both together.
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
	/** The liquid sprites are drawn in tiles of this height, from the bottom of the gauge. */
	private static final int TILE = 16;
	/** The marks drawn over a gauge: (176, 0) on the sheet, as large as the gauge. */
	private static final int MARKS_U = 176;
	private static final int MARKS_V = 0;
	/** The game's water sprite is grey and tinted by the biome: the default water colour. */
	private static final int WATER_TINT = 0xFF3F76E4;
	private static final int NO_TINT = -1;
	private static final Identifier LAVA = Identifier.withDefaultNamespace("block/lava_still");
	private static final Identifier WATER = Identifier.withDefaultNamespace("block/water_still");
	private static final Identifier OIL = GoodOldTimes.id("block/oil_still");
	private static final Identifier FUEL = GoodOldTimes.id("block/fuel_still");
	private static final Identifier BIOFUEL = GoodOldTimes.id("block/biofuel_still");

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

	/** The still sprite of the fuel in the tank ({@code EngineMenu.DATA_FUEL_KIND}: ordinal + 1, 0 none). */
	static @Nullable Identifier fuelSprite(int fuelKind) {
		if (fuelKind <= 0 || fuelKind > EngineFuel.values().length) {
			return null;
		}
		return switch (EngineFuel.values()[fuelKind - 1]) {
			case LAVA -> LAVA;
			case OIL -> OIL;
			case FUEL -> FUEL;
			case BIOFUEL -> BIOFUEL;
		};
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, background, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
		if (menu.kind() == EngineKind.COMBUSTION) {
			Identifier fuel = fuelSprite(menu.data(EngineMenu.DATA_FUEL_KIND));
			if (fuel != null) {
				gauge(graphics, FUEL_GAUGE_X, fuel, NO_TINT, menu.data(EngineMenu.DATA_FUEL_QTY));
			}
			gauge(graphics, COOLANT_GAUGE_X, WATER, WATER_TINT, menu.data(EngineMenu.DATA_COOLANT_QTY));
			marks(graphics, FUEL_GAUGE_X);
			marks(graphics, COOLANT_GAUGE_X);
		} else {
			int rows = scaled(menu.data(EngineMenu.DATA_BURN_TIME), menu.data(EngineMenu.DATA_TOTAL_BURN_TIME), FLAME_ROWS);
			if (rows > 0) {
				graphics.blit(GuiPipeline.TEXTURED, background, leftPos + FLAME_X, topPos + FLAME_Y + FLAME_ROWS - rows, FLAME_U,
						FLAME_V + FLAME_ROWS - rows, FLAME_WIDTH, rows + 2, TEXTURE_SIZE, TEXTURE_SIZE);
			}
		}
	}

	/**
	 * The lowest rows of the gauge at {@code gaugeX}, as many as the tank's units scaled to 58, filled
	 * with 16 × 16 tiles of the sprite from the bottom up; the scissor cuts the top tile.
	 */
	private void gauge(GuiGraphicsExtractor graphics, int gaugeX, Identifier spriteId, int tint, int quantity) {
		int rows = scaled(quantity, CombustionEngineRule.TANK, GAUGE_HEIGHT);
		if (rows <= 0) {
			return;
		}
		TextureAtlasSprite sprite = graphics.getSprite(new SpriteId(TextureAtlas.LOCATION_BLOCKS, spriteId));
		int x = leftPos + gaugeX;
		int bottom = topPos + GAUGE_Y + GAUGE_HEIGHT;
		graphics.enableScissor(x, bottom - rows, x + GAUGE_WIDTH, bottom);
		for (int y = bottom - TILE; y + TILE > bottom - rows; y -= TILE) {
			graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, GAUGE_WIDTH, TILE, tint);
		}
		graphics.disableScissor();
	}

	private void marks(GuiGraphicsExtractor graphics, int gaugeX) {
		graphics.blit(GuiPipeline.TEXTURED, background, leftPos + gaugeX, topPos + GAUGE_Y, MARKS_U, MARKS_V, GAUGE_WIDTH, GAUGE_HEIGHT,
				TEXTURE_SIZE, TEXTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, titleX, TITLE_Y, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, 8, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
	}
}
