package com.goodoldtimes.client.advancedmachines;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.advancedmachines.AdvancedKind;
import com.goodoldtimes.advancedmachines.AdvancedMachineMenu;
import com.goodoldtimes.advancedmachines.SpinRule;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of the three Advanced Machines (176 × 166, {@code docs/modpack/advanced-machines.md}
 * § Telas): the machine's own background, an energy mark between the input and the lower slot that
 * fills from the bottom, a progress arrow that grows from the left, and the speed readout under its
 * label on the left.
 * <p>
 * The mark and arrow positions below are drawn by {@code tools/textures/advancedmachines.py}
 * ({@code ENERGY_FRAME}, {@code ENERGY_SPRITE}, {@code ARROW_Y}, {@code ARROW_SPRITE}, the
 * {@code arrow_x} of each screen); the slots are {@link AdvancedMachineMenu}'s. Change both together.
 */
public class AdvancedMachineScreen extends AbstractContainerScreen<AdvancedMachineMenu> {
	private static final int TEXTURE_SIZE = 256;
	private static final int WIDTH = 176;
	private static final int HEIGHT = 166;
	/** Dark grey of the labels, opaque, as the other screens of the mod. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	private static final int TITLE_Y = 6;
	private static final int INVENTORY_LABEL_X = 8;
	private static final int INVENTORY_LABEL_Y = 72;
	/** The empty mark in the background, and the full one in the sheet; drawn from the bottom up. */
	static final int ENERGY_X = 56;
	static final int ENERGY_Y = 36;
	static final int ENERGY_U = 176;
	static final int ENERGY_V = 0;
	static final int ENERGY_SIZE = 14;
	/** The empty arrow in the background, and the full one in the sheet; drawn from the left. */
	static final int ARROW_Y = 34;
	static final int ARROW_U = 176;
	static final int ARROW_V = 14;
	static final int ARROW_WIDTH = 24;
	static final int ARROW_HEIGHT = 17;
	private static final int READOUT_LABEL_Y = 36;
	private static final int READOUT_X = 10;
	private static final int READOUT_Y = 44;

	private final Identifier background;

	public AdvancedMachineScreen(AdvancedMachineMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
		this.background = GoodOldTimes.id("textures/gui/container/" + menu.kind().id() + ".png");
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, background, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
		int energy = menu.energy();
		if (energy > 0) {
			int mark = energyHeight(energy, menu.ceiling());
			graphics.blit(GuiPipeline.TEXTURED, background, leftPos + ENERGY_X, topPos + ENERGY_Y + ENERGY_SIZE - mark,
					ENERGY_U, ENERGY_V + ENERGY_SIZE - mark, ENERGY_SIZE, mark, TEXTURE_SIZE, TEXTURE_SIZE);
		}
		graphics.blit(GuiPipeline.TEXTURED, background, leftPos + arrowX(menu.kind()), topPos + ARROW_Y, ARROW_U, ARROW_V,
				arrowWidth(menu.progress()), ARROW_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
	}

	/** Pixels of the energy mark: energy × 14 ÷ ceiling, cut to an int, 0 to 14. */
	static int energyHeight(int energy, int ceiling) {
		if (ceiling <= 0 || energy <= 0) {
			return 0;
		}
		return (int) Math.min(ENERGY_SIZE, (long) ENERGY_SIZE * energy / ceiling);
	}

	/** Pixels of the arrow: progress × 24 ÷ 4000 + 1, as 4.1 drew it (one column even at 0). */
	static int arrowWidth(int progress) {
		int clamped = Math.max(0, Math.min(SpinRule.MAX_PROGRESS, progress));
		return ARROW_WIDTH * clamped / SpinRule.MAX_PROGRESS + 1;
	}

	static int arrowX(AdvancedKind kind) {
		return kind == AdvancedKind.ROTARY_MACERATOR ? 75 : 79;
	}

	static int titleX(AdvancedKind kind) {
		return kind == AdvancedKind.SINGULARITY_COMPRESSOR ? 32 : 49;
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		AdvancedKind kind = menu.kind();
		graphics.text(font, title, titleX(kind), TITLE_Y, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, INVENTORY_LABEL_X, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
		if (kind == AdvancedKind.SINGULARITY_COMPRESSOR) {
			graphics.text(font, Component.translatable("gui.good-old-times.advanced_machine.pressure"), 6, READOUT_LABEL_Y,
					LABEL_COLOUR, false);
		} else {
			graphics.text(font, Component.translatable("gui.good-old-times.advanced_machine.speed"), READOUT_X, READOUT_LABEL_Y,
					LABEL_COLOUR, false);
		}
		graphics.text(font, Component.literal(kind.readout(menu.speed())), READOUT_X, READOUT_Y, LABEL_COLOUR, false);
	}
}
