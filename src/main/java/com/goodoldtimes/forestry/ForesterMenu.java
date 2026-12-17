package com.goodoldtimes.forestry;

import net.minecraft.world.entity.player.Inventory;

/** The screen slot of the forester, at the original's place: the catalyst. */
public final class ForesterMenu extends FactoryMenu {
	private static final Layout LAYOUT = new Layout(0, 0).input(50, 36);

	private ForesterMenu(int containerId, Inventory inventory, ForesterBlockEntity forester) {
		super(ForestryMills.FORESTER_MENU, containerId, inventory, LAYOUT, forester);
	}

	private ForesterMenu(int containerId, Inventory inventory) {
		super(ForestryMills.FORESTER_MENU, containerId, inventory, LAYOUT);
	}

	/** Server side: the menu over a placed forester. */
	public static ForesterMenu server(int containerId, Inventory inventory, ForesterBlockEntity forester) {
		return new ForesterMenu(containerId, inventory, forester);
	}

	/** Client side: built by the menu type. */
	public static ForesterMenu client(int containerId, Inventory inventory) {
		return new ForesterMenu(containerId, inventory);
	}
}
