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
 * The screen slots of the assembly table, menu type {@code good-old-times:assembly_table}, at the
 * places of the 3.1.5 panel (176 x 207): the table's 12 slots in four rows of three, then the 27
 * slots of the player inventory and the 9 of the hotbar. One data slot carries the completion,
 * 0 to {@link #COMPLETION_MAX}.
 * <p>
 * A click on a potential output is a menu button whose id is the output's index in
 * {@link AssemblyTableBlockEntity#potentialOutputs()}: it plans the output, or cancels it when
 * planned. The screen reads the potential outputs, the plan and the current recipe from the table
 * the opening data names ({@link #table()}), as its update tag left them.
 */
public class AssemblyTableMenu extends AbstractContainerMenu {
	public static final int TABLE_FIRST = 0;
	public static final int INVENTORY_FIRST = TABLE_FIRST + AssemblyTableBlockEntity.SLOTS;
	public static final int HOTBAR_FIRST = INVENTORY_FIRST + 27;
	public static final int SLOT_COUNT = HOTBAR_FIRST + 9;
	public static final int TABLE_COLUMNS = 3;
	public static final int TABLE_X = 8;
	public static final int TABLE_Y = 36;
	public static final int SLOT_PITCH = 18;
	public static final int INVENTORY_X = 8;
	public static final int INVENTORY_Y = 123;
	public static final int HOTBAR_Y = 181;
	/** The completion's data slot value when the energy reached the current recipe's. */
	public static final int COMPLETION_MAX = 1000;
	/** Index of the completion among the data slots. */
	public static final int DATA_COMPLETION = 0;

	/** The table: on the server the one opened, on the client the one at the opening position (null if not loaded). */
	private final @Nullable AssemblyTableBlockEntity table;
	private final boolean server;
	private final Container container;
	private final ContainerData data;

	private AssemblyTableMenu(int containerId, Inventory inventory, Container container, ContainerData data,
			@Nullable AssemblyTableBlockEntity table, boolean server) {
		super(BuildCraftSilicon.assemblyTableMenu(), containerId);
		checkContainerSize(container, AssemblyTableBlockEntity.SLOTS);
		checkContainerDataCount(data, 1);
		this.table = table;
		this.server = server;
		this.container = container;
		this.data = data;
		for (int i = 0; i < AssemblyTableBlockEntity.SLOTS; i++) {
			addSlot(new Slot(container, i, TABLE_X + i % TABLE_COLUMNS * SLOT_PITCH, TABLE_Y + i / TABLE_COLUMNS * SLOT_PITCH,
					Slot.Section.CONTAINER));
		}
		addInventoryExtendedSlots(inventory, INVENTORY_X, INVENTORY_Y);
		addInventoryHotbarSlots(inventory, INVENTORY_X, HOTBAR_Y);
		addDataSlots(data);
	}

	/** Server side: the menu over a placed table. */
	public static AssemblyTableMenu server(int containerId, Inventory inventory, AssemblyTableBlockEntity table) {
		ContainerData data = new ContainerData() {
			@Override
			public int get(int index) {
				return (int) table.completionRatio(COMPLETION_MAX);
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return 1;
			}
		};
		return new AssemblyTableMenu(containerId, inventory, table, data, table, true);
	}

	/** Client side: built by the menu type with the table's position. */
	public static AssemblyTableMenu client(int containerId, Inventory inventory, BlockPos pos) {
		AssemblyTableBlockEntity table = inventory.player.level().getBlockEntity(pos) instanceof AssemblyTableBlockEntity found ? found : null;
		return new AssemblyTableMenu(containerId, inventory, new SimpleContainer(AssemblyTableBlockEntity.SLOTS),
				new SimpleContainerData(1), table, false);
	}

	/** The table, for the screen to read its potential outputs, plan and current recipe; null when not loaded. */
	public @Nullable AssemblyTableBlockEntity table() {
		return table;
	}

	/** The completion as last synced, 0 to {@link #COMPLETION_MAX}. */
	public int completion() {
		return data.get(DATA_COMPLETION);
	}

	/**
	 * Plans or cancels the potential output at {@code id}. On the client it only says whether the
	 * click names an output, so the click goes on to the server.
	 */
	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (table == null) {
			return false;
		}
		if (!server) {
			return id >= 0 && id < table.potentialOutputs().size();
		}
		return table.toggle(id);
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
