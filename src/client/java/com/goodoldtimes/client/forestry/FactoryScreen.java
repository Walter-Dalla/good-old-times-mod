package com.goodoldtimes.client.forestry;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.forestry.FactoryScreenGeometry.Gauge;
import com.goodoldtimes.client.forestry.FactoryScreenGeometry.Part;
import com.goodoldtimes.forestry.FactoryMenu;
import com.goodoldtimes.forestry.ForestryError;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * What the screens of the Forestry processing machines share (176 x 166): the sheet
 * {@code gui/container/forestry_factory/<machine>}, the title as the only text, the tank gauges
 * and the error icon. A subclass draws its parts in {@link #extractBackground}, after the sheet;
 * every place and size comes from {@link FactoryScreenGeometry}.
 */
abstract class FactoryScreen<M extends FactoryMenu> extends AbstractContainerScreen<M> {
	private static final String SHEETS = "textures/gui/container/forestry_factory/";
	private static final Identifier ERRORS = GoodOldTimes.id(SHEETS + "errors.png");
	/** The game's water sprite is grey and tinted by the biome: the default water colour. */
	private static final int WATER_TINT = 0xFF3F76E4;
	private static final int NO_TINT = -1;

	private final Identifier sheet;

	/** @param machine the registry path of the machine, the name of its sheet */
	FactoryScreen(M menu, Inventory inventory, Component title, String machine) {
		super(menu, inventory, title, PeatEngineScreen.WIDTH, PeatEngineScreen.HEIGHT);
		sheet = GoodOldTimes.id(SHEETS + machine + ".png");
	}

	/** The x of the title on the panel; in the middle unless the machine places it. */
	protected int titleX() {
		return FactoryScreenGeometry.centredTitleX(font.width(title));
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, sheet, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight,
				PeatEngineScreen.TEXTURE_SIZE, PeatEngineScreen.TEXTURE_SIZE);
	}

	/** Draws a part of the machine's sheet, if there is anything of it to draw. */
	protected final void blit(GuiGraphicsExtractor graphics, Part part) {
		blit(graphics, sheet, part);
	}

	private void blit(GuiGraphicsExtractor graphics, Identifier texture, Part part) {
		if (!part.isEmpty()) {
			graphics.blit(GuiPipeline.TEXTURED, texture, leftPos + part.x(), topPos + part.y(), part.u(), part.v(),
					part.width(), part.height(), PeatEngineScreen.TEXTURE_SIZE, PeatEngineScreen.TEXTURE_SIZE);
		}
	}

	/**
	 * The gauge of a tank that holds something: the still sprite of its liquid from the bottom up,
	 * the scale over it and, under the mouse, the liquid's name with the units and the capacity.
	 */
	protected final void gauge(GuiGraphicsExtractor graphics, Gauge origin, int amount, int capacity, @Nullable Fluid fluid) {
		if (fluid == null || amount <= 0) {
			return;
		}
		TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getFluidStateModelSet()
				.get(fluid.defaultFluidState()).stillMaterial().sprite();
		int tint = fluid == Fluids.WATER ? WATER_TINT : NO_TINT;
		for (Part tile : FactoryScreenGeometry.gaugeTiles(origin, amount, capacity)) {
			int x = leftPos + tile.x();
			int y = topPos + tile.y();
			// The scissor leaves the top rows of the sprite in a short tile.
			graphics.enableScissor(x, y, x + tile.width(), y + tile.height());
			graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, FactoryScreenGeometry.TILE, FactoryScreenGeometry.TILE, tint);
			graphics.disableScissor();
		}
		blit(graphics, FactoryScreenGeometry.gaugeScale(origin, amount, capacity));
		tooltip(graphics, origin.x(), origin.y(), FactoryScreenGeometry.GAUGE_WIDTH, FactoryScreenGeometry.GAUGE_HEIGHT,
				Component.empty().append(FluidVariantAttributes.getName(FluidVariant.of(fluid))).append(": " + amount + " / " + capacity));
	}

	/** The icon of why the machine does nothing, with its text under the mouse; nothing while all is well. */
	protected final void errorIcon(GuiGraphicsExtractor graphics, ForestryError error) {
		String text = error.langKey();
		if (text == null) {
			return;
		}
		Part icon = FactoryScreenGeometry.errorIcon(error.icon());
		blit(graphics, ERRORS, icon);
		tooltip(graphics, icon.x(), icon.y(), icon.width(), icon.height(), Component.translatable(text));
	}

	/** Shows {@code text} while the mouse is over the given place of the panel. */
	private void tooltip(GuiGraphicsExtractor graphics, int x, int y, int width, int height, Component text) {
		if (isHovering(x, y, width, height, graphics.mouseX(), graphics.mouseY())) {
			graphics.setTooltipForNextFrame(font, text, graphics.mouseX(), graphics.mouseY());
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, titleX(), FactoryScreenGeometry.TITLE_Y, PeatEngineScreen.LABEL_COLOUR, false);
	}
}
