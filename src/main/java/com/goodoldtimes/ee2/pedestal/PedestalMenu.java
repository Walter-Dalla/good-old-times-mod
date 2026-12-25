package com.goodoldtimes.ee2.pedestal;

import com.goodoldtimes.ee2.Ee2Pedestal;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The pedestal's slot, then the 27 of the player's inventory, then the 9 of the hotbar. */
public class PedestalMenu extends AbstractContainerMenu {
	private static final int PITCH = 18;
	private static final int COLUMNS = 9;
	private static final int ROWS = 3;
	private static final int LEFT = 8;

	private final Container pedestal;

	public PedestalMenu(int containerId, Inventory inventory, Container pedestal) {
		super(Ee2Pedestal.PEDESTAL_MENU, containerId);
		checkContainerSize(pedestal, 1);
		this.pedestal = pedestal;
		addSlot(new Slot(pedestal, 0, 80, 20, Slot.Section.CONTAINER));
		for (int row = 0; row < ROWS; row++) {
			for (int column = 0; column < COLUMNS; column++) {
				addSlot(new Slot(inventory, column + (row + 1) * COLUMNS, LEFT + column * PITCH, 54 + row * PITCH, Slot.Section.INVENTORY));
			}
		}
		for (int column = 0; column < COLUMNS; column++) {
			addSlot(new Slot(inventory, column, LEFT + column * PITCH, 112, Slot.Section.HOTBAR));
		}
	}

	/** Client side: over an empty container the server fills. */
	public PedestalMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, new SimpleContainer(1));
	}

	@Override
	public boolean stillValid(Player player) {
		return pedestal.stillValid(player);
	}

	/** A quick move does nothing, as in the original. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		return ItemStack.EMPTY;
	}
}
