package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.crop.CropmatronRule;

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
 * The crop-matron's screen: its nine slots (index 0 to 8, the block entity's order) in three
 * columns, fertilizer, hydration cells and weed-ex, each column one row of the block entity and top
 * to bottom from its first slot; then the 27 slots of the player inventory and the 9 of the hotbar.
 * One data slot carries the energy (at most 1000).
 * <p>
 * The slot positions below are where the original sheet, {@code gui/container/cropmatron.png}, draws
 * the slot frames.
 */
public class CropmatronMenu extends AbstractContainerMenu {
	/** Left edge of the fertilizer column; the next columns are {@link #COLUMN_STEP} apart. */
	public static final int FIRST_COLUMN_X = 62;
	public static final int COLUMN_STEP = 36;
	public static final int FIRST_ROW_Y = 20;
	public static final int ROW_STEP = 18;
	public static final int INVENTORY_X = 8;
	public static final int INVENTORY_Y = 84;

	private static final int SLOTS = CropmatronRule.SLOTS;
	private static final int DATA_ENERGY = 0;
	private static final int DATA_COUNT = 1;

	private final Container container;
	private final ContainerData data;

	private CropmatronMenu(int containerId, Inventory inventory, Container container, ContainerData data) {
		super(Ic2Crops.CROPMATRON_MENU, containerId);
		checkContainerSize(container, SLOTS);
		checkContainerDataCount(data, DATA_COUNT);
		this.container = container;
		this.data = data;
		container.startOpen(inventory.player);

		for (int slot = 0; slot < SLOTS; slot++) {
			int column = slot / CropmatronRule.ROW_SLOTS;
			int place = slot % CropmatronRule.ROW_SLOTS;
			addSlot(new RowSlot(container, slot, FIRST_COLUMN_X + column * COLUMN_STEP, FIRST_ROW_Y + place * ROW_STEP));
		}
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
		addDataSlots(data);
	}

	/** A crop-matron slot that takes only its row's item. */
	private static final class RowSlot extends Slot {
		RowSlot(Container container, int slot, int x, int y) {
			super(container, slot, x, y, Section.INPUT);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return CropmatronBlockEntity.acceptsInSlot(getContainerSlot(), stack);
		}
	}

	/** Server side: the menu over a placed crop-matron. */
	public static CropmatronMenu server(int containerId, Inventory inventory, CropmatronBlockEntity matron) {
		ContainerData data = new ContainerData() {
			@Override
			public int get(int index) {
				return index == DATA_ENERGY ? matron.rule().energy() : 0;
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return DATA_COUNT;
			}
		};
		return new CropmatronMenu(containerId, inventory, matron, data);
	}

	/** Client side: built by the menu type, over an empty container and data the server fills. */
	public static CropmatronMenu client(int containerId, Inventory inventory) {
		return new CropmatronMenu(containerId, inventory, new SimpleContainer(SLOTS), new SimpleContainerData(DATA_COUNT));
	}

	public int energy() {
		return data.get(DATA_ENERGY);
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	/** Out of the crop-matron: to the inventory. Into it: fertilizer, a hydration cell or weed-ex to its own row. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		if (slotIndex < SLOTS) {
			if (!moveItemStackTo(stack, SLOTS, slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else {
			int row = rowFor(stack);
			if (row < 0 || !moveItemStackTo(stack, row, row + CropmatronRule.ROW_SLOTS, false)) {
				return ItemStack.EMPTY;
			}
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return moved;
	}

	/** The first slot of the row that takes {@code stack}; -1 for none. */
	private static int rowFor(ItemStack stack) {
		for (CropmatronRule.Row row : CropmatronRule.Row.values()) {
			if (CropmatronBlockEntity.acceptsInSlot(row.first(), stack)) {
				return row.first();
			}
		}
		return -1;
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		container.stopOpen(player);
	}
}
