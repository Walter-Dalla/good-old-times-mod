package com.goodoldtimes.ee2.device;

import com.goodoldtimes.ee2.Ee2Devices;
import com.goodoldtimes.ee2.Ee2Emc;
import com.goodoldtimes.ee2.Ee2Tablet;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The slot of the star, which takes anything, the one of the target, then the 27 of the player's inventory and the 9 of the hotbar. */
public class MercurialMenu extends AbstractContainerMenu {
	private static final int PITCH = 18;
	private static final int COLUMNS = 9;
	private static final int ROWS = 3;
	private static final int LEFT = 6;

	private final Container eye;

	public MercurialMenu(int containerId, Inventory inventory, Container eye) {
		super(Ee2Devices.MERCURIAL_EYE_MENU, containerId);
		checkContainerSize(eye, MercurialState.SLOTS);
		this.eye = eye;
		addSlot(new Slot(eye, MercurialState.STAR, 51, 26, Slot.Section.CONTAINER));
		addSlot(new Slot(eye, MercurialState.TARGET, 105, 26, Slot.Section.CONTAINER) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return Ee2Emc.of(stack) != 0 || stack.is(Ee2Tablet.ALCHEMICAL_TOME);
			}
		});
		for (int row = 0; row < ROWS; row++) {
			for (int column = 0; column < COLUMNS; column++) {
				addSlot(new Slot(inventory, column + (row + 1) * COLUMNS, LEFT + column * PITCH, 55 + row * PITCH, Slot.Section.INVENTORY));
			}
		}
		for (int column = 0; column < COLUMNS; column++) {
			addSlot(new Slot(inventory, column, LEFT + column * PITCH, 113, Slot.Section.HOTBAR));
		}
	}

	/** Client side: over an empty container the server fills. */
	public MercurialMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, new SimpleContainer(MercurialState.SLOTS));
	}

	public ItemStack star() {
		return eye.getItem(MercurialState.STAR);
	}

	public ItemStack target() {
		return eye.getItem(MercurialState.TARGET);
	}

	@Override
	public boolean stillValid(Player player) {
		return eye.stillValid(player);
	}

	/** A quick move does nothing, as in the original. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		return ItemStack.EMPTY;
	}
}
