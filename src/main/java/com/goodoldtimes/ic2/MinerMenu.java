package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.device.MinerRule;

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
 * The miner's screen: the charge, scanner, pipe and drill slots (index 0 to 3, the block entity's
 * own order) at the 1.95b positions, then the 27 slots of the player inventory and the 9 of the
 * hotbar. Two data slots carry the energy and the mining ticker, as 1.95b synced them (the energy
 * can be negative, and both fit in the short the game sends).
 * <p>
 * The slot positions below are drawn by {@code tools/textures/ic2_mining.py} (the same numbers);
 * change both together.
 */
public class MinerMenu extends AbstractContainerMenu {
	public static final int CHARGE_X = 81;
	public static final int CHARGE_Y = 59;
	public static final int SCANNER_X = 117;
	public static final int SCANNER_Y = 22;
	public static final int PIPE_X = 81;
	public static final int PIPE_Y = 22;
	public static final int DRILL_X = 45;
	public static final int DRILL_Y = 22;
	public static final int INVENTORY_X = 8;
	public static final int INVENTORY_Y = 84;

	private static final int MINER_SLOTS = MinerBlockEntity.SLOTS;
	private static final int DATA_ENERGY = 0;
	private static final int DATA_TICKER = 1;
	private static final int DATA_COUNT = 2;
	/** Where shift-click sends an item from the inventory: the first of these slots that takes it. */
	private static final int[] QUICK_MOVE_ORDER = {MinerBlockEntity.DRILL_SLOT, MinerBlockEntity.SCANNER_SLOT, MinerBlockEntity.CHARGE_SLOT,
			MinerBlockEntity.PIPE_SLOT};

	private final Container container;
	private final ContainerData data;

	private MinerMenu(int containerId, Inventory inventory, Container container, ContainerData data) {
		super(Ic2Mining.MINER_MENU, containerId);
		checkContainerSize(container, MINER_SLOTS);
		checkContainerDataCount(data, DATA_COUNT);
		this.container = container;
		this.data = data;
		container.startOpen(inventory.player);

		addSlot(new FilteredSlot(container, MinerBlockEntity.CHARGE_SLOT, CHARGE_X, CHARGE_Y, Slot.Section.FUEL));
		addSlot(new FilteredSlot(container, MinerBlockEntity.SCANNER_SLOT, SCANNER_X, SCANNER_Y, Slot.Section.INPUT));
		addSlot(new FilteredSlot(container, MinerBlockEntity.PIPE_SLOT, PIPE_X, PIPE_Y, Slot.Section.INPUT));
		addSlot(new FilteredSlot(container, MinerBlockEntity.DRILL_SLOT, DRILL_X, DRILL_Y, Slot.Section.INPUT));
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
		addDataSlots(data);
	}

	/** A miner slot that takes only what the block entity takes there. */
	private static final class FilteredSlot extends Slot {
		FilteredSlot(Container container, int slot, int x, int y, Section section) {
			super(container, slot, x, y, section);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return MinerBlockEntity.acceptsInSlot(getContainerSlot(), stack);
		}
	}

	/** Server side: the menu over a placed miner. */
	public static MinerMenu server(int containerId, Inventory inventory, MinerBlockEntity miner) {
		ContainerData data = new ContainerData() {
			@Override
			public int get(int index) {
				return switch (index) {
					case DATA_ENERGY -> miner.rule().energy();
					case DATA_TICKER -> miner.rule().ticker();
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
		return new MinerMenu(containerId, inventory, miner, data);
	}

	/** Client side: built by the menu type, over an empty container and data the server fills. */
	public static MinerMenu client(int containerId, Inventory inventory) {
		return new MinerMenu(containerId, inventory, new SimpleContainer(MINER_SLOTS), new SimpleContainerData(DATA_COUNT));
	}

	public int energy() {
		return data.get(DATA_ENERGY);
	}

	/** The mining ticker; negative while the miner is stuck. */
	public int ticker() {
		return data.get(DATA_TICKER);
	}

	/** The energy gauge, 0 to 1: energy ÷ {@link MinerRule#CAPACITY}, 0 for no or negative energy, capped at 1. */
	public float energyLevel() {
		return energy() <= 0 ? 0.0F : Math.min(1.0F, (float) energy() / MinerRule.CAPACITY);
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	/** Out of the miner: to the inventory. Into it: the first slot of {@link #QUICK_MOVE_ORDER} that takes the item. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		if (slotIndex < MINER_SLOTS) {
			if (!moveItemStackTo(stack, MINER_SLOTS, slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else {
			boolean placed = false;
			for (int target : QUICK_MOVE_ORDER) {
				if (MinerBlockEntity.acceptsInSlot(target, stack)) {
					placed = moveItemStackTo(stack, target, target + 1, false);
					break;
				}
			}
			if (!placed) {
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

	@Override
	public void removed(Player player) {
		super.removed(player);
		container.stopOpen(player);
	}
}
