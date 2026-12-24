package com.goodoldtimes.forestry;

import org.jspecify.annotations.Nullable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The screen slots of the apiarist's chest: the 25 of the open page ({@link BeePages}), which take only
 * bees, then the 27 of the player's inventory and the 9 of the hotbar. A slot of another page is not in
 * the menu, so no click reaches it.
 */
public final class ApiaristChestMenu extends AbstractContainerMenu {
	/** Where the first slot of a page is on the panel; the page is a square of {@link #COLUMNS} each way. */
	public static final int SLOTS_X = 100;
	public static final int SLOTS_Y = 21;
	public static final int COLUMNS = 5;
	public static final int SLOT_SIDE = 18;
	private static final int INVENTORY_X = 18;
	private static final int INVENTORY_Y = 120;

	/** The whole chest; null on the client. */
	private final @Nullable Container chest;
	private final BeePages pages;

	private ApiaristChestMenu(int containerId, Inventory inventory, @Nullable Container chest, BeePages pages) {
		super(ForestryApiarist.CHEST_MENU, containerId);
		this.chest = chest;
		this.pages = pages;
		if (chest != null) {
			chest.startOpen(inventory.player);
		}
		for (int slot = 0; slot < BeePages.PAGE_SLOTS; slot++) {
			addSlot(new Slot(pages.view(), slot, SLOTS_X + slot % COLUMNS * SLOT_SIDE, SLOTS_Y + slot / COLUMNS * SLOT_SIDE, Slot.Section.CONTAINER) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return stack.is(ForestryBees.BEES);
				}
			});
		}
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
		addDataSlots(pages.data());
	}

	/** Server side: the menu over a placed chest. */
	static ApiaristChestMenu server(int containerId, Inventory inventory, Container chest, ServerLevel level) {
		return new ApiaristChestMenu(containerId, inventory, chest, new BeePages(chest, level));
	}

	/** Client side: built by the menu type over empty slots the server fills. */
	static ApiaristChestMenu client(int containerId, Inventory inventory) {
		return new ApiaristChestMenu(containerId, inventory, null, new BeePages());
	}

	/** The open page and what the screen shows beside it. */
	public BeePages pages() {
		return pages;
	}

	@Override
	public boolean stillValid(Player player) {
		return chest == null || chest.stillValid(player);
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		return pages.click(button);
	}

	/** Out of the chest: to the inventory from its end. Into it: a bee, to the first free slot of the open page. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		boolean any = slotIndex < BeePages.PAGE_SLOTS ? moveItemStackTo(stack, BeePages.PAGE_SLOTS, slots.size(), true)
				: stack.is(ForestryBees.BEES) && moveItemStackTo(stack, 0, BeePages.PAGE_SLOTS, false);
		if (!any) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return moved;
	}

	/** What is not a bee, on any page, drops; only a command can have put it there. */
	@Override
	public void removed(Player player) {
		super.removed(player);
		if (chest == null) {
			return;
		}
		if (chest.stillValid(player)) {
			for (int slot = 0; slot < chest.getContainerSize(); slot++) {
				ItemStack stack = chest.getItem(slot);
				if (!stack.isEmpty() && !stack.is(ForestryBees.BEES)) {
					chest.setItem(slot, ItemStack.EMPTY);
					player.drop(stack, false, Prediction.SERVER_ONLY);
				}
			}
		}
		chest.stopOpen(player);
	}
}
