package com.goodoldtimes.forestry;

import com.goodoldtimes.forestry.factory.CentrifugeRule;

import net.minecraft.world.entity.player.Inventory;

/**
 * The screen slots of the centrifuge, at the original's places: the input, and the nine outputs,
 * which take nothing by hand. Its own values are the work steps left of the item being split and
 * those it started with.
 */
public final class CentrifugeMenu extends FactoryMenu {
	private static final int PRODUCTION_TIME = 0;
	private static final int TIME_PER_ITEM = 1;
	private static final int SLOT_SIZE = 18;
	private static final int COLUMNS = 3;
	private static final int OUTPUT_X = 98;
	private static final int OUTPUT_Y = 19;
	private static final Layout LAYOUT = layout();

	private CentrifugeMenu(int containerId, Inventory inventory, CentrifugeBlockEntity centrifuge) {
		super(ForestryWorkshop.CENTRIFUGE_MENU, containerId, inventory, LAYOUT, centrifuge, centrifuge.rule()::productionTime,
				centrifuge.rule()::timePerItem);
	}

	private CentrifugeMenu(int containerId, Inventory inventory) {
		super(ForestryWorkshop.CENTRIFUGE_MENU, containerId, inventory, LAYOUT);
	}

	private static Layout layout() {
		Layout layout = new Layout(0, 2).input(34, 37);
		for (int output = 0; output < CentrifugeRule.SLOTS - CentrifugeRule.FIRST_OUTPUT_SLOT; output++) {
			layout.output(OUTPUT_X + output % COLUMNS * SLOT_SIZE, OUTPUT_Y + output / COLUMNS * SLOT_SIZE);
		}
		return layout;
	}

	/** Server side: the menu over a placed centrifuge. */
	public static CentrifugeMenu server(int containerId, Inventory inventory, CentrifugeBlockEntity centrifuge) {
		return new CentrifugeMenu(containerId, inventory, centrifuge);
	}

	/** Client side: built by the menu type. */
	public static CentrifugeMenu client(int containerId, Inventory inventory) {
		return new CentrifugeMenu(containerId, inventory);
	}

	/** Work steps left of the item being split. */
	public int productionTime() {
		return ownValue(PRODUCTION_TIME);
	}

	/** Work steps the item being split started with, 0 without a recipe. */
	public int timePerItem() {
		return ownValue(TIME_PER_ITEM);
	}
}
