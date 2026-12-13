package com.goodoldtimes.buildcraft;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/**
 * The screen slots of the refinery, menu type {@code good-old-times:refinery}: the 27 slots of the
 * player inventory and the 9 of the hotbar, on a panel 176 x 208.
 */
public class RefineryMenu extends AbstractContainerMenu {
	public static final int INVENTORY_X = 8;
	public static final int INVENTORY_Y = 123;
	public static final int HOTBAR_Y = 181;

	/** The refinery on the server; null on the client. */
	private final @Nullable RefineryBlockEntity refinery;

	private RefineryMenu(int containerId, Inventory inventory, @Nullable RefineryBlockEntity refinery) {
		super(BuildCraftFactoryMachines.refineryMenu(), containerId);
		this.refinery = refinery;
		addInventoryExtendedSlots(inventory, INVENTORY_X, INVENTORY_Y);
		addInventoryHotbarSlots(inventory, INVENTORY_X, HOTBAR_Y);
	}

	/** Server side: the menu over a placed refinery. */
	public static RefineryMenu server(int containerId, Inventory inventory, RefineryBlockEntity refinery) {
		return new RefineryMenu(containerId, inventory, refinery);
	}

	/** Client side: built by the menu type. */
	public static RefineryMenu client(int containerId, Inventory inventory) {
		return new RefineryMenu(containerId, inventory, null);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		return refinery == null || Container.stillValidBlockEntity(refinery, player);
	}
}
