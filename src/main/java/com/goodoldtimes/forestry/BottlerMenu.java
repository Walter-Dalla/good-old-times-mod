package com.goodoldtimes.forestry;

import com.goodoldtimes.forestry.factory.BottlerRule;

import net.minecraft.world.entity.player.Inventory;

/**
 * The screen slots of the bottler, at the original's places: the empty containers; taking nothing by
 * hand, the product; and the filled containers that supply the tank. Its one tank holds the liquid
 * to bottle; its own values are the work steps left of the container under way and those it started
 * with.
 */
public final class BottlerMenu extends FactoryMenu {
	private static final int FILLING_TIME = 0;
	private static final int FILLING_TOTAL_TIME = 1;
	private static final Layout LAYOUT = new Layout(1, 2)
			.input(116, 19)
			.output(116, 55)
			.input(26, 38);

	private BottlerMenu(int containerId, Inventory inventory, BottlerBlockEntity bottler) {
		super(ForestryBottling.BOTTLER_MENU, containerId, inventory, LAYOUT, bottler, bottler.rule()::fillingTime,
				bottler.rule()::fillingTotalTime);
	}

	private BottlerMenu(int containerId, Inventory inventory) {
		super(ForestryBottling.BOTTLER_MENU, containerId, inventory, LAYOUT);
	}

	/** Server side: the menu over a placed bottler. */
	public static BottlerMenu server(int containerId, Inventory inventory, BottlerBlockEntity bottler) {
		return new BottlerMenu(containerId, inventory, bottler);
	}

	/** Client side: built by the menu type. */
	public static BottlerMenu client(int containerId, Inventory inventory) {
		return new BottlerMenu(containerId, inventory);
	}

	/** Units in the tank, out of {@link BottlerRule#TANK_CAPACITY}; its fluid is {@code tankFluid(0)}. */
	public int liquid() {
		return tankAmount(0);
	}

	/** Work steps left of the container under way. */
	public int fillingTime() {
		return ownValue(FILLING_TIME);
	}

	/** Work steps of the container under way when it started. */
	public int fillingTotalTime() {
		return ownValue(FILLING_TOTAL_TIME);
	}
}
