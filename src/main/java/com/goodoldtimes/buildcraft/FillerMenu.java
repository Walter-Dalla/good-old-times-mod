package com.goodoldtimes.buildcraft;

import com.goodoldtimes.buildcraft.builders.FillerRule;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The screen slots of the filler, menu type {@code good-old-times:filler}: slots 0 to 8 the pattern
 * grid row by row, 9 to 35 the materials, then the 27 slots of the player inventory and the 9 of the
 * hotbar, where the 3.1.5 screen had them.
 */
public class FillerMenu extends AbstractContainerMenu {
	public static final int INVENTORY_FIRST = FillerRule.SLOTS;
	public static final int HOTBAR_FIRST = INVENTORY_FIRST + 27;
	public static final int SLOT_COUNT = HOTBAR_FIRST + 9;
	/** The first grid slot, top left. */
	public static final int GRID_X = 31;
	public static final int GRID_Y = 16;
	/** The first material slot, top left. */
	public static final int MATERIALS_X = 8;
	public static final int MATERIALS_Y = 85;
	/** Distance between two slots. */
	public static final int SLOT_PITCH = 18;
	public static final int INVENTORY_X = 8;
	public static final int INVENTORY_Y = 153;
	public static final int HOTBAR_Y = 211;

	private final Container filler;

	private FillerMenu(int containerId, Inventory inventory, Container filler) {
		super(BuildCraftBuilders.fillerMenu(), containerId);
		checkContainerSize(filler, FillerRule.SLOTS);
		this.filler = filler;
		for (int row = 0; row < 3; row++) {
			for (int column = 0; column < 3; column++) {
				addSlot(new Slot(filler, row * 3 + column, GRID_X + column * SLOT_PITCH, GRID_Y + row * SLOT_PITCH, Slot.Section.INPUT));
			}
		}
		for (int row = 0; row < 3; row++) {
			for (int column = 0; column < 9; column++) {
				addSlot(new Slot(filler, FillerRule.FIRST_MATERIAL_SLOT + row * 9 + column, MATERIALS_X + column * SLOT_PITCH,
						MATERIALS_Y + row * SLOT_PITCH, Slot.Section.CONTAINER));
			}
		}
		addInventoryExtendedSlots(inventory, INVENTORY_X, INVENTORY_Y);
		addInventoryHotbarSlots(inventory, INVENTORY_X, HOTBAR_Y);
	}

	/** Server side: the menu over a placed filler. */
	public static FillerMenu server(int containerId, Inventory inventory, FillerBlockEntity filler) {
		return new FillerMenu(containerId, inventory, filler);
	}

	/** Client side: built by the menu type, over empty slots the server fills. */
	public static FillerMenu client(int containerId, Inventory inventory) {
		return new FillerMenu(containerId, inventory, new SimpleContainer(FillerRule.SLOTS));
	}

	/** Shift-click: the filler's slots to the player; the player's to the materials. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		boolean moved = slotIndex < INVENTORY_FIRST ? moveItemStackTo(stack, INVENTORY_FIRST, SLOT_COUNT, true)
				: moveItemStackTo(stack, FillerRule.FIRST_MATERIAL_SLOT, INVENTORY_FIRST, false);
		if (!moved) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		if (stack.getCount() == before.getCount()) {
			return ItemStack.EMPTY;
		}
		slot.onTake(player, stack);
		return before;
	}

	@Override
	public boolean stillValid(Player player) {
		return filler.stillValid(player);
	}
}
