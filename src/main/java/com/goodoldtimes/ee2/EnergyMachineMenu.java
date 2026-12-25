package com.goodoldtimes.ee2;

import java.util.List;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * What the menus of the energy collectors and of the antimatter relays share: the machine's slots, which accept
 * anything, then the 27 of the inventory and the 9 of the hotbar, and numbers wider than a data slot in two halves.
 */
public abstract class EnergyMachineMenu extends AbstractContainerMenu {
	protected static final int INVENTORY_SLOTS = 27;
	protected static final int PLAYER_SLOTS = 36;
	private static final int HALF_MASK = 0xFFFF;
	private static final int HALF_BITS = 16;

	private final Container container;
	private final ContainerData data;

	/** Slot {@code slot} of the machine at this place of the screen. */
	protected record Place(int slot, int x, int y) {
	}

	/** @param places the machine's slots, in the order quick moves search them */
	protected EnergyMachineMenu(MenuType<?> type, int containerId, Inventory inventory, Container container, ContainerData data,
			List<Place> places, int inventoryX, int inventoryY) {
		super(type, containerId);
		checkContainerSize(container, places.size());
		this.container = container;
		this.data = data;
		for (Place place : places) {
			addSlot(new Slot(container, place.slot(), place.x(), place.y(), Slot.Section.CONTAINER));
		}
		addStandardInventorySlots(inventory, inventoryX, inventoryY);
		addDataSlots(data);
	}

	/** The client's copy of the machine's slots; as in the machine, a count over the item's limit is kept. */
	protected static Container clientContainer(int slots) {
		return new SimpleContainer(slots) {
			@Override
			public void setItem(int slot, ItemStack stack) {
				getItems().set(slot, stack);
				setChanged();
			}
		};
	}

	protected static int low(int value) {
		return value & HALF_MASK;
	}

	protected static int high(int value) {
		return value >>> HALF_BITS;
	}

	protected final int number(int index) {
		return data.get(index);
	}

	/** The number whose low half is in data slot {@code index} and the high one in the next. */
	protected final int wideNumber(int index) {
		return low(data.get(index)) | data.get(index + 1) << HALF_BITS;
	}

	protected final int machineSlots() {
		return container.getContainerSize();
	}

	protected final ItemStack machineItem(int slot) {
		return container.getItem(slot);
	}

	/** Tries to move the stack from the slot of this index in the menu to where the original sends it. */
	protected abstract void quickMove(int index, ItemStack stack);

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		quickMove(index, stack);
		if (stack.getCount() == before.getCount()) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		slot.onTake(player, stack);
		return before;
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}
}
