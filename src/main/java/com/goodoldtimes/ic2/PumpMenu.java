package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.device.PumpRule;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The pump's screen: the container slot and the charge slot (index 0 and 1, the block entity's own
 * order), then the 27 slots of the player inventory and the 9 of the hotbar. Two data slots carry
 * the energy and the pump charge (both stay far below 32767).
 * <p>
 * The slot positions below are drawn by {@code tools/textures/ic2_mining.py} (the same numbers);
 * change both together.
 */
public class PumpMenu extends AbstractContainerMenu {
	public static final int CONTAINER_X = 62;
	public static final int CONTAINER_Y = 17;
	public static final int CHARGE_X = 62;
	public static final int CHARGE_Y = 53;
	public static final int INVENTORY_X = 8;
	public static final int INVENTORY_Y = 84;

	private static final int PUMP_SLOTS = PumpBlockEntity.SLOTS;
	private static final int DATA_ENERGY = 0;
	private static final int DATA_CHARGE = 1;
	private static final int DATA_COUNT = 2;

	private final Container container;
	private final ContainerData data;

	private PumpMenu(int containerId, Inventory inventory, Container container, ContainerData data) {
		super(Ic2Mining.PUMP_MENU, containerId);
		checkContainerSize(container, PUMP_SLOTS);
		checkContainerDataCount(data, DATA_COUNT);
		this.container = container;
		this.data = data;
		container.startOpen(inventory.player);

		addSlot(new FilteredSlot(container, PumpBlockEntity.CONTAINER_SLOT, CONTAINER_X, CONTAINER_Y, Slot.Section.INPUT));
		addSlot(new FilteredSlot(container, PumpBlockEntity.CHARGE_SLOT, CHARGE_X, CHARGE_Y, Slot.Section.FUEL));
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
		addDataSlots(data);
	}

	/** A pump slot that takes only what the block entity takes there. */
	private static final class FilteredSlot extends Slot {
		FilteredSlot(Container container, int slot, int x, int y, Section section) {
			super(container, slot, x, y, section);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return PumpBlockEntity.acceptsInSlot(getContainerSlot(), stack);
		}
	}

	/** Server side: the menu over a placed pump. */
	public static PumpMenu server(int containerId, Inventory inventory, PumpBlockEntity pump) {
		ContainerData data = new ContainerData() {
			@Override
			public int get(int index) {
				return switch (index) {
					case DATA_ENERGY -> pump.rule().energy();
					case DATA_CHARGE -> pump.rule().charge();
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
		return new PumpMenu(containerId, inventory, pump, data);
	}

	/** Client side: built by the menu type, over an empty container and data the server fills. */
	public static PumpMenu client(int containerId, Inventory inventory) {
		return new PumpMenu(containerId, inventory, new SimpleContainer(PUMP_SLOTS), new SimpleContainerData(DATA_COUNT));
	}

	public int energy() {
		return data.get(DATA_ENERGY);
	}

	/** The pump charge, 0 to {@link PumpRule#READY}. */
	public int charge() {
		return data.get(DATA_CHARGE);
	}

	/** The energy gauge, 0 to 1: energy ÷ {@link PumpRule#CAPACITY}, capped at 1. */
	public float energyLevel() {
		return Math.min(1.0F, (float) energy() / PumpRule.CAPACITY);
	}

	/** The charge bar, 0 to 1: pump charge ÷ {@link PumpRule#READY}, capped at 1. */
	public float chargeLevel() {
		return Math.min(1.0F, (float) charge() / PumpRule.READY);
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	/** Out of the pump: to the inventory. Into it: a bucket or empty cells to the container slot, an energy item to the charge slot. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		if (slotIndex < PUMP_SLOTS) {
			if (!moveItemStackTo(stack, PUMP_SLOTS, slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else if (PumpBlockEntity.acceptsInSlot(PumpBlockEntity.CONTAINER_SLOT, stack)) {
			if (!moveItemStackTo(stack, PumpBlockEntity.CONTAINER_SLOT, PumpBlockEntity.CONTAINER_SLOT + 1, false)) {
				return ItemStack.EMPTY;
			}
		} else if (PumpBlockEntity.acceptsInSlot(PumpBlockEntity.CHARGE_SLOT, stack)) {
			if (!moveItemStackTo(stack, PumpBlockEntity.CHARGE_SLOT, PumpBlockEntity.CHARGE_SLOT + 1, false)) {
				return ItemStack.EMPTY;
			}
		} else {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return moved;
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		container.stopOpen(player);
	}
}
