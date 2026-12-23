package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.device.TradeRule;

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
 * The trade-o-mat's screen ({@code docs/modpack/industrialcraft-2-pessoais.md} § As telas), one
 * menu type in two shapes chosen by the server when the screen opens and sent with the opening
 * data: the owner's (the two samples, payment and goods, all free to use) and the customer's (the
 * samples as display slots that cannot be taken nor filled, the payment slot and the goods
 * slot). Then the 27 slots of the player inventory and the 9 of the hotbar. Four data slots carry
 * the trade counter and the stock, each split in two 16-bit halves.
 * <p>
 * The slot positions below are where the original sheets, {@code gui/container/trade_o_mat_owner.png}
 * and {@code trade_o_mat_customer.png}, draw the slot frames; the customer's two samples have none.
 */
public class TradeOMatMenu extends AbstractContainerMenu {
	/** The owner's shape: demand, offer, payment and goods, as (x, y) of the item. */
	public static final int[][] OWNER_SLOTS = {{24, 17}, {24, 53}, {80, 17}, {80, 53}};
	/** The customer's shape: demand, offer, payment and goods, as (x, y) of the item. */
	public static final int[][] CUSTOMER_SLOTS = {{50, 19}, {50, 38}, {143, 17}, {143, 53}};
	public static final int INVENTORY_X = 8;
	public static final int INVENTORY_Y = 84;

	private static final int SLOTS = TradeRule.SLOTS;
	private static final int DATA_TRADES_LOW = 0;
	private static final int DATA_TRADES_HIGH = 1;
	private static final int DATA_STOCK_LOW = 2;
	private static final int DATA_STOCK_HIGH = 3;
	private static final int DATA_COUNT = 4;
	private static final int HALF = 16;
	private static final int HALF_MASK = 0xFFFF;

	private final Container container;
	private final ContainerData data;
	private final boolean owner;

	private TradeOMatMenu(int containerId, Inventory inventory, Container container, ContainerData data, boolean owner) {
		super(Ic2Personal.TRADE_O_MAT_MENU, containerId);
		checkContainerSize(container, SLOTS);
		checkContainerDataCount(data, DATA_COUNT);
		this.container = container;
		this.data = data;
		this.owner = owner;
		container.startOpen(inventory.player);

		int[][] at = owner ? OWNER_SLOTS : CUSTOMER_SLOTS;
		for (int slot = 0; slot < SLOTS; slot++) {
			boolean sample = slot == TradeRule.DEMAND || slot == TradeRule.OFFER;
			Slot.Section section = section(slot);
			addSlot(sample && !owner ? new DisplaySlot(container, slot, at[slot][0], at[slot][1], section)
					: new Slot(container, slot, at[slot][0], at[slot][1], section));
		}
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
		addDataSlots(data);
	}

	/** The section of a machine slot: the samples are container slots, the payment an input, the goods a result. */
	private static Slot.Section section(int slot) {
		return switch (slot) {
			case TradeRule.DEMAND, TradeRule.OFFER -> Slot.Section.CONTAINER;
			case TradeRule.GOODS -> Slot.Section.RESULT;
			default -> Slot.Section.INPUT;
		};
	}

	/** A sample seen by a customer: shown, never taken, never filled. */
	private static final class DisplaySlot extends Slot {
		DisplaySlot(Container container, int slot, int x, int y, Section section) {
			super(container, slot, x, y, section);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}

		@Override
		public boolean mayPickup(Player player) {
			return false;
		}
	}

	/** Server side: the menu over a placed machine, in the owner's shape or the customer's. */
	public static TradeOMatMenu server(int containerId, Inventory inventory, TradeOMatBlockEntity machine, boolean owner) {
		ContainerData data = new ContainerData() {
			@Override
			public int get(int index) {
				return switch (index) {
					case DATA_TRADES_LOW -> machine.totalTrades() & HALF_MASK;
					case DATA_TRADES_HIGH -> machine.totalTrades() >>> HALF;
					case DATA_STOCK_LOW -> machine.stock() & HALF_MASK;
					case DATA_STOCK_HIGH -> machine.stock() >>> HALF;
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
		return new TradeOMatMenu(containerId, inventory, machine, data, owner);
	}

	/** Client side: built by the menu type in the shape sent at opening, over an empty container the server fills. */
	public static TradeOMatMenu client(int containerId, Inventory inventory, boolean owner) {
		return new TradeOMatMenu(containerId, inventory, new SimpleContainer(SLOTS), new SimpleContainerData(DATA_COUNT), owner);
	}

	/** Whether this is the owner's shape. */
	public boolean owner() {
		return owner;
	}

	/** Trades the machine has done. */
	public int totalTrades() {
		return (data.get(DATA_TRADES_LOW) & HALF_MASK) | (data.get(DATA_TRADES_HIGH) & HALF_MASK) << HALF;
	}

	/** The offered items in the stocks beside the machine. */
	public int stock() {
		return (data.get(DATA_STOCK_LOW) & HALF_MASK) | (data.get(DATA_STOCK_HIGH) & HALF_MASK) << HALF;
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	/**
	 * Out of the machine: to the inventory (a customer's samples never move). Into it: to the
	 * payment slot.
	 */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem() || !slot.mayPickup(player)) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		if (slotIndex < SLOTS) {
			if (!moveItemStackTo(stack, SLOTS, slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else if (!moveItemStackTo(stack, TradeRule.PAYMENT, TradeRule.PAYMENT + 1, false)) {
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
