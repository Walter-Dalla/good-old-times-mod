package com.goodoldtimes.client.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.IronFurnaceMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The iron furnace's screen (176 × 166): the input, the fuel slot, the output, a flame between
 * the input and the fuel slot that burns down with the fuel, and the arrow of
 * {@link ElectricMachineScreen} filling with the progress. The flame sits where the electric
 * machines' charge gauge does; {@code tools/textures/ic2_machines.py} draws both screens.
 */
public class IronFurnaceScreen extends AbstractContainerScreen<IronFurnaceMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/iron_furnace.png");
	private static final int TEXTURE_SIZE = 256;
	private static final int WIDTH = 176;
	private static final int HEIGHT = 166;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	private static final int INVENTORY_LABEL_Y = 72;

	public IronFurnaceScreen(IronFurnaceMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
		int size = ElectricMachineScreen.CHARGE_SIZE;
		int flame = menu.fuel() > 0 ? Math.max(1, ElectricMachineScreen.scaled(menu.fuelLevel(), size)) : 0;
		if (flame > 0) {
			graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos + ElectricMachineScreen.CHARGE_X,
					topPos + ElectricMachineScreen.CHARGE_Y + size - flame, ElectricMachineScreen.CHARGE_U,
					ElectricMachineScreen.CHARGE_V + size - flame, size, flame, TEXTURE_SIZE, TEXTURE_SIZE);
		}
		int progress = ElectricMachineScreen.scaled(menu.progressLevel(), ElectricMachineScreen.ARROW_WIDTH);
		if (progress > 0) {
			graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos + ElectricMachineScreen.ARROW_X, topPos + ElectricMachineScreen.ARROW_Y,
					ElectricMachineScreen.ARROW_U, ElectricMachineScreen.ARROW_V, progress, ElectricMachineScreen.ARROW_HEIGHT,
					TEXTURE_SIZE, TEXTURE_SIZE);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, (imageWidth - font.width(title)) / 2, 6, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, 8, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
	}
}
