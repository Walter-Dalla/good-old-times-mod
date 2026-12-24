package com.goodoldtimes.redpower;

import com.goodoldtimes.redpower.micro.BenchRefillRule;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The project table's screen: the nine grid slots, the result, the 18 stock slots, then the 27 slots of
 * the player inventory and the 9 of the hotbar.
 */
public class ProjectTableMenu extends AbstractContainerMenu {
	public static final int RESULT_SLOT = BenchRefillRule.GRID;
	public static final int STOCK_FIRST = RESULT_SLOT + 1;
	public static final int INVENTORY_FIRST = STOCK_FIRST + BenchRefillRule.STOCK;
	private static final int GRID_SIDE = 3;
	private static final int STOCK_ROWS = 2;
	private static final int GRID_X = 30;
	private static final int GRID_Y = 18;
	private static final int RESULT_X = 124;
	private static final int RESULT_Y = 36;
	private static final int STOCK_X = 8;
	private static final int STOCK_Y = 90;
	private static final int INVENTORY_X = 8;
	private static final int INVENTORY_Y = 140;

	private final Container table;
	private final ResultContainer result = new ResultContainer();

	private ProjectTableMenu(int containerId, Inventory inventory, Container table) {
		super(RedPowerBench.PROJECT_TABLE_MENU, containerId);
		checkContainerSize(table, ProjectTableBlockEntity.SLOTS);
		this.table = table;
		table.startOpen(inventory.player);
		for (int row = 0; row < GRID_SIDE; row++) {
			for (int column = 0; column < GRID_SIDE; column++) {
				addSlot(new Slot(table, column + row * GRID_SIDE, GRID_X + SLOT_SIZE * column, GRID_Y + SLOT_SIZE * row, Slot.Section.INPUT));
			}
		}
		addSlot(new Slot(result, 0, RESULT_X, RESULT_Y, Slot.Section.RESULT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return false;
			}
		});
		for (int row = 0; row < STOCK_ROWS; row++) {
			for (int column = 0; column < SLOTS_PER_ROW; column++) {
				addSlot(new Slot(table, ProjectTableBlockEntity.STOCK_FIRST + column + row * SLOTS_PER_ROW, STOCK_X + SLOT_SIZE * column,
						STOCK_Y + SLOT_SIZE * row, Slot.Section.CONTAINER));
			}
		}
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
	}

	/** Server side: the menu over a placed project table. */
	public static ProjectTableMenu server(int containerId, Inventory inventory, ProjectTableBlockEntity table) {
		return new ProjectTableMenu(containerId, inventory, table);
	}

	/** Client side: built by the menu type, over empty slots the server fills. */
	public static ProjectTableMenu client(int containerId, Inventory inventory) {
		return new ProjectTableMenu(containerId, inventory, new SimpleContainer(ProjectTableBlockEntity.SLOTS));
	}

	@Override
	public boolean stillValid(Player player) {
		return table.stillValid(player);
	}

	/** The grid and the player's items go to the stock, the stock to the player, the hotbar from its end first. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem() || slotIndex == RESULT_SLOT) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		boolean fromStock = slotIndex >= STOCK_FIRST && slotIndex < INVENTORY_FIRST;
		boolean done = fromStock
				? moveItemStackTo(stack, INVENTORY_FIRST, slots.size(), true)
				: moveItemStackTo(stack, STOCK_FIRST, INVENTORY_FIRST, false);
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
		table.stopOpen(player);
	}
}
