package com.goodoldtimes.buildcraft;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.factory.AutoWorkbenchRule;

import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The screen slots of the automatic crafting table, menu type {@code good-old-times:auto_workbench}:
 * slot 0 is the result, slots 1 to 9 the pattern grid row by row, then the 27 slots of the player
 * inventory and the 9 of the hotbar.
 * <p>
 * The result slot shows what the grid crafts now and takes no item; taking it crafts once by hand
 * (one item of every grid slot). It is worked out again around every click and, on the server,
 * every tick the screen is open.
 */
public class AutoWorkbenchMenu extends AbstractContainerMenu {
	public static final int RESULT_SLOT = 0;
	public static final int GRID_FIRST = 1;
	public static final int INVENTORY_FIRST = GRID_FIRST + AutoWorkbenchRule.SLOTS;
	public static final int HOTBAR_FIRST = INVENTORY_FIRST + 27;
	public static final int SLOT_COUNT = HOTBAR_FIRST + 9;
	public static final int RESULT_X = 124;
	public static final int RESULT_Y = 35;
	/** The first grid slot, top left. */
	public static final int GRID_X = 30;
	public static final int GRID_Y = 17;
	/** Distance between two slots. */
	public static final int SLOT_PITCH = 18;
	public static final int INVENTORY_X = 8;
	public static final int INVENTORY_Y = 84;
	public static final int HOTBAR_Y = 142;

	/** The table on the server; null on the client, where the server sends the result. */
	private final @Nullable AutoWorkbenchBlockEntity table;
	private final Container grid;
	private final ResultContainer result = new ResultContainer();

	private AutoWorkbenchMenu(int containerId, Inventory inventory, Container grid, @Nullable AutoWorkbenchBlockEntity table) {
		super(BuildCraftFactoryMachines.autoWorkbenchMenu(), containerId);
		checkContainerSize(grid, AutoWorkbenchRule.SLOTS);
		this.table = table;
		this.grid = grid;
		addSlot(new ResultSlot(result, RESULT_X, RESULT_Y));
		for (int row = 0; row < AutoWorkbenchBlockEntity.GRID_SIDE; row++) {
			for (int column = 0; column < AutoWorkbenchBlockEntity.GRID_SIDE; column++) {
				addSlot(new Slot(grid, row * AutoWorkbenchBlockEntity.GRID_SIDE + column, GRID_X + column * SLOT_PITCH,
						GRID_Y + row * SLOT_PITCH, Slot.Section.INPUT));
			}
		}
		addInventoryExtendedSlots(inventory, INVENTORY_X, INVENTORY_Y);
		addInventoryHotbarSlots(inventory, INVENTORY_X, HOTBAR_Y);
		refreshResult();
	}

	/** Server side: the menu over a placed table. */
	public static AutoWorkbenchMenu server(int containerId, Inventory inventory, AutoWorkbenchBlockEntity table) {
		return new AutoWorkbenchMenu(containerId, inventory, table.grid(), table);
	}

	/** Client side: built by the menu type, over empty slots the server fills. */
	public static AutoWorkbenchMenu client(int containerId, Inventory inventory) {
		return new AutoWorkbenchMenu(containerId, inventory, new SimpleContainer(AutoWorkbenchRule.SLOTS), null);
	}

	/** Puts what the grid crafts now in the result slot (server side). */
	private void refreshResult() {
		if (table != null) {
			result.setItem(0, table.preview());
		}
	}

	@Override
	public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
		refreshResult();
		super.clicked(slotIndex, button, input, player);
		refreshResult();
	}

	@Override
	public void broadcastChanges() {
		refreshResult();
		super.broadcastChanges();
	}

	/**
	 * Shift-click: the result to the player (hotbar first, from its end), the inventory rows to the
	 * hotbar, the hotbar to the rows, the grid to the player.
	 */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		boolean moved;
		if (slotIndex == RESULT_SLOT) {
			moved = moveItemStackTo(stack, INVENTORY_FIRST, SLOT_COUNT, true);
		} else if (slotIndex >= INVENTORY_FIRST && slotIndex < HOTBAR_FIRST) {
			moved = moveItemStackTo(stack, HOTBAR_FIRST, SLOT_COUNT, false);
		} else if (slotIndex >= HOTBAR_FIRST) {
			moved = moveItemStackTo(stack, INVENTORY_FIRST, HOTBAR_FIRST, false);
		} else {
			moved = moveItemStackTo(stack, INVENTORY_FIRST, SLOT_COUNT, false);
		}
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
		if (slotIndex == RESULT_SLOT && table != null && !stack.isEmpty()) {
			// The craft happened but the inventory took only part of it: the rest falls at the player.
			player.drop(stack, false, Prediction.SERVER_ONLY);
		}
		return before;
	}

	@Override
	public boolean stillValid(Player player) {
		return grid.stillValid(player);
	}

	/** The result: nothing is placed in it; taking it crafts once by hand and shows the next result. */
	private final class ResultSlot extends Slot {
		ResultSlot(Container container, int x, int y) {
			super(container, 0, x, y, Slot.Section.RESULT);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}

		@Override
		public void onTake(Player player, ItemStack stack) {
			if (table != null) {
				table.craftByHand();
			}
			refreshResult();
			super.onTake(player, stack);
		}
	}
}
