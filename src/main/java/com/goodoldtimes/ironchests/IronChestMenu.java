package com.goodoldtimes.ironchests;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The chest screen's slots: the chest's own slots first (0 .. slots − 1), then the 27 slots of the
 * player inventory, then the 9 of the hotbar. Every position comes from {@link ChestLayout}.
 */
public class IronChestMenu extends AbstractContainerMenu {
	private static final int PLAYER_INVENTORY_ROWS = 3;
	private static final int ROW_LENGTH = 9;

	private final ChestVariant variant;
	private final Container container;

	private IronChestMenu(ChestVariant variant, int containerId, Inventory inventory, Container container) {
		super(IronChests.menuType(variant), containerId);
		checkContainerSize(container, variant.slots());
		this.variant = variant;
		this.container = container;
		container.startOpen(inventory.player);

		for (int i = 0; i < variant.slots(); i++) {
			addSlot(new Slot(container, i, ChestLayout.chestSlotX(variant, i), ChestLayout.chestSlotY(variant, i), Slot.Section.CONTAINER));
		}
		int left = ChestLayout.playerInventoryLeft(variant);
		for (int row = 0; row < PLAYER_INVENTORY_ROWS; row++) {
			for (int column = 0; column < ROW_LENGTH; column++) {
				addSlot(new Slot(inventory, column + (row + 1) * ROW_LENGTH, left + column * ChestLayout.SLOT_PITCH,
						ChestLayout.playerInventoryRowY(variant, row), Slot.Section.INVENTORY));
			}
		}
		for (int column = 0; column < ROW_LENGTH; column++) {
			addSlot(new Slot(inventory, column, left + column * ChestLayout.SLOT_PITCH, ChestLayout.hotbarY(variant), Slot.Section.HOTBAR));
		}
	}

	/** Server side: the menu over a placed chest. */
	public static IronChestMenu server(ChestVariant variant, int containerId, Inventory inventory, Container chest) {
		return new IronChestMenu(variant, containerId, inventory, chest);
	}

	/** Client side: built by the menu type, over an empty container the server fills. */
	public static IronChestMenu client(ChestVariant variant, int containerId, Inventory inventory) {
		return new IronChestMenu(variant, containerId, inventory, new SimpleContainer(variant.slots()));
	}

	public ChestVariant variant() {
		return variant;
	}

	public Container container() {
		return container;
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		int chestSlots = variant.slots();
		if (slotIndex < chestSlots) {
			// Chest to player: fill from the end, as the vanilla chest does.
			if (!moveItemStackTo(stack, chestSlots, slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else if (!moveItemStackTo(stack, 0, chestSlots, false)) {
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
