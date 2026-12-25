package com.goodoldtimes.client.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.MatterFurnaceMenu;
import com.goodoldtimes.ee2.machine.FurnaceLevel;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The screen of either matter furnace: the picture, the flame, the arrow, the two labels and the slots. */
public class MatterFurnaceScreen extends AbstractContainerScreen<MatterFurnaceMenu> {
	private static final Identifier DARK_MATTER = GoodOldTimes.id("textures/gui/ee2/dark_matter_furnace.png");
	private static final Identifier RED_MATTER = GoodOldTimes.id("textures/gui/ee2/red_matter_furnace.png");

	private final MatterFurnaceGeometry geometry;
	private final Identifier picture;

	public MatterFurnaceScreen(MatterFurnaceMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, MatterFurnaceGeometry.of(menu.level()).screenWidth(), MatterFurnaceGeometry.SCREEN_HEIGHT);
		geometry = MatterFurnaceGeometry.of(menu.level());
		picture = menu.level() == FurnaceLevel.RED_MATTER ? RED_MATTER : DARK_MATTER;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		draw(graphics, 0, 0, 0, 0, imageWidth, imageHeight);
		if (menu.isBurning()) {
			int flame = menu.flame();
			draw(graphics, geometry.flameX(), MatterFurnaceGeometry.flameY(flame), geometry.pictureX(), MatterFurnaceGeometry.flamePictureY(flame),
					MatterFurnaceGeometry.FLAME_WIDTH, MatterFurnaceGeometry.flameHeight(flame));
		}
		draw(graphics, geometry.arrowX(), MatterFurnaceGeometry.ARROW_Y, geometry.pictureX(), MatterFurnaceGeometry.ARROW_PICTURE_Y,
				geometry.arrowWidth(menu.arrow()), MatterFurnaceGeometry.ARROW_HEIGHT);
	}

	private void draw(GuiGraphicsExtractor graphics, int x, int y, int pictureX, int pictureY, int width, int height) {
		graphics.blit(GuiPipeline.TEXTURED, picture, leftPos + x, topPos + y, pictureX, pictureY, width, height,
				MatterFurnaceGeometry.PICTURE_SIZE, MatterFurnaceGeometry.PICTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, geometry.titleX(), MatterFurnaceGeometry.TITLE_Y, MatterFurnaceGeometry.LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, geometry.titleX(), MatterFurnaceGeometry.INVENTORY_LABEL_Y, MatterFurnaceGeometry.LABEL_COLOUR,
				false);
	}
}
