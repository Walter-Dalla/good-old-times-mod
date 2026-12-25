package com.goodoldtimes.ee2;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.ee2.energy.RelayLevel;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** The menu of an antimatter relay of any level. The places of the slots are the original's. */
public class RelayMenu extends EnergyMachineMenu {
	private static final int DATA_BURN = 0;
	private static final int DATA_CHARGE_ARROW = 1;
	private static final int DATA_DRAIN_GAUGE = 2;
	private static final int DATA_CHARGE_GAUGE = 3;
	private static final int DATA_STOCK_GAUGE = 4;
	private static final int DATA_DRAIN_POINTS = 5;
	private static final int DATA_CHARGE_POINTS = 7;
	private static final int DATA_STOCK = 9;
	private static final int DATA_COUNT = 11;

	private final RelayLevel relayLevel;

	private RelayMenu(int containerId, Inventory inventory, Container container, ContainerData data, RelayLevel level) {
		super(Ee2Energy.RELAY_MENU, containerId, inventory, container, data, places(level), inventoryX(level), inventoryY(level));
		checkContainerDataCount(data, DATA_COUNT);
		this.relayLevel = level;
	}

	static RelayMenu server(int containerId, Inventory inventory, RelayBlockEntity relay) {
		return new RelayMenu(containerId, inventory, relay, data(relay), relay.relayLevel());
	}

	public static RelayMenu client(int containerId, Inventory inventory, RelayLevel level) {
		return new RelayMenu(containerId, inventory, clientContainer(level.slots()), new SimpleContainerData(DATA_COUNT), level);
	}

	/** What the server sends of a relay. */
	public static ContainerData data(RelayBlockEntity relay) {
		return new ContainerData() {
			@Override
			public int get(int index) {
				return switch (index) {
					case DATA_BURN -> relay.burnGauge();
					case DATA_CHARGE_ARROW -> relay.chargeArrow();
					case DATA_DRAIN_GAUGE -> relay.drainGauge();
					case DATA_CHARGE_GAUGE -> relay.chargeGauge();
					case DATA_STOCK_GAUGE -> relay.stockGauge();
					case DATA_DRAIN_POINTS -> low(relay.drainPoints());
					case DATA_DRAIN_POINTS + 1 -> high(relay.drainPoints());
					case DATA_CHARGE_POINTS -> low(relay.chargePoints());
					case DATA_CHARGE_POINTS + 1 -> high(relay.chargePoints());
					case DATA_STOCK -> low(relay.scaledEnergy());
					case DATA_STOCK + 1 -> high(relay.scaledEnergy());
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

	/** Slot 0, the grid by columns and the slot of the star to charge. */
	private static List<Place> places(RelayLevel level) {
		List<Place> places = new ArrayList<>();
		int burnX = switch (level) {
			case MK1 -> 67;
			case MK2 -> 84;
			case MK3 -> 104;
		};
		int y = switch (level) {
			case MK1 -> 43;
			case MK2 -> 44;
			case MK3 -> 58;
		};
		int gridX = switch (level) {
			case MK1 -> 27;
			case MK2 -> 26;
			case MK3 -> 28;
		};
		int gridY = level == RelayLevel.MK1 ? 17 : 18;
		int columns = level.ordinal() + 2;
		int rows = level.ordinal() + 3;
		places.add(new Place(0, burnX, y));
		for (int column = 0; column < columns; column++) {
			for (int row = 0; row < rows; row++) {
				places.add(new Place(column * rows + row + 1, gridX + column * 18, gridY + row * 18));
			}
		}
		places.add(new Place(level.slots() - 1, burnX + 60, y));
		return places;
	}

	private static int inventoryX(RelayLevel level) {
		return switch (level) {
			case MK1 -> 8;
			case MK2 -> 16;
			case MK3 -> 26;
		};
	}

	private static int inventoryY(RelayLevel level) {
		return switch (level) {
			case MK1 -> 95;
			case MK2 -> 101;
			case MK3 -> 113;
		};
	}

	/**
	 * An item with a value goes from the player to every slot of the machine but the last. No move reaches the last slot
	 * of the hotbar, nor, from the hotbar, the last of the inventory; the last slot of a level 2 stops two sooner.
	 */
	@Override
	protected void quickMove(int index, ItemStack stack) {
		int machine = machineSlots();
		int hotbar = machine + INVENTORY_SLOTS;
		int end = machine + PLAYER_SLOTS - 1;
		if (index == machine - 1) {
			moveItemStackTo(stack, machine, relayLevel == RelayLevel.MK2 ? end - 2 : end, true);
		} else if (index < machine) {
			moveItemStackTo(stack, machine, end, false);
		} else if (Ee2Emc.of(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), 0, 0, 0) > 0) {
			moveItemStackTo(stack, 0, machine - 1, true);
		} else if (index < hotbar) {
			moveItemStackTo(stack, hotbar, end, false);
		} else {
			moveItemStackTo(stack, machine, hotbar - 1, false);
		}
	}

	public RelayLevel relayLevel() {
		return relayLevel;
	}

	/** Height of the flame: 12 over an item with a value, else 0. */
	public int burnGauge() {
		return number(DATA_BURN);
	}

	/** Width of the arrow: 24 with a star to charge, else 0. */
	public int chargeArrow() {
		return number(DATA_CHARGE_ARROW);
	}

	/** Width of the gauge of the star being drained, 30 when full. */
	public int drainGauge() {
		return number(DATA_DRAIN_GAUGE);
	}

	/** Width of the gauge of the star being charged, 30 when full. */
	public int chargeGauge() {
		return number(DATA_CHARGE_GAUGE);
	}

	/** Width of the gauge of the stock, 102 when full. */
	public int stockGauge() {
		return number(DATA_STOCK_GAUGE);
	}

	public int drainPoints() {
		return wideNumber(DATA_DRAIN_POINTS);
	}

	public int chargePoints() {
		return wideNumber(DATA_CHARGE_POINTS);
	}

	/** Scaled EMC stored. */
	public int stock() {
		return wideNumber(DATA_STOCK);
	}
}
