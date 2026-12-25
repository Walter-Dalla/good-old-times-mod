package com.goodoldtimes.ee2;

import com.goodoldtimes.ee2.machine.CondenserRule;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The target of the energy condenser, its other 91 slots, the 27 of the player's inventory and the 9 of the hotbar. */
public class CondenserMenu extends AbstractContainerMenu {
	/** Length of the full bar, in pixels. */
	public static final int PROGRESS_FULL = 102;
	static final int PROGRESS = 0;
	/** The EMC travels in two halves, because a value of the menu is sent in 16 bits. */
	static final int EMC_LOW = 1;
	static final int EMC_HIGH = 2;
	static final int DATA_COUNT = 3;
	static final int HALF_BITS = 16;
	static final int HALF_MASK = 0xFFFF;

	private static final int PITCH = 18;
	private static final int LEFT = 12;
	private static final int COLUMNS = 13;
	private static final int PLAYER_LEFT = 48;
	private static final int PLAYER_COLUMNS = 9;
	private static final int PLAYER_ROWS = 3;

	private final Container condenser;
	private final ContainerData data;

	public CondenserMenu(int containerId, Inventory inventory, Container condenser, ContainerData data) {
		super(Ee2Machines.CONDENSER_MENU, containerId);
		checkContainerSize(condenser, CondenserRule.SLOTS);
		checkContainerDataCount(data, DATA_COUNT);
		this.condenser = condenser;
		this.data = data;
		condenser.startOpen(inventory.player);

		addSlot(new Slot(condenser, CondenserRule.TARGET, LEFT, 6, Slot.Section.CONTAINER));
		for (int i = 0; i < CondenserRule.SLOTS - CondenserRule.FIRST; i++) {
			addSlot(new Slot(condenser, CondenserRule.FIRST + i, LEFT + i % COLUMNS * PITCH, 26 + i / COLUMNS * PITCH, Slot.Section.CONTAINER));
		}
		for (int row = 0; row < PLAYER_ROWS; row++) {
			for (int column = 0; column < PLAYER_COLUMNS; column++) {
				addSlot(new Slot(inventory, column + (row + 1) * PLAYER_COLUMNS, PLAYER_LEFT + column * PITCH, 154 + row * PITCH, Slot.Section.INVENTORY));
			}
		}
		for (int column = 0; column < PLAYER_COLUMNS; column++) {
			addSlot(new Slot(inventory, column, PLAYER_LEFT + column * PITCH, 212, Slot.Section.HOTBAR));
		}
		addDataSlots(data);
	}

	/** Client side: over an empty container the server fills. */
	public CondenserMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, new SimpleContainer(CondenserRule.SLOTS), new SimpleContainerData(DATA_COUNT));
	}

	Container condenser() {
		return condenser;
	}

	/** Length of the bar, 0 to {@link #PROGRESS_FULL}. */
	public int progress() {
		return data.get(PROGRESS);
	}

	/** The whole EMC stored. */
	public int emc() {
		return (data.get(EMC_HIGH) & HALF_MASK) << HALF_BITS | data.get(EMC_LOW) & HALF_MASK;
	}

	@Override
	public boolean stillValid(Player player) {
		return condenser.stillValid(player);
	}

	/**
	 * Between the content and the player, from the first slot on; the target does not move. As in the original, whose
	 * ranges end one slot too soon, it never fills the last slot of the content nor the last of the hotbar.
	 */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem() || slotIndex == CondenserRule.TARGET) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		boolean moved = slotIndex < CondenserRule.SLOTS
				? moveItemStackTo(stack, CondenserRule.SLOTS, slots.size() - 1, false)
				: moveItemStackTo(stack, CondenserRule.FIRST, CondenserRule.SLOTS - 1, false);
		if (!moved) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return before;
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		condenser.stopOpen(player);
	}
}
