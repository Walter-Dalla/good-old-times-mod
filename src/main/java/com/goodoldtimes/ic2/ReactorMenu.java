package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.reactor.ReactorGrid;
import com.goodoldtimes.ic2.reactor.ReactorRule;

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
 * The reactor's screen slots: the grid columns of the size the reactor had when the screen opened
 * (it reaches the client with the opening data), centred, 6 rows each, then the 27 slots of the
 * player inventory and the 9 of the hotbar. A grid slot takes only reactor parts, and only while
 * its column is still within the reactor's current size. Four data slots carry the output, the
 * hull heat in two 16-bit halves and the current size. The screen draws neither output nor heat
 * (nor did 1.2.5's), but the 1.2.5 container synced both to the client all the same; they stay
 * here as the open reactor's read-out, part of the menu's contract for the heat effects to come.
 * <p>
 * The positions are those of {@code tools/textures/ic2_reactor.py} ({@code GRID_TOP},
 * {@code GRID_CENTRE}, {@code INVENTORY_TOP}), which draws the frames: change both together.
 */
public class ReactorMenu extends AbstractContainerMenu {
	/** The grid is centred on x = 98: its left edge is 89 − 9 × size. */
	private static final int GRID_CENTRE = 89;
	private static final int GRID_TOP = 18;
	private static final int SLOT_PITCH = 18;
	private static final int INVENTORY_X = 8;
	private static final int INVENTORY_TOP = 140;
	private static final int DATA_OUTPUT = 0;
	private static final int DATA_HEAT_LOW = 1;
	private static final int DATA_HEAT_HIGH = 2;
	private static final int DATA_SIZE = 3;
	private static final int DATA_COUNT = 4;
	private static final int HALF = 16;
	private static final int HALF_MASK = 0xFFFF;

	private final Container container;
	private final ContainerData data;
	private final int layoutSize;
	private final int gridSlots;

	private ReactorMenu(int containerId, Inventory inventory, Container container, ContainerData data, int layoutSize) {
		super(Ic2Reactor.REACTOR_MENU, containerId);
		checkContainerSize(container, ReactorBlockEntity.SLOTS);
		checkContainerDataCount(data, DATA_COUNT);
		this.container = container;
		this.data = data;
		this.layoutSize = Math.clamp(layoutSize, ReactorRule.MIN_SIZE, ReactorRule.MAX_SIZE);
		container.startOpen(inventory.player);

		int left = GRID_CENTRE - SLOT_PITCH / 2 * this.layoutSize;
		int count = 0;
		for (int slot = 0; slot < ReactorBlockEntity.SLOTS; slot++) {
			int column = slot % ReactorGrid.COLUMNS;
			if (column < this.layoutSize) {
				addSlot(new GridSlot(container, slot, left + SLOT_PITCH * column, GRID_TOP + SLOT_PITCH * (slot / ReactorGrid.COLUMNS)));
				count++;
			}
		}
		this.gridSlots = count;
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_TOP);
		addDataSlots(data);
	}

	/** Server side: the menu over a placed reactor, laid out by its size now. */
	public static ReactorMenu server(int containerId, Inventory inventory, ReactorBlockEntity reactor) {
		ContainerData data = new ContainerData() {
			@Override
			public int get(int index) {
				return switch (index) {
					case DATA_OUTPUT -> reactor.output();
					case DATA_HEAT_LOW -> reactor.heat() & HALF_MASK;
					case DATA_HEAT_HIGH -> reactor.heat() >>> HALF;
					case DATA_SIZE -> reactor.size();
					default -> 0;
				};
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return DATA_COUNT;
			}
		};
		return new ReactorMenu(containerId, inventory, reactor, data, reactor.size());
	}

	/** Client side: built by the menu type from the size sent at opening, over an empty container the server fills. */
	public static ReactorMenu client(int containerId, Inventory inventory, int size) {
		return new ReactorMenu(containerId, inventory, new SimpleContainer(ReactorBlockEntity.SLOTS), new SimpleContainerData(DATA_COUNT), size);
	}

	/** Columns laid out on the screen: the reactor's size when it opened. */
	public int layoutSize() {
		return layoutSize;
	}

	/** EU per tick the reactor sends out. */
	public int output() {
		return data.get(DATA_OUTPUT);
	}

	/** Hull heat, put back together from its two halves. */
	public int heat() {
		return data.get(DATA_HEAT_LOW) & HALF_MASK | (data.get(DATA_HEAT_HIGH) & HALF_MASK) << HALF;
	}

	/** The reactor's size now. */
	public int size() {
		return data.get(DATA_SIZE);
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	/** Out of the grid: to the inventory. Into it: a reactor part, to the first grid slot that takes it. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		if (slotIndex < gridSlots) {
			if (!moveItemStackTo(stack, gridSlots, slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else if (!moveItemStackTo(stack, 0, gridSlots, false)) {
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

	/** A grid slot: reactor parts only, and only while its column is within the reactor's current size. */
	private final class GridSlot extends Slot {
		private final int column;

		GridSlot(Container container, int slot, int x, int y) {
			super(container, slot, x, y, Slot.Section.CONTAINER);
			this.column = slot % ReactorGrid.COLUMNS;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return column < size() && Ic2Reactor.partOf(stack) != null;
		}
	}
}
