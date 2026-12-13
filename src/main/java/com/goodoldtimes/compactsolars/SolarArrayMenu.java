package com.goodoldtimes.compactsolars;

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
 * A solar array's screen slots: the array's slot (index 0) at (80, 26), then the 27 slots of the
 * player inventory from (8, 84) and the 9 of the hotbar at (8, 142). One data value: 1 while the
 * sun was seen at the last look.
 */
public class SolarArrayMenu extends AbstractContainerMenu {
	private static final int SLOT_X = 80;
	private static final int SLOT_Y = 26;
	private static final int INVENTORY_X = 8;
	private static final int INVENTORY_Y = 84;
	/** First and end (exclusive) menu index of the main inventory, then of the hotbar. */
	private static final int INVENTORY_START = 1;
	private static final int HOTBAR_START = 28;
	private static final int HOTBAR_END = 37;
	/**
	 * End (exclusive) of the move from the hotbar: 1.2.5 stopped one short of the main inventory's
	 * end, so its last slot is never a target of a shift-click from the hotbar.
	 */
	private static final int FROM_HOTBAR_END = 27;
	private static final int DATA_SUN = 0;
	private static final int DATA_COUNT = 1;

	private final Container container;
	private final ContainerData data;

	private SolarArrayMenu(int containerId, Inventory inventory, Container container, ContainerData data) {
		super(CompactSolars.MENU, containerId);
		checkContainerSize(container, 1);
		checkContainerDataCount(data, DATA_COUNT);
		this.container = container;
		this.data = data;
		container.startOpen(inventory.player);
		addSlot(new Slot(container, SolarArrayBlockEntity.SLOT, SLOT_X, SLOT_Y, Slot.Section.CONTAINER) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return SolarArrayBlockEntity.acceptsInSlot(stack);
			}
		});
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
		addDataSlots(data);
	}

	/** Server side: the menu over a placed array. */
	public static SolarArrayMenu server(int containerId, Inventory inventory, SolarArrayBlockEntity array) {
		ContainerData data = new ContainerData() {
			@Override
			public int get(int index) {
				return index == DATA_SUN && array.sun() ? 1 : 0;
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return DATA_COUNT;
			}
		};
		return new SolarArrayMenu(containerId, inventory, array, data);
	}

	/** Client side: built by the menu type, over an empty slot and data the server fills. */
	public static SolarArrayMenu client(int containerId, Inventory inventory) {
		return new SolarArrayMenu(containerId, inventory, new SimpleContainer(1), new SimpleContainerData(DATA_COUNT));
	}

	/** Whether the sun was seen at the array's last look. */
	public boolean sun() {
		return data.get(DATA_SUN) != 0;
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	/**
	 * As 1.2.5: out of the array to the inventory, from the end of the hotbar backwards; from the
	 * main inventory to the hotbar; from the hotbar to the main inventory but its last slot. Never
	 * into the array's slot: an item goes there only by hand or by hopper.
	 */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		boolean done;
		if (slotIndex < INVENTORY_START) {
			done = moveItemStackTo(stack, INVENTORY_START, HOTBAR_END, true);
		} else if (slotIndex < HOTBAR_START) {
			done = moveItemStackTo(stack, HOTBAR_START, HOTBAR_END, false);
		} else {
			done = moveItemStackTo(stack, INVENTORY_START, FROM_HOTBAR_END, false);
		}
		if (!done) {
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
