package com.goodoldtimes.logisticspipes;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.goodoldtimes.logisticspipes.logic.GhostSlots.Ghost;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Slots that name an item and a count without holding either: filters, requests, crafting
 * patterns. The count stands apart from any stack, so it may pass the item's own maximum.
 */
public final class GhostContainer {
	private static final String SLOT_KEY = "slot";
	private static final String ITEM_KEY = "item";
	private static final String COUNT_KEY = "count";

	private final List<@Nullable Ghost<ItemKey>> slots;
	private final int limit;
	private final List<Runnable> listeners = new ArrayList<>();

	/** @param limit the highest count of a slot */
	public GhostContainer(int size, int limit) {
		this.slots = Arrays.asList(newSlots(size));
		this.limit = limit;
	}

	@SuppressWarnings("unchecked")
	private static @Nullable Ghost<ItemKey>[] newSlots(int size) {
		return (Ghost<ItemKey>[]) new Ghost<?>[size];
	}

	public int size() {
		return slots.size();
	}

	/** The highest count of a slot. */
	public int limit() {
		return limit;
	}

	/** What a slot shows; null when empty. */
	public @Nullable Ghost<ItemKey> get(int slot) {
		return slots.get(slot);
	}

	/** Sets a slot; the count is cut to the limit, and no key or a count below 1 empties the slot. */
	public void set(int slot, @Nullable ItemKey key, int count) {
		if (put(slot, key, count)) {
			listeners.forEach(Runnable::run);
		}
	}

	private boolean put(int slot, @Nullable ItemKey key, int count) {
		Ghost<ItemKey> ghost = key == null || count < 1 ? null : new Ghost<>(key, Math.min(count, limit));
		return !Objects.equals(slots.set(slot, ghost), ghost);
	}

	/** How many of an item all the slots ask for together. */
	public int count(ItemKey key) {
		int count = 0;
		for (Ghost<ItemKey> ghost : slots) {
			if (ghost != null && ghost.item().equals(key)) {
				count += ghost.count();
			}
		}
		return count;
	}

	/** The items the slots show, each once, in slot order. */
	public Set<ItemKey> keys() {
		Set<ItemKey> keys = new LinkedHashSet<>();
		for (Ghost<ItemKey> ghost : slots) {
			if (ghost != null) {
				keys.add(ghost.item());
			}
		}
		return keys;
	}

	/** Runs after each change of a slot, but not after {@link #load}: for {@code setChanged}. */
	public void addListener(Runnable listener) {
		listeners.add(listener);
	}

	/** Writes the slots in use as a list of slot, item and count. */
	public void save(ValueOutput output, String key) {
		ValueOutput.ValueOutputList list = output.childrenList(key);
		for (int slot = 0; slot < slots.size(); slot++) {
			Ghost<ItemKey> ghost = slots.get(slot);
			if (ghost != null) {
				ValueOutput entry = list.addChild();
				entry.putInt(SLOT_KEY, slot);
				entry.store(ITEM_KEY, ItemKey.CODEC, ghost.item());
				entry.putInt(COUNT_KEY, ghost.count());
			}
		}
	}

	/** Replaces every slot with the saved ones; an entry of an unknown slot or item is left out. */
	public void load(ValueInput input, String key) {
		slots.replaceAll(slot -> null);
		for (ValueInput entry : input.childrenListOrEmpty(key)) {
			int slot = entry.getIntOr(SLOT_KEY, -1);
			if (slot >= 0 && slot < slots.size()) {
				put(slot, entry.read(ITEM_KEY, ItemKey.CODEC).orElse(null), entry.getIntOr(COUNT_KEY, 0));
			}
		}
	}
}
