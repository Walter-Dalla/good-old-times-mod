package com.goodoldtimes.forestry;

import com.goodoldtimes.forestry.factory.SqueezerRule;

import net.minecraft.world.entity.player.Inventory;

/**
 * The screen slots of the squeezer, at the original's places and in the order of
 * {@link SqueezerRule}'s: the 3 x 3 inputs, the remnant, the empty containers and the filled ones;
 * the remnant and the filled containers take nothing by hand. Its one tank is the product; its own
 * values are the work steps left of the recipe and those it takes.
 */
public final class SqueezerMenu extends FactoryMenu {
	private static final int PRODUCTION_TIME = 0;
	private static final int TIME_PER_ITEM = 1;
	private static final int INPUT_COLUMNS = 3;
	private static final int INPUT_X = 19;
	private static final int INPUT_Y = 18;
	private static final int SLOT_SIZE = 18;
	private static final Layout LAYOUT = layout();

	private SqueezerMenu(int containerId, Inventory inventory, SqueezerBlockEntity squeezer) {
		super(ForestryBrewing.SQUEEZER_MENU, containerId, inventory, LAYOUT, squeezer, squeezer.rule()::productionTime,
				squeezer.rule()::timePerItem);
	}

	private SqueezerMenu(int containerId, Inventory inventory) {
		super(ForestryBrewing.SQUEEZER_MENU, containerId, inventory, LAYOUT);
	}

	private static Layout layout() {
		Layout layout = new Layout(1, 2);
		for (int slot = 0; slot < SqueezerRule.INPUT_SLOTS; slot++) {
			layout.input(INPUT_X + slot % INPUT_COLUMNS * SLOT_SIZE, INPUT_Y + slot / INPUT_COLUMNS * SLOT_SIZE);
		}
		return layout.output(123, 19).input(106, 55).output(140, 55);
	}

	/** Server side: the menu over a placed squeezer. */
	public static SqueezerMenu server(int containerId, Inventory inventory, SqueezerBlockEntity squeezer) {
		return new SqueezerMenu(containerId, inventory, squeezer);
	}

	/** Client side: built by the menu type. */
	public static SqueezerMenu client(int containerId, Inventory inventory) {
		return new SqueezerMenu(containerId, inventory);
	}

	/** Work steps left of the recipe. */
	public int productionTime() {
		return ownValue(PRODUCTION_TIME);
	}

	/** Work steps the recipe takes, 0 without one. */
	public int timePerItem() {
		return ownValue(TIME_PER_ITEM);
	}
}
