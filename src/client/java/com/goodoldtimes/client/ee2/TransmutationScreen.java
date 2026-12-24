package com.goodoldtimes.client.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.TransmutationGeometry;
import com.goodoldtimes.ee2.TransmutationGeometry.Position;
import com.goodoldtimes.ee2.TransmutationMenu;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Lock;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of the transmutation tablet, the block's and the portable one's: the picture with the energy, the lock and,
 * for a moment after something is learned, a word written downwards. The title is always the same, whatever was opened.
 */
public class TransmutationScreen extends AbstractContainerScreen<TransmutationMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/ee2/transmutation.png");
	private static final Component TITLE = Component.translatable("container.good-old-times.ee2.transmutation");
	private static final int LABEL_COLOUR = 0xFF404040;

	public TransmutationScreen(TransmutationMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, TransmutationGeometry.WIDTH, TransmutationGeometry.HEIGHT);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight,
				TransmutationGeometry.PICTURE_SIZE, TransmutationGeometry.PICTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		label(graphics, TITLE, TransmutationGeometry.TITLE);
		label(graphics, lockName(menu.lock()), TransmutationGeometry.LOCK);
		label(graphics, Component.translatable("gui.good-old-times.ee2.emc", String.format("%,d", menu.energy())), TransmutationGeometry.ENERGY);
		if (menu.learnedTicks() > 0) {
			String word = Component.translatable("gui.good-old-times.ee2.learned").getString();
			for (int i = 0; i < word.length(); i++) {
				label(graphics, Component.literal(word.substring(i, i + 1)), TransmutationGeometry.learned(i, word.length()));
			}
		}
	}

	private void label(GuiGraphicsExtractor graphics, Component text, Position at) {
		graphics.text(font, text, at.x(), at.y(), LABEL_COLOUR, false);
	}

	private static Component lockName(Lock lock) {
		return Component.translatable(switch (lock) {
			case NONE -> "gui.good-old-times.ee2.lock.none";
			case FUEL -> "gui.good-old-times.ee2.lock.fuel";
			case MATTER -> "gui.good-old-times.ee2.lock.matter";
		});
	}
}
