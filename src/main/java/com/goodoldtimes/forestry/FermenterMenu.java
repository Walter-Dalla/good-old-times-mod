package com.goodoldtimes.forestry;

import com.goodoldtimes.forestry.factory.FermenterRule;

import net.minecraft.world.entity.player.Inventory;

/**
 * The screen slots of the fermenter, at the original's places and in the order of
 * {@link FermenterRule}'s; the filled containers take nothing by hand. Tank 0 is the resource and
 * tank 1 the product; its own values are the fertilizer's work steps and the batch's units, what is
 * left of each and what it started with.
 */
public final class FermenterMenu extends FactoryMenu {
	private static final int FUEL_BURN_TIME = 0;
	private static final int FUEL_TOTAL_TIME = 1;
	private static final int FERMENTATION_TIME = 2;
	private static final int FERMENTATION_TOTAL_TIME = 3;
	private static final Layout LAYOUT = new Layout(2, 4)
			.input(85, 23)
			.input(75, 57)
			.output(150, 58)
			.input(150, 22)
			.input(10, 40);

	private FermenterMenu(int containerId, Inventory inventory, FermenterBlockEntity fermenter) {
		super(ForestryBrewing.FERMENTER_MENU, containerId, inventory, LAYOUT, fermenter, fermenter.rule()::fuelBurnTime,
				fermenter.rule()::fuelTotalTime, fermenter.rule()::fermentationTime, fermenter.rule()::fermentationTotalTime);
	}

	private FermenterMenu(int containerId, Inventory inventory) {
		super(ForestryBrewing.FERMENTER_MENU, containerId, inventory, LAYOUT);
	}

	/** Server side: the menu over a placed fermenter. */
	public static FermenterMenu server(int containerId, Inventory inventory, FermenterBlockEntity fermenter) {
		return new FermenterMenu(containerId, inventory, fermenter);
	}

	/** Client side: built by the menu type. */
	public static FermenterMenu client(int containerId, Inventory inventory) {
		return new FermenterMenu(containerId, inventory);
	}

	/** Work steps left of the fertilizer burning. */
	public int fuelBurnTime() {
		return ownValue(FUEL_BURN_TIME);
	}

	/** Work steps the fertilizer burning had when it was taken. */
	public int fuelTotalTime() {
		return ownValue(FUEL_TOTAL_TIME);
	}

	/** Units left to ferment of the batch; a last step that overshoots leaves it below 0. */
	public int fermentationTime() {
		return ownValue(FERMENTATION_TIME);
	}

	/** Units the batch had when it started. */
	public int fermentationTotalTime() {
		return ownValue(FERMENTATION_TOTAL_TIME);
	}
}
