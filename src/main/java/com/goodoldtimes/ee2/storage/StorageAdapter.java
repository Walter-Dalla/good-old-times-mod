package com.goodoldtimes.ee2.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2KeyItem;
import com.goodoldtimes.ee2.storage.StorageEffects.Slot;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * Runs the rules of this package on real stacks: the only place that turns stacks into {@link Slot} and back.
 * The alchemical chest and the alchemy bag both call it, on the server.
 */
public final class StorageAdapter {
	private StorageAdapter() {
	}

	/**
	 * What the content does. Switches on every gem, ring and band it finds; that alone does not call
	 * {@link Container#setChanged()}, so a storage may ask from there.
	 */
	public static StorageEffects effects(Container storage, int visible) {
		StorageEffects effects = StorageEffects.of(slots(storage, visible, StorageAdapter::worn), visible);
		for (int slot : effects.active()) {
			ItemStack stack = storage.getItem(slot);
			if (!stack.getOrDefault(Ee2Components.ACTIVE, false)) {
				stack.set(Ee2Components.ACTIVE, true);
			}
		}
		return effects;
	}

	/** Takes 1 point of damage off each damaged item, but not off the chargeable items of the mod. */
	public static void repair(Container storage, int visible) {
		List<Integer> repaired = RepairRule.repaired(slots(storage, visible, StorageAdapter::worn), visible);
		for (int slot : repaired) {
			ItemStack stack = storage.getItem(slot);
			stack.setDamageValue(stack.getDamageValue() - 1);
		}
		if (!repaired.isEmpty()) {
			storage.setChanged();
		}
	}

	/** What the effects and the repair read of a stack: its id and its wear, without the value and the merge key. */
	private static Slot worn(ItemStack stack) {
		boolean chargeable = stack.getItem() instanceof Ee2KeyItem item && item.maxCharge() > 0;
		return new Slot(id(stack), id(stack), stack.getCount(), 0, stack.getDamageValue(), stack.isDamageableItem() ? stack.getMaxDamage() : 0,
				chargeable);
	}

	private static List<Slot> slots(Container storage, int visible, Function<ItemStack, Slot> read) {
		int size = Math.min(visible, storage.getContainerSize());
		List<Slot> slots = new ArrayList<>(size);
		for (int i = 0; i < size; i++) {
			ItemStack stack = storage.getItem(i);
			slots.add(stack.isEmpty() ? Slot.EMPTY : read.apply(stack));
		}
		return slots;
	}

	private static String id(ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}
}
