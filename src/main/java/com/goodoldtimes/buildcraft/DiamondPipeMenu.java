package com.goodoldtimes.buildcraft;

import com.goodoldtimes.buildcraft.transport.DiamondFilter;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The screen slots of the diamond pipe, menu type {@code good-old-times:diamond_transport_pipe}:
 * the 54 filter slots (indexes 0 to 53, six rows of nine, one row per face in the order down, up,
 * north, south, west, east), then the 27 slots of the player inventory and the 9 of the hotbar.
 * <p>
 * The filter slots are ghosts, decided here on the server: a click with a stack in the cursor
 * stores a copy of one item and leaves the cursor as it is; a click with an empty cursor clears the
 * slot; nothing is ever taken out and shift-click moves nothing.
 * <p>
 * The slot positions are also drawn by {@code tools/textures/buildcraft_transport.py}
 * ({@code FILTER_SLOTS}, {@code INVENTORY}, {@code HOTBAR_Y}): change both places together.
 */
public class DiamondPipeMenu extends AbstractContainerMenu {
	/** The first filter slot, top left. */
	public static final int FILTER_X = 8;
	public static final int FILTER_Y = 18;
	/** Distance between two slots. */
	public static final int SLOT_PITCH = 18;
	public static final int INVENTORY_X = 8;
	public static final int INVENTORY_Y = 140;
	public static final int HOTBAR_Y = 198;
	/** The filter slots, all six rows. */
	public static final int FILTER_SLOTS = DiamondFilter.SIZE;

	private final Container filter;

	private DiamondPipeMenu(int containerId, Inventory inventory, Container filter) {
		super(BuildCraftTransport.diamondPipeMenu(), containerId);
		checkContainerSize(filter, FILTER_SLOTS);
		this.filter = filter;
		filter.startOpen(inventory.player);
		for (int row = 0; row < FILTER_SLOTS / DiamondFilter.ROW; row++) {
			for (int column = 0; column < DiamondFilter.ROW; column++) {
				addSlot(new GhostSlot(filter, row * DiamondFilter.ROW + column, FILTER_X + column * SLOT_PITCH, FILTER_Y + row * SLOT_PITCH));
			}
		}
		addInventoryExtendedSlots(inventory, INVENTORY_X, INVENTORY_Y);
		addInventoryHotbarSlots(inventory, INVENTORY_X, HOTBAR_Y);
	}

	/** Server side: the menu over a placed diamond pipe's filter. */
	public static DiamondPipeMenu server(int containerId, Inventory inventory, Container filter) {
		return new DiamondPipeMenu(containerId, inventory, filter);
	}

	/** Client side: built by the menu type, over empty slots the server fills. */
	public static DiamondPipeMenu client(int containerId, Inventory inventory) {
		return new DiamondPipeMenu(containerId, inventory, new SimpleContainer(FILTER_SLOTS));
	}

	/** A click on a filter slot sets or clears its ghost; any other slot works as usual. */
	@Override
	public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
		if (slotIndex >= 0 && slotIndex < FILTER_SLOTS) {
			if (input == ContainerInput.PICKUP) {
				ItemStack carried = getCarried();
				filter.setItem(slotIndex, carried.isEmpty() ? ItemStack.EMPTY : carried.copyWithCount(1));
				broadcastChanges();
			}
			return;
		}
		super.clicked(slotIndex, button, input, player);
	}

	/** Shift-click moves nothing, from or to the filter. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		return filter.stillValid(player);
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		filter.stopOpen(player);
	}

	/** A filter slot: nothing is placed in it or taken from it by the usual moves. */
	private static final class GhostSlot extends Slot {
		GhostSlot(Container container, int index, int x, int y) {
			super(container, index, x, y, Slot.Section.CONTAINER);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}

		@Override
		public boolean mayPickup(Player player) {
			return false;
		}
	}
}
