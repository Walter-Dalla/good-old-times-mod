package com.goodoldtimes.forestry;

import com.goodoldtimes.forestry.factory.StillRule;

import net.minecraft.world.entity.player.Inventory;

/**
 * The screen slots of the still, at the original's places and in the order of {@link StillRule}'s;
 * the filled containers take nothing by hand. Tank 0 is the resource and tank 1 the product; its
 * own values are the units left to distil of the batch and those it started with.
 */
public final class StillMenu extends FactoryMenu {
	private static final int DISTILLATION_TIME = 0;
	private static final int DISTILLATION_TOTAL_TIME = 1;
	private static final Layout LAYOUT = new Layout(2, 2)
			.output(150, 54)
			.input(150, 18)
			.input(10, 36);

	private StillMenu(int containerId, Inventory inventory, StillBlockEntity still) {
		super(ForestryBrewing.STILL_MENU, containerId, inventory, LAYOUT, still, still.rule()::distillationTime,
				still.rule()::distillationTotalTime);
	}

	private StillMenu(int containerId, Inventory inventory) {
		super(ForestryBrewing.STILL_MENU, containerId, inventory, LAYOUT);
	}

	/** Server side: the menu over a placed still. */
	public static StillMenu server(int containerId, Inventory inventory, StillBlockEntity still) {
		return new StillMenu(containerId, inventory, still);
	}

	/** Client side: built by the menu type. */
	public static StillMenu client(int containerId, Inventory inventory) {
		return new StillMenu(containerId, inventory);
	}

	/** Units left to distil of the batch. */
	public int distillationTime() {
		return ownValue(DISTILLATION_TIME);
	}

	/** Units the batch had when it started. */
	public int distillationTotalTime() {
		return ownValue(DISTILLATION_TOTAL_TIME);
	}
}
