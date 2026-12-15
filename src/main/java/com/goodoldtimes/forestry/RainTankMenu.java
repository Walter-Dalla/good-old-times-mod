package com.goodoldtimes.forestry;

import com.goodoldtimes.forestry.factory.RainTankRule;

import net.minecraft.world.entity.player.Inventory;

/**
 * The screen slots of the rain tank, at the original's places: the empty containers and, taking
 * nothing by hand, the filled ones. Its one tank is the water; its own values are the work steps
 * left of the fill under way and those it started with.
 */
public final class RainTankMenu extends FactoryMenu {
	private static final int FILLING_TIME = 0;
	private static final int FILLING_TOTAL_TIME = 1;
	private static final Layout LAYOUT = new Layout(1, 2)
			.input(116, 19)
			.output(116, 55);

	private RainTankMenu(int containerId, Inventory inventory, RainTankBlockEntity tank) {
		super(ForestryBottling.RAIN_TANK_MENU, containerId, inventory, LAYOUT, tank, tank.rule()::fillingTime, tank.rule()::fillingTotalTime);
	}

	private RainTankMenu(int containerId, Inventory inventory) {
		super(ForestryBottling.RAIN_TANK_MENU, containerId, inventory, LAYOUT);
	}

	/** Server side: the menu over a placed rain tank. */
	public static RainTankMenu server(int containerId, Inventory inventory, RainTankBlockEntity tank) {
		return new RainTankMenu(containerId, inventory, tank);
	}

	/** Client side: built by the menu type. */
	public static RainTankMenu client(int containerId, Inventory inventory) {
		return new RainTankMenu(containerId, inventory);
	}

	/** Units of water, out of {@link RainTankRule#TANK_CAPACITY}. */
	public int water() {
		return tankAmount(0);
	}

	/** Work steps left of the fill under way. */
	public int fillingTime() {
		return ownValue(FILLING_TIME);
	}

	/** Work steps of the last fill when it started. */
	public int fillingTotalTime() {
		return ownValue(FILLING_TOTAL_TIME);
	}
}
