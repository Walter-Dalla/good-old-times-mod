package com.goodoldtimes.ee2;

import java.util.function.Predicate;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The slots of an alchemical storage, the chest's or a bag's: first the storage's 104, which take what the storage does, then the
 * 27 of the player's inventory, then the 9 of the hotbar. Positions come from {@link AlchemicalStorageGeometry}.
 */
public class AlchemicalStorageMenu extends AbstractContainerMenu {
	private final Container storage;
	private final Predicate<Player> stillValid;

	/**
	 * Server side. Tells the storage that the player opened it and, when the menu closes, that the player closed it.
	 *
	 * @param storage at least 104 slots, shown and changed in place; its {@code canPlaceItem} says what a slot takes
	 * @param stillValid asked every tick; false closes the menu
	 */
	public AlchemicalStorageMenu(int containerId, Inventory inventory, Container storage, Predicate<Player> stillValid) {
		super(Ee2Chest.ALCHEMICAL_STORAGE_MENU, containerId);
		checkContainerSize(storage, AlchemicalStorageGeometry.SLOTS);
		this.storage = storage;
		this.stillValid = stillValid;
		storage.startOpen(inventory.player);

		for (int i = 0; i < AlchemicalStorageGeometry.SLOTS; i++) {
			addSlot(new Slot(storage, i, AlchemicalStorageGeometry.storageX(i), AlchemicalStorageGeometry.storageY(i), Slot.Section.CONTAINER) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return storage.canPlaceItem(getContainerSlot(), stack);
				}
			});
		}
		int columns = AlchemicalStorageGeometry.PLAYER_COLUMNS;
		for (int row = 0; row < AlchemicalStorageGeometry.PLAYER_ROWS; row++) {
			for (int column = 0; column < columns; column++) {
				addSlot(new Slot(inventory, column + (row + 1) * columns, AlchemicalStorageGeometry.playerX(column),
						AlchemicalStorageGeometry.playerY(row), Slot.Section.INVENTORY));
			}
		}
		for (int column = 0; column < columns; column++) {
			addSlot(new Slot(inventory, column, AlchemicalStorageGeometry.playerX(column), AlchemicalStorageGeometry.hotbarY(), Slot.Section.HOTBAR));
		}
	}

	/** Client side: over an empty container the server fills. */
	public AlchemicalStorageMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, new SimpleContainer(AlchemicalStorageGeometry.SLOTS), player -> true);
	}

	public Container storage() {
		return storage;
	}

	@Override
	public boolean stillValid(Player player) {
		return stillValid.test(player);
	}

	/** From the storage to the player, filling from the hotbar's end; from the player to the storage, from its first slot. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		boolean moved = slotIndex < AlchemicalStorageGeometry.SLOTS
				? moveItemStackTo(stack, AlchemicalStorageGeometry.SLOTS, slots.size(), true)
				: moveItemStackTo(stack, 0, AlchemicalStorageGeometry.SLOTS, false);
		if (!moved) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return before;
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		storage.stopOpen(player);
	}
}
