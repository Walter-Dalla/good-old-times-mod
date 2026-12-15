package com.goodoldtimes.enderstorage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiConsumer;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The inventories of every frequency, one world-wide store kept with the overworld's saved data
 * ({@code <world>/data/good-old-times/ender_storage.dat}). An inventory is created the first time
 * its frequency is asked for; empty ones are not saved.
 *
 * <p>Saved form: {@code {inventories: [{frequency: int, items: [{slot: int, item: ItemStack}]}]}};
 * on read a slot outside 0…26 is dropped and the frequency is masked to 12 bits.
 */
public final class EnderStorageState extends SavedData {
	private record SavedSlot(int slot, ItemStack item) {
	}

	private record SavedInventory(int frequency, List<SavedSlot> items) {
	}

	private static final Codec<SavedSlot> SLOT_CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.INT.fieldOf("slot").forGetter(SavedSlot::slot),
			ItemStack.CODEC.fieldOf("item").forGetter(SavedSlot::item)).apply(instance, SavedSlot::new));
	private static final Codec<SavedInventory> INVENTORY_CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.INT.fieldOf("frequency").forGetter(SavedInventory::frequency),
			SLOT_CODEC.listOf().fieldOf("items").forGetter(SavedInventory::items)).apply(instance, SavedInventory::new));
	/** The saved form of the whole store. */
	public static final Codec<EnderStorageState> CODEC = INVENTORY_CODEC.listOf().fieldOf("inventories").codec()
			.xmap(EnderStorageState::decode, EnderStorageState::encode);

	/**
	 * The saved type, {@code good-old-times:ender_storage}. No data fixer: Fabric reads a saved data
	 * type with a null {@code DataFixTypes} as it is.
	 */
	public static final SavedDataType<EnderStorageState> TYPE = new SavedDataType<>(GoodOldTimes.id("ender_storage"),
			EnderStorageState::new, CODEC, null);

	private static @Nullable BiConsumer<Integer, Boolean> openListener;

	/** By frequency, in order so the saved file is stable. */
	private final Map<Integer, EnderInventory> inventories = new TreeMap<>();

	public EnderStorageState() {
	}

	/** The store of the world {@code server} runs; it lives in the overworld's saved data. */
	public static EnderStorageState get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	/** The inventory of {@code frequency} (masked to 0…4095), created empty on first access. */
	public EnderInventory inventory(int frequency) {
		return inventories.computeIfAbsent(EnderFrequency.masked(frequency), f -> new EnderInventory(this, f));
	}

	/**
	 * Sets the one listener told {@code (frequency, open)} when a frequency's open count goes from 0
	 * to positive ({@code true}) or back to 0 ({@code false}); null for none.
	 */
	public static void setOpenListener(@Nullable BiConsumer<Integer, Boolean> listener) {
		openListener = listener;
	}

	/** The listener set by {@link #setOpenListener}, or null. */
	public static @Nullable BiConsumer<Integer, Boolean> openListener() {
		return openListener;
	}

	static void notifyOpen(int frequency, boolean open) {
		BiConsumer<Integer, Boolean> listener = openListener;
		if (listener != null) {
			listener.accept(frequency, open);
		}
	}

	private static EnderStorageState decode(List<SavedInventory> saved) {
		EnderStorageState state = new EnderStorageState();
		for (SavedInventory entry : saved) {
			EnderInventory inventory = state.inventory(entry.frequency());
			for (SavedSlot slot : entry.items()) {
				if (slot.slot() >= 0 && slot.slot() < EnderInventory.SIZE) {
					inventory.load(slot.slot(), slot.item());
				}
			}
		}
		return state;
	}

	private List<SavedInventory> encode() {
		List<SavedInventory> saved = new ArrayList<>();
		for (EnderInventory inventory : inventories.values()) {
			List<SavedSlot> slots = new ArrayList<>();
			for (int slot = 0; slot < EnderInventory.SIZE; slot++) {
				ItemStack stack = inventory.getItem(slot);
				if (!stack.isEmpty()) {
					slots.add(new SavedSlot(slot, stack));
				}
			}
			if (!slots.isEmpty()) {
				saved.add(new SavedInventory(inventory.frequency(), slots));
			}
		}
		return saved;
	}
}
