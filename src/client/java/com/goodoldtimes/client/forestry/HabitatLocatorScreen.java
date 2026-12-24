package com.goodoldtimes.client.forestry;

import java.util.Optional;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.ForestryApiary;
import com.goodoldtimes.forestry.HabitatLocatorMenu;
import com.goodoldtimes.forestry.apiculture.HabitatRule;
import com.goodoldtimes.forestry.apiculture.HabitatRule.Icon;
import com.mojang.serialization.MapCodec;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.CompassAngleState;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.LodestoneTracker;

/** The habitat locator's screen: an icon for each habitat, bright when the bee read can live there, with its name under the mouse. */
public class HabitatLocatorScreen extends AbstractContainerScreen<HabitatLocatorMenu> {
	static final String KEY = "gui.good-old-times.habitat_locator.";
	private static final Identifier SHEET = GoodOldTimes.id("textures/gui/container/forestry_factory/habitat_locator.png");
	private static final Identifier ICONS = GoodOldTimes.id("textures/gui/container/forestry_factory/habitat_locator_icons.png");
	private static final int TEXTURE_SIZE = 256;
	private static final int WIDTH = 176;
	private static final int HEIGHT = 184;
	/** The texts are centred on the display. */
	private static final int TEXT_X = 8;
	static final int TEXT_WIDTH = 138;
	private static final int ICON_SIDE = 16;
	private static final int TITLE_COLOUR = 0xFFFFFFFF;
	private static final int HELP_COLOUR = 0xFFABABAB;
	private static final int BRIGHT = 0xFFFFFFFF;
	/** A fifth of the brightness. */
	private static final int DARK = 0xFF333333;

	public HabitatLocatorScreen(HabitatLocatorMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, SHEET, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		centred(graphics, "title", 16, TITLE_COLOUR);
		centred(graphics, "help", 76, HELP_COLOUR);
		for (int index = 0; index < HabitatRule.ICONS; index++) {
			Icon icon = HabitatRule.iconAt(index);
			graphics.blit(GuiPipeline.TEXTURED, ICONS, icon.x(), icon.y(), icon.u(), icon.v(), ICON_SIDE, ICON_SIDE, ICON_SIDE, ICON_SIDE,
					TEXTURE_SIZE, TEXTURE_SIZE, menu.lit(index) ? BRIGHT : DARK);
			if (isHovering(icon.x(), icon.y(), ICON_SIDE, ICON_SIDE, graphics.mouseX(), graphics.mouseY())) {
				graphics.setTooltipForNextFrame(font, Component.translatable(KEY + "habitat_" + index), graphics.mouseX(), graphics.mouseY());
			}
		}
	}

	private void centred(GuiGraphicsExtractor graphics, String key, int y, int colour) {
		Component text = Component.translatable(KEY + key);
		graphics.text(font, text, TEXT_X + (TEXT_WIDTH - font.width(text)) / 2, y, colour, false);
	}

	/**
	 * {@code good-old-times:habitat_needle}: where the locator's needle points, from 0 to 1 clockwise, 0 being straight
	 * ahead. It is the game's compass, spinning without a target, given the target of the locator.
	 */
	public static final class Needle implements RangeSelectItemModelProperty {
		public static final MapCodec<Needle> MAP_CODEC = MapCodec.unit(new Needle());

		private final CompassAngleState compass = new CompassAngleState(true, CompassAngleState.CompassTarget.LODESTONE);

		@Override
		public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
			ItemStack pointer = new ItemStack(Items.COMPASS);
			GlobalPos target = stack.get(ForestryApiary.HABITAT_TARGET);
			pointer.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.ofNullable(target), false));
			return compass.get(pointer, level, owner, seed);
		}

		@Override
		public MapCodec<Needle> type() {
			return MAP_CODEC;
		}
	}
}
