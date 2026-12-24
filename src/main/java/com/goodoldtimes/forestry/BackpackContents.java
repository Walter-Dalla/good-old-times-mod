package com.goodoldtimes.forestry;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.forestry.storage.BackpackRule.Pack;
import com.goodoldtimes.forestry.storage.BackpackRule.Slots;
import com.goodoldtimes.forestry.storage.BackpackRule.Stack;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * What one backpack holds, as the slots a rule moves items through: read from the stack once, when this is
 * built, and written back once, by {@link #save}. The contents are the stack's {@code minecraft:container}.
 */
final class BackpackContents implements Slots {
	/**
	 * The items met in one operation, each under a name a rule can compare: two stacks have the same name
	 * when they differ at most in their count. Every inventory of an operation shares one of these.
	 */
	static final class Names {
		/** One stack of each item, by name. */
		private final List<ItemStack> known = new ArrayList<>();

		/** The rule's view of a stack; null when it is empty. */
		@Nullable Stack stack(ItemStack stack) {
			return stack.isEmpty() ? null : new Stack(name(stack), stack.getCount(), stack.getMaxStackSize());
		}

		private String name(ItemStack stack) {
			int index = 0;
			while (index < known.size() && !ItemStack.isSameItemSameComponents(known.get(index), stack)) {
				index++;
			}
			if (index == known.size()) {
				known.add(stack.copy());
			}
			return Integer.toString(index);
		}

		/** The item of a name, to look at and not to change. */
		private ItemStack item(String name) {
			return known.get(Integer.parseInt(name));
		}

		/** A new stack of the game out of one of a rule; empty for null. */
		private ItemStack toGame(@Nullable Stack stack) {
			return stack == null ? ItemStack.EMPTY : item(stack.item()).copyWithCount(stack.count());
		}

		/** The first {@code size} slots of a container; the caller tells it that it changed. */
		Slots slots(Container container, int size) {
			return new Slots() {
				@Override
				public int size() {
					return size;
				}

				@Override
				public @Nullable Stack get(int slot) {
					return stack(container.getItem(slot));
				}

				/** A stack that only changes its count stays the same object: something else may be holding it. */
				@Override
				public void set(int slot, @Nullable Stack stack) {
					ItemStack there = container.getItem(slot);
					if (stack != null && ItemStack.isSameItemSameComponents(there, item(stack.item()))) {
						there.setCount(stack.count());
						container.setItem(slot, there);
					} else {
						container.setItem(slot, toGame(stack));
					}
				}
			};
		}
	}

	private final ItemStack backpack;
	private final BackpackItem type;
	private final Names names;
	private final NonNullList<ItemStack> items;
	private boolean changed;

	/** @param backpack a stack of a {@link BackpackItem} */
	BackpackContents(ItemStack backpack, Names names) {
		this.backpack = backpack;
		this.names = names;
		type = (BackpackItem) backpack.getItem();
		items = read(backpack);
	}

	/** Copies of what the backpack holds, one for each of its slots. */
	static NonNullList<ItemStack> read(ItemStack backpack) {
		NonNullList<ItemStack> items = NonNullList.withSize(((BackpackItem) backpack.getItem()).slots(), ItemStack.EMPTY);
		backpack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
		return items;
	}

	/** The backpack holds copies of these from now on; an empty one is like a new one. */
	static void write(ItemStack backpack, List<ItemStack> items) {
		if (items.stream().allMatch(ItemStack::isEmpty)) {
			backpack.remove(DataComponents.CONTAINER);
		} else {
			backpack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
		}
	}

	/** The backpack as a rule sees it, over these contents. */
	Pack pack() {
		return new Pack(BackpackItem.mode(backpack), name -> type.kind().accepts(names.item(name)), this);
	}

	/** Writes the contents to the stack if a rule changed them. */
	void save() {
		if (changed) {
			write(backpack, items);
			changed = false;
		}
	}

	@Override
	public int size() {
		return items.size();
	}

	@Override
	public @Nullable Stack get(int slot) {
		return names.stack(items.get(slot));
	}

	@Override
	public void set(int slot, @Nullable Stack stack) {
		items.set(slot, names.toGame(stack));
		changed = true;
	}
}
