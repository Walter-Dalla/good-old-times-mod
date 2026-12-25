package com.goodoldtimes.ee2;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.ee2.energy.CollectorLevel;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** The menu of an energy collector of any level. The places of the slots are the original's. */
public class CollectorMenu extends EnergyMachineMenu {
	private static final int INVENTORY_Y = 84;
	private static final int DATA_SUN = 0;
	private static final int DATA_PROGRESS = 1;
	private static final int DATA_WORKING = 2;
	private static final int DATA_STORE_GAUGE = 3;
	private static final int DATA_KLEIN_GAUGE = 4;
	private static final int DATA_STORE = 5;
	private static final int DATA_KLEIN_POINTS = 7;
	private static final int DATA_COUNT = 9;

	private final CollectorLevel collectorLevel;

	private CollectorMenu(int containerId, Inventory inventory, Container container, ContainerData data, CollectorLevel level) {
		super(Ee2Energy.COLLECTOR_MENU, containerId, inventory, container, data, places(level), inventoryX(level), INVENTORY_Y);
		checkContainerDataCount(data, DATA_COUNT);
		this.collectorLevel = level;
	}

	static CollectorMenu server(int containerId, Inventory inventory, CollectorBlockEntity collector) {
		return new CollectorMenu(containerId, inventory, collector, data(collector), collector.collectorLevel());
	}

	public static CollectorMenu client(int containerId, Inventory inventory, CollectorLevel level) {
		return new CollectorMenu(containerId, inventory, clientContainer(level.slots()), new SimpleContainerData(DATA_COUNT), level);
	}

	/** What the server sends of a collector. */
	public static ContainerData data(CollectorBlockEntity collector) {
		return new ContainerData() {
			@Override
			public int get(int index) {
				return switch (index) {
					case DATA_SUN -> collector.sun();
					case DATA_PROGRESS -> collector.progress();
					case DATA_WORKING -> collector.working() ? 1 : 0;
					case DATA_STORE_GAUGE -> collector.storeGauge();
					case DATA_KLEIN_GAUGE -> collector.kleinGauge();
					case DATA_STORE -> low(collector.store());
					case DATA_STORE + 1 -> high(collector.store());
					case DATA_KLEIN_POINTS -> low(collector.kleinPoints());
					case DATA_KLEIN_POINTS + 1 -> high(collector.kleinPoints());
					default -> 0;
				};
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return DATA_COUNT;
			}
		};
	}

	/** Slot 0, the grid, the output and the lock. Level 1 numbers its grid by rows but lists it by columns. */
	private static List<Place> places(CollectorLevel level) {
		List<Place> places = new ArrayList<>();
		int workX = switch (level) {
			case MK1 -> 124;
			case MK2 -> 140;
			case MK3 -> 158;
		};
		places.add(new Place(0, workX, 58));
		int columns = level.ordinal() + 2;
		int gridX = level == CollectorLevel.MK1 ? 20 : 18;
		for (int column = 0; column < columns; column++) {
			for (int row = 0; row < 4; row++) {
				int slot = level == CollectorLevel.MK1 ? row * 2 + column + 1 : column * 4 + row + 1;
				places.add(new Place(slot, gridX + column * 18, 8 + row * 18));
			}
		}
		places.add(new Place(level.slots() - 2, workX, 13));
		places.add(new Place(level.slots() - 1, workX + 29, 36));
		return places;
	}

	private static int inventoryX(CollectorLevel level) {
		return switch (level) {
			case MK1 -> 8;
			case MK2 -> 20;
			case MK3 -> 30;
		};
	}

	/**
	 * Out of the machine to the player, never to the last slot of the hotbar; fuel to slot 0 and the grid, but its last
	 * slot; anything else from the inventory to the hotbar, but its last slot, and from the hotbar nowhere.
	 */
	@Override
	protected void quickMove(int index, ItemStack stack) {
		int machine = machineSlots();
		int hotbar = machine + INVENTORY_SLOTS;
		int end = machine + PLAYER_SLOTS - 1;
		if (index < machine) {
			moveItemStackTo(stack, machine, end, true);
		} else if (Ee2Emc.isFuel(stack)) {
			moveItemStackTo(stack, 0, machine - 3, true);
		} else if (index < hotbar) {
			moveItemStackTo(stack, hotbar, end, false);
		}
	}

	public CollectorLevel collectorLevel() {
		return collectorLevel;
	}

	/** Light of the last tick, 1 to 16. */
	public int sun() {
		return number(DATA_SUN);
	}

	/** How far the upgrade is, 0 to 24. */
	public int progress() {
		return number(DATA_PROGRESS);
	}

	/** Width of the store gauge, 48 at the limit. */
	public int storeGauge() {
		return number(DATA_STORE_GAUGE);
	}

	/** Width of the Klein star gauge, 48 on a full star; below 0 for a charge the original's arithmetic did not hold. */
	public int kleinGauge() {
		return number(DATA_KLEIN_GAUGE);
	}

	/** Scaled EMC stored. */
	public int store() {
		return wideNumber(DATA_STORE);
	}

	public int kleinPoints() {
		return wideNumber(DATA_KLEIN_POINTS);
	}

	/** Whether the points of the star are written: a star is in slot 0 and is being charged. */
	public boolean showsKleinPoints() {
		return number(DATA_WORKING) != 0 && EnergyMachineBlockEntity.isStar(machineItem(0));
	}
}
