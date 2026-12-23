package com.goodoldtimes.core;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/**
 * What liquid an item holds and what is left once it is taken, for any item of any mod that offers
 * its liquid through {@link FluidStorage#ITEM}. Amounts are droplets (81000 to the bucket): each
 * machine converts them to its own unit. Nothing here changes the stack it is given.
 */
public final class FluidContainers {
	/** The liquid of one container and how many droplets of it there are. */
	public record Held(Fluid fluid, long droplets) {
	}

	private FluidContainers() {
	}

	/** The first liquid stored in one item of {@code stack}, or null when it holds none or is no container. */
	public static @Nullable Held held(ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		Storage<FluidVariant> storage = ContainerItemContext.withConstant(stack.copyWithCount(1)).find(FluidStorage.ITEM);
		if (storage != null) {
			for (StorageView<FluidVariant> view : storage) {
				if (!view.isResourceBlank() && view.getAmount() > 0) {
					return new Held(view.getResource().getFluid(), view.getAmount());
				}
			}
		}
		return null;
	}

	/**
	 * What one item of {@code stack} becomes when exactly {@code droplets} of {@code fluid} leave it:
	 * the empty bucket, the empty can, the same tank with less in it, or an empty stack for a
	 * container that is used up. Null when it cannot give exactly that amount. May be asked while a
	 * transaction is open.
	 */
	public static @Nullable ItemStack drained(ItemStack stack, Fluid fluid, long droplets) {
		if (stack.isEmpty() || droplets <= 0) {
			return null;
		}
		OneItem slot = new OneItem(stack.copyWithCount(1));
		Storage<FluidVariant> storage = ContainerItemContext.ofSingleSlot(slot).find(FluidStorage.ITEM);
		FluidVariant variant = storage == null ? null : StorageUtil.findStoredResource(storage, held -> held.isOf(fluid));
		if (variant == null) {
			return null;
		}
		// never committed: only the copy in the slot is looked at
		try (Transaction transaction = Transaction.isOpen() ? Transaction.openNested(Transaction.getCurrentUnsafe()) : Transaction.openOuter()) {
			return storage.extract(variant, droplets, transaction) == droplets ? slot.getStack().copy() : null;
		}
	}

	/**
	 * What a machine's slot holds after one item of {@code stack} gave exactly {@code droplets} of
	 * {@code fluid}: the last item leaves its {@link #drained} form, one of several is used up. Null
	 * when it cannot give that amount, or when an item of a pile would be lost with liquid still in it.
	 */
	public static @Nullable ItemStack poured(ItemStack stack, Fluid fluid, long droplets) {
		ItemStack left = drained(stack, fluid, droplets);
		if (left == null || stack.getCount() == 1) {
			return left;
		}
		return held(left) == null ? stack.copyWithCount(stack.getCount() - 1) : null;
	}

	/** Holds the one container being emptied. */
	private static final class OneItem extends SingleStackStorage {
		private ItemStack stack;

		OneItem(ItemStack stack) {
			this.stack = stack;
		}

		@Override
		protected ItemStack getStack() {
			return stack;
		}

		@Override
		protected void setStack(ItemStack stack) {
			this.stack = stack;
		}
	}
}
