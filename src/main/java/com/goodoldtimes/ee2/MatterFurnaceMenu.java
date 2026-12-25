package com.goodoldtimes.ee2;

import com.goodoldtimes.ee2.machine.FurnaceLevel;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The slots of a matter furnace in its own order, then the 27 of the player's inventory and the 9 of the hotbar. */
public class MatterFurnaceMenu extends AbstractContainerMenu {
	/** Which furnace it is, sent when the menu opens. */
	static final StreamCodec<ByteBuf, FurnaceLevel> LEVEL_CODEC = ByteBufCodecs.BOOL
			.map(red -> red ? FurnaceLevel.RED_MATTER : FurnaceLevel.DARK_MATTER, level -> level == FurnaceLevel.RED_MATTER);
	/** Length of the full arrow and height of the full flame, in pixels. */
	public static final int ARROW_FULL = 24;
	public static final int FLAME_FULL = 12;
	static final int ARROW = 0;
	static final int FLAME = 1;
	static final int BURNING = 2;
	static final int DATA_COUNT = 3;

	private static final int PITCH = 18;
	/** Slots in a column of the waiting inputs and of the stored outputs. */
	private static final int COLUMN = 4;
	private static final int STORE_TOP = 8;
	private static final int PLAYER_COLUMNS = 9;
	private static final int PLAYER_ROWS = 3;

	private final Container furnace;
	private final ContainerData data;
	private final FurnaceLevel level;

	public MatterFurnaceMenu(int containerId, Inventory inventory, Container furnace, ContainerData data, FurnaceLevel level) {
		super(Ee2Machines.MATTER_FURNACE_MENU, containerId);
		checkContainerSize(furnace, level.slots());
		checkContainerDataCount(data, DATA_COUNT);
		this.furnace = furnace;
		this.data = data;
		this.level = level;

		boolean red = level == FurnaceLevel.RED_MATTER;
		int workX = red ? 65 : 49;
		addMachineSlot(0, workX, 53);
		addMachineSlot(level.firstInput(), workX, 17);
		addStore(level.firstInput() + 1, level.lastInput(), red ? 11 : 13);
		addMachineSlot(level.firstOutput(), red ? 125 : 109, 35);
		addStore(level.firstOutput() + 1, level.lastOutput(), red ? 147 : 131);
		int left = red ? 24 : 8;
		for (int row = 0; row < PLAYER_ROWS; row++) {
			for (int column = 0; column < PLAYER_COLUMNS; column++) {
				addSlot(new Slot(inventory, column + (row + 1) * PLAYER_COLUMNS, left + column * PITCH, 84 + row * PITCH, Slot.Section.INVENTORY));
			}
		}
		for (int column = 0; column < PLAYER_COLUMNS; column++) {
			addSlot(new Slot(inventory, column, left + column * PITCH, 142, Slot.Section.HOTBAR));
		}
		addDataSlots(data);
	}

	/** Client side: over an empty container the server fills. */
	static MatterFurnaceMenu client(int containerId, Inventory inventory, FurnaceLevel level) {
		return new MatterFurnaceMenu(containerId, inventory, new SimpleContainer(level.slots()), new SimpleContainerData(DATA_COUNT), level);
	}

	private void addMachineSlot(int index, int x, int y) {
		addSlot(new Slot(furnace, index, x, y, Slot.Section.CONTAINER));
	}

	/** Column by column. */
	private void addStore(int first, int last, int left) {
		for (int i = 0; i <= last - first; i++) {
			addMachineSlot(first + i, left + i / COLUMN * PITCH, STORE_TOP + i % COLUMN * PITCH);
		}
	}

	public FurnaceLevel level() {
		return level;
	}

	/** Length of the arrow, 0 to {@link #ARROW_FULL}. */
	public int arrow() {
		return data.get(ARROW);
	}

	/** Height of the flame, 0 to {@link #FLAME_FULL}. */
	public int flame() {
		return data.get(FLAME);
	}

	public boolean isBurning() {
		return data.get(BURNING) != 0;
	}

	@Override
	public boolean stillValid(Player player) {
		return furnace.stillValid(player);
	}

	/**
	 * The ranges are the original's, which end one slot too soon: the last input and the last slot of the hotbar are
	 * never filled, and a fuel of the player's does not move at all. Only products fill the player's slots from the end.
	 */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		int inventory = level.slots();
		int last = inventory + PLAYER_ROWS * PLAYER_COLUMNS - 1;
		int end = slots.size() - 1;
		// The last slot of the inventory goes with the hotbar in the dark matter furnace, whose last slot is left out;
		// in the red one it goes with neither, and the hotbar is whole.
		int shift = level == FurnaceLevel.RED_MATTER ? 1 : 0;
		boolean fromHotbar = slotIndex >= last + shift && slotIndex < end + shift;
		boolean moved;
		if (slotIndex >= level.firstOutput() && slotIndex <= level.lastOutput()) {
			moved = moveItemStackTo(stack, inventory, end, true);
		} else if (slotIndex >= inventory && slotIndex < last || fromHotbar) {
			moved = !MatterFurnaceBlockEntity.isFuel(level, stack) && moveItemStackTo(stack, level.firstInput(), level.lastInput(), false);
			if (moved && !stack.isEmpty()) {
				moved = fromHotbar ? moveItemStackTo(stack, inventory, last, false) : moveItemStackTo(stack, last, end, false);
			}
		} else if (slotIndex == last) {
			// The original's range holds the slot itself, which merged with itself and doubled: here it is left out.
			moved = moveItemStackTo(stack, inventory, last, false) | moveItemStackTo(stack, last + 1, end, false);
		} else {
			moved = moveItemStackTo(stack, inventory, end, false);
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return moved ? before : ItemStack.EMPTY;
	}
}
