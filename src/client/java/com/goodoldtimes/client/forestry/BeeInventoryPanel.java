package com.goodoldtimes.client.forestry;

import java.util.List;

import com.goodoldtimes.client.forestry.ApiaristChestGeometry.Point;
import com.goodoldtimes.forestry.BeeData;
import com.goodoldtimes.forestry.BeePages;
import com.goodoldtimes.forestry.ForestryBees;
import com.goodoldtimes.forestry.apiculture.Genome;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The left side of a screen over {@link BeePages}. It has the counts of {@link BeePagesPanel} until a click
 * ends on a slot with a bee, and then the bee: her two species, each with its mutations, the found ones by
 * the picture of the other parent. A click that ends anywhere else brings the counts back.
 */
final class BeeInventoryPanel {
	private @Nullable Genome bee;

	/** A mouse button was let go over this slot, null for none. The game has already done what the click does. */
	void released(@Nullable SlotWidget over) {
		ItemStack stack = over == null ? ItemStack.EMPTY : over.slot().getItem();
		if (!stack.is(ForestryBees.BEES)) {
			bee = null;
			return;
		}
		BeeData data = stack.get(ForestryBees.BEE);
		// a bee of unknown genes leaves what was shown
		if (data != null) {
			bee = data.genome();
		}
	}

	/** In the coordinates of the panel. */
	void draw(GuiGraphicsExtractor graphics, Font font, BeePages pages) {
		if (bee == null) {
			BeePagesPanel.drawCounts(graphics, font, pages);
			return;
		}
		drawSpecies(graphics, font, pages, bee.species(), ApiaristChestGeometry.ACTIVE_Y);
		drawSpecies(graphics, font, pages, bee.inactive(Gene.SPECIES), ApiaristChestGeometry.INACTIVE_Y);
	}

	private static void drawSpecies(GuiGraphicsExtractor graphics, Font font, BeePages pages, String species, int top) {
		Point name = ApiaristChestGeometry.NAME;
		graphics.text(font, Component.translatable("bee.good-old-times.species." + species), name.x(), top + name.y(), BeePagesPanel.WHITE, false);
		Point picture = ApiaristChestGeometry.PICTURE;
		graphics.fakeItem(drone(species), picture.x(), top + picture.y());
		List<BeePages.Pairing> pairings = pages.pairings(species);
		for (int index = 0; index < pairings.size(); index++) {
			BeePages.Pairing pairing = pairings.get(index);
			Point place = ApiaristChestGeometry.pairing(index);
			if (pairing.found()) {
				graphics.fakeItem(drone(pairing.partner()), place.x(), top + place.y());
			}
			BeePagesPanel.drawMark(graphics, ApiaristChestGeometry.mark(pairing.chance(), pairing.found()), place.x(), top + place.y());
		}
	}

	private static ItemStack drone(String species) {
		return ForestryBees.stack(ForestryBees.DRONE, Genome.template(species));
	}
}
