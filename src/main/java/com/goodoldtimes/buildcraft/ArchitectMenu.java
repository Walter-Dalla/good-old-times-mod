package com.goodoldtimes.buildcraft;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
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
 * The screen slots of the architect table, menu type {@code good-old-times:architect_table}, at the
 * places of the 3.1.5 panel (175 x 225): slot 0 (blank item) and slot 1 (written item), then the 27
 * slots of the player inventory and the 9 of the hotbar. One data slot carries the ticks computed,
 * 0 to {@link ArchitectBlockEntity#COMPUTING_TICKS}. The name typed on the screen reaches the
 * server through {@link BuildCraftBlueprints.BlueprintNamePayload}; the screen reads the current
 * name from the table at the opening position ({@link #table()}).
 */
public class ArchitectMenu extends AbstractContainerMenu {
	public static final int TABLE_FIRST = 0;
	public static final int INVENTORY_FIRST = TABLE_FIRST + ArchitectBlockEntity.SLOTS;
	public static final int HOTBAR_FIRST = INVENTORY_FIRST + 27;
	public static final int SLOT_COUNT = HOTBAR_FIRST + 9;
	public static final int INPUT_X = 55;
	public static final int OUTPUT_X = 114;
	public static final int TABLE_Y = 35;
	public static final int INVENTORY_X = 8;
	public static final int INVENTORY_Y = 84;
	public static final int HOTBAR_Y = 142;
	/** Index of the ticks computed among the data slots. */
	public static final int DATA_PROGRESS = 0;

	/** The table: on the server the one opened, on the client the one at the opening position (null if not loaded). */
	private final @Nullable ArchitectBlockEntity table;
	private final Container container;
	private final ContainerData data;

	private ArchitectMenu(int containerId, Inventory inventory, Container container, ContainerData data, @Nullable ArchitectBlockEntity table) {
		super(BuildCraftBlueprints.architectTableMenu(), containerId);
		checkContainerSize(container, ArchitectBlockEntity.SLOTS);
		checkContainerDataCount(data, 1);
		this.table = table;
		this.container = container;
		this.data = data;
		addSlot(new Slot(container, ArchitectBlockEntity.INPUT_SLOT, INPUT_X, TABLE_Y, Slot.Section.CONTAINER));
		addSlot(new Slot(container, ArchitectBlockEntity.OUTPUT_SLOT, OUTPUT_X, TABLE_Y, Slot.Section.CONTAINER));
		addInventoryExtendedSlots(inventory, INVENTORY_X, INVENTORY_Y);
		addInventoryHotbarSlots(inventory, INVENTORY_X, HOTBAR_Y);
		addDataSlots(data);
	}

	/** Server side: the menu over a placed table. */
	public static ArchitectMenu server(int containerId, Inventory inventory, ArchitectBlockEntity table) {
		ContainerData data = new ContainerData() {
			@Override
			public int get(int index) {
				return table.computingTime();
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return 1;
			}
		};
		return new ArchitectMenu(containerId, inventory, table, data, table);
	}

	/** Client side: built by the menu type with the table's position. */
	public static ArchitectMenu client(int containerId, Inventory inventory, BlockPos pos) {
		ArchitectBlockEntity table = inventory.player.level().getBlockEntity(pos) instanceof ArchitectBlockEntity found ? found : null;
		return new ArchitectMenu(containerId, inventory, new SimpleContainer(ArchitectBlockEntity.SLOTS), new SimpleContainerData(1), table);
	}

	/** The table, for the screen to read the current name; null when not loaded. */
	public @Nullable ArchitectBlockEntity table() {
		return table;
	}

	/** Ticks computed as last synced, 0 to {@link ArchitectBlockEntity#COMPUTING_TICKS}. */
	public int progress() {
		return data.get(DATA_PROGRESS);
	}

	/** Server side: the name typed on this screen goes to the table. */
	void acceptName(String name) {
		if (table != null) {
			table.setName(name);
		}
	}

	/** Shift-click: the table to the inventory, the inventory into the table. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		boolean moved = slotIndex < INVENTORY_FIRST
				? moveItemStackTo(stack, INVENTORY_FIRST, SLOT_COUNT, true)
				: moveItemStackTo(stack, TABLE_FIRST, INVENTORY_FIRST, false);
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
		return container.stillValid(player);
	}
}
