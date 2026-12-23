package com.goodoldtimes.client.core;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.client.core.LiquidGaugeGeometry.Piece;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Draws the liquid gauge of a tank screen, by the rules of {@link LiquidGaugeGeometry}. */
public final class LiquidGauge {
	/** Side of a liquid's sprite on the screen. */
	private static final int TILE = 16;
	/** Corner of the scale on every tank screen's sheet. */
	private static final int SCALE_U = 176;
	private static final int SCALE_V = 0;
	private static final int SHEET_SIZE = 256;
	/** The original water sprite is blue; the game's is grey and tinted by the biome: the default water colour. */
	private static final int WATER_TINT = 0xFF3F76E4;
	private static final int NO_TINT = -1;

	private LiquidGauge() {
	}

	/**
	 * The liquid from the bottom up and the scale over the whole gauge; nothing while the tank fills no
	 * row or has no liquid.
	 *
	 * @param x     left edge of the gauge on the screen
	 * @param y     top edge of the gauge on the screen
	 * @param sheet the screen's 256 x 256 sheet, which holds the scale
	 */
	public static void draw(GuiGraphicsExtractor graphics, int x, int y, int width, int height, @Nullable Fluid fluid, long amount,
			long capacity, Identifier sheet) {
		int filled = LiquidGaugeGeometry.filled(amount, capacity, height);
		if (fluid == null || filled == 0) {
			return;
		}
		TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getFluidStateModelSet()
				.get(fluid.defaultFluidState()).stillMaterial().sprite();
		int tint = fluid == Fluids.WATER ? WATER_TINT : NO_TINT;
		for (Piece piece : LiquidGaugeGeometry.pieces(height, filled, TILE)) {
			int top = y + piece.y();
			// The whole tile is placed so that its row v falls on the piece's top; the scissor cuts the rest.
			graphics.enableScissor(x, top, x + width, top + piece.h());
			graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, top - piece.v(), TILE, TILE, tint);
			graphics.disableScissor();
		}
		graphics.blit(GuiPipeline.TEXTURED, sheet, x, y, SCALE_U, SCALE_V, width, LiquidGaugeGeometry.scaleRows(filled), SHEET_SIZE, SHEET_SIZE);
	}
}
