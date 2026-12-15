package com.goodoldtimes.enderstorage;

import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The 27 slots of one frequency, shared by every ender chest and pouch of that frequency in the
 * whole world ({@code docs/modpack/enderstorage.md} § Inventário). Usable from any distance. A
 * change marks the owning {@link EnderStorageState} dirty. Also counts the menus open on it (not
 * saved): the lids of every chest of the frequency follow that count.
 */
public final class EnderInventory implements Container {
	/** Three rows of nine. */
	public static final int SIZE = 27;

	private final EnderStorageState state;
	private final int frequency;
	private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
	private int openCount;

	EnderInventory(EnderStorageState state, int frequency) {
		this.state = state;
		this.frequency = frequency;
	}

	/** The frequency this inventory belongs to, 0…{@link EnderFrequency#MAX}. */
	public int frequency() {
		return frequency;
	}

	/** How many menus have this inventory open right now. */
	public int openCount() {
		return openCount;
	}

	@Override
	public int getContainerSize() {
		return SIZE;
	}

	@Override
	public boolean isEmpty() {
		for (ItemStack stack : items) {
			if (!stack.isEmpty()) {
				return false;
			}
		}
		return true;
	}

	@Override
	public ItemStack getItem(int slot) {
		return slot >= 0 && slot < SIZE ? items.get(slot) : ItemStack.EMPTY;
	}

	@Override
	public ItemStack removeItem(int slot, int count) {
		ItemStack removed = ContainerHelper.removeItem(items, slot, count);
		if (!removed.isEmpty()) {
			setChanged();
		}
		return removed;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		return ContainerHelper.takeItem(items, slot);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		if (slot < 0 || slot >= SIZE) {
			return;
		}
		items.set(slot, stack);
		stack.limitSize(getMaxStackSize(stack));
		setChanged();
	}

	@Override
	public int getMaxStackSize() {
		return 64;
	}

	@Override
	public void setChanged() {
		state.setDirty();
	}

	/** Always true: the original never closed the screen by distance. */
	@Override
	public boolean stillValid(Player player) {
		return true;
	}

	@Override
	public void clearContent() {
		items.clear();
		setChanged();
	}

	/** One more menu open; the first one tells the open listener. */
	@Override
	public void startOpen(ContainerUser user) {
		if (spectator(user)) {
			return;
		}
		openCount++;
		if (openCount == 1) {
			EnderStorageState.notifyOpen(frequency, true);
		}
	}

	/** One menu fewer, never below 0; the last one tells the open listener. */
	@Override
	public void stopOpen(ContainerUser user) {
		if (spectator(user) || openCount == 0) {
			return;
		}
		openCount--;
		if (openCount == 0) {
			EnderStorageState.notifyOpen(frequency, false);
		}
	}

	/** Spectators look without counting, as with the game's chests. */
	private static boolean spectator(ContainerUser user) {
		LivingEntity entity = user.getLivingEntity();
		return entity != null && entity.isSpectator();
	}

	/** Puts a stack read from the save, without marking the state dirty. */
	void load(int slot, ItemStack stack) {
		items.set(slot, stack);
	}
}
