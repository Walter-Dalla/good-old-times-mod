package com.goodoldtimes.logisticspipes;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.logisticspipes.request.ProviderRule;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The inventories beside a pipe, read and changed through the item storage of their faces. The
 * slots of an inventory are the ones the face shows, in the storage's order; a double chest is one
 * inventory. Server side. Inside an open transaction the changes to the storage are part of it, and
 * are undone with it. Nothing else is: a caller that may abort it changes its own state (orders,
 * items sent, extras, lost items) only after the outer commit.
 */
public final class Inventories {
	/**
	 * An inventory beside a pipe.
	 *
	 * @param face the pipe's face it touches
	 */
	public record Neighbour(Direction face, Storage<ItemVariant> storage) {
	}

	private Inventories() {
	}

	/** The inventories that touch the pipe, in the order of {@link Direction}; other pipes are none. */
	public static List<Neighbour> around(Level level, BlockPos pipe) {
		List<Neighbour> found = new ArrayList<>();
		for (Direction face : Direction.values()) {
			Storage<ItemVariant> storage = at(level, pipe, face, null);
			if (storage != null) {
				found.add(new Neighbour(face, storage));
			}
		}
		return found;
	}

	/**
	 * One inventory beside the pipe, seen from a face of its own.
	 *
	 * @param face  the pipe's face it touches
	 * @param asked the face of the inventory to look through; null for the one that touches the pipe
	 * @return null when there is no inventory, a pipe or an unloaded block
	 */
	public static @Nullable Storage<ItemVariant> at(Level level, BlockPos pipe, Direction face, @Nullable Direction asked) {
		BlockPos neighbour = pipe.relative(face);
		if (!level.hasChunkAt(neighbour) || level.getBlockState(neighbour).getBlock() instanceof GenericPipeBlock) {
			return null;
		}
		return ItemStorage.SIDED.find(level, neighbour, asked == null ? face.getOpposite() : asked);
	}

	/** What each slot holds, in slot order, with the empty slots in their places. */
	public static List<ProviderRule.Slot<ItemKey>> slots(Storage<ItemVariant> storage) {
		List<ProviderRule.Slot<ItemKey>> slots = new ArrayList<>();
		for (StorageView<ItemVariant> view : views(storage)) {
			ItemKey key = key(view);
			slots.add(key == null ? ProviderRule.Slot.empty() : new ProviderRule.Slot<>(key, toInt(view.getAmount())));
		}
		return slots;
	}

	public static int slotCount(Storage<ItemVariant> storage) {
		return views(storage).size();
	}

	/** How many of an item the inventory holds, worn ones too. */
	public static int count(Storage<ItemVariant> storage, ItemKey key) {
		long count = 0;
		for (StorageView<ItemVariant> view : views(storage)) {
			if (key.equals(key(view))) {
				count += view.getAmount();
			}
		}
		return toInt(count);
	}

	/** How many more of an item fit; nothing is put in. */
	public static int room(Storage<ItemVariant> storage, ItemKey key) {
		return toInt(StorageUtil.simulateInsert(storage, ItemVariant.of(key.stack(1)), Integer.MAX_VALUE, Transaction.getCurrentUnsafe()));
	}

	/**
	 * Takes from one slot.
	 *
	 * @param slot its index in {@link #slots}
	 * @return what came out, with its wear; fewer than asked when the slot has or gives fewer
	 */
	public static ItemStack take(Storage<ItemVariant> storage, int slot, int amount) {
		List<StorageView<ItemVariant>> views = views(storage);
		if (slot < 0 || slot >= views.size()) {
			return ItemStack.EMPTY;
		}
		return take(List.of(views.get(slot)), null, amount);
	}

	/**
	 * Takes an item from the first slots that give it.
	 *
	 * @return what came out, with its wear; fewer than asked when there are fewer, and also when the
	 *         next ones are worn differently, since one stack has one wear
	 */
	public static ItemStack take(Storage<ItemVariant> storage, ItemKey key, int amount) {
		return take(views(storage), key, amount);
	}

	private static ItemStack take(List<StorageView<ItemVariant>> views, @Nullable ItemKey key, int amount) {
		ItemVariant taken = null;
		int count = 0;
		try (Transaction transaction = open()) {
			for (StorageView<ItemVariant> view : views) {
				if (count >= amount) {
					break;
				}
				ItemKey held = key(view);
				ItemVariant variant = view.getResource();
				if (held == null || key != null && !key.equals(held) || taken != null && !taken.equals(variant)) {
					continue;
				}
				long extracted = view.extract(variant, amount - count, transaction);
				if (extracted > 0) {
					taken = variant;
					count += (int) extracted;
				}
			}
			transaction.commit();
		}
		return taken == null ? ItemStack.EMPTY : taken.toStack(count);
	}

	/** Puts a stack in, as much as fits; the stack given is not changed. Returns what is left over. */
	public static ItemStack insert(Storage<ItemVariant> storage, ItemStack stack) {
		if (stack.isEmpty()) {
			return ItemStack.EMPTY;
		}
		try (Transaction transaction = open()) {
			long inserted = storage.insert(ItemVariant.of(stack), stack.getCount(), transaction);
			transaction.commit();
			return stack.copyWithCount(stack.getCount() - (int) inserted);
		}
	}

	/**
	 * A transaction of its own, or one nested in what the thread already has open. When the outer one
	 * is aborted only the storage goes back, not what the caller keeps outside it.
	 */
	static Transaction open() {
		return Transaction.isOpen() ? Transaction.openNested(Transaction.getCurrentUnsafe()) : Transaction.openOuter();
	}

	private static List<StorageView<ItemVariant>> views(Storage<ItemVariant> storage) {
		if (storage instanceof SlottedStorage<ItemVariant> slotted) {
			return List.copyOf(slotted.getSlots());
		}
		List<StorageView<ItemVariant>> views = new ArrayList<>();
		storage.forEach(views::add);
		return views;
	}

	private static @Nullable ItemKey key(StorageView<ItemVariant> view) {
		return view.isResourceBlank() || view.getAmount() < 1 ? null : ItemKey.of(view.getResource().toStack());
	}

	private static int toInt(long amount) {
		return (int) Math.min(amount, Integer.MAX_VALUE);
	}
}
