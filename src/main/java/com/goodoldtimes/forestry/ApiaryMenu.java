package com.goodoldtimes.forestry;

import com.goodoldtimes.forestry.apiculture.ApiaryRule;

import net.minecraft.world.entity.player.Inventory;

/**
 * The screen slots of the apiary, at the original's places: the queen or princess, the drone and the
 * three rows of products. As in the original, the player puts anything in any of them. Its own values
 * are the two of the bar.
 */
public final class ApiaryMenu extends FactoryMenu {
	private static final int BAR_VALUE = 0;
	private static final int BAR_FULL = 1;
	private static final int SLOT_SIDE = 18;
	private static final Layout LAYOUT = layout();

	private ApiaryMenu(int containerId, Inventory inventory, ApiaryBlockEntity apiary) {
		super(ForestryApiary.APIARY_MENU, containerId, inventory, LAYOUT, apiary, apiary.rule()::barValue, apiary.rule()::barFull);
	}

	private ApiaryMenu(int containerId, Inventory inventory) {
		super(ForestryApiary.APIARY_MENU, containerId, inventory, LAYOUT);
	}

	private static Layout layout() {
		Layout layout = new Layout(0, 2)
				.input(35, 19)
				.input(35, 55);
		for (int product = 0; product < ApiaryRule.SLOTS - ApiaryRule.PRODUCT_SLOT; product++) {
			layout.input(98 + product % 3 * SLOT_SIDE, 19 + product / 3 * SLOT_SIDE);
		}
		return layout;
	}

	/** Server side: the menu over a placed apiary. */
	public static ApiaryMenu server(int containerId, Inventory inventory, ApiaryBlockEntity apiary) {
		return new ApiaryMenu(containerId, inventory, apiary);
	}

	/** Client side: built by the menu type. */
	public static ApiaryMenu client(int containerId, Inventory inventory) {
		return new ApiaryMenu(containerId, inventory);
	}

	/** The queen's health, or the ticks a princess has been with the drone. */
	public int barValue() {
		return ownValue(BAR_VALUE);
	}

	/** The {@link #barValue} of a full bar; 0 with no queen and no princess. */
	public int barFull() {
		return ownValue(BAR_FULL);
	}
}
