package com.goodoldtimes.ic2;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.construction.ToolboxRule;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

/**
 * The toolbox, over {@link ToolboxRule}. Used empty, it takes the hotbar stacks that fit; used full,
 * it gives them back to the empty hotbar slots and drops the rest at the player. The stacks are kept
 * in the game's container component ({@link DataComponents#CONTAINER}), present only while it is
 * full; a full toolbox takes the name of its first stack.
 */
public class ToolboxItem extends Item {
	/** Items that say they fit in the toolbox, id {@code good-old-times:boxable}. */
	public static final TagKey<Item> BOXABLE = TagKey.create(Registries.ITEM, GoodOldTimes.id("boxable"));
	/** Items that say they do not fit, whatever their stack limit, id {@code good-old-times:not_boxable}. */
	public static final TagKey<Item> NOT_BOXABLE = TagKey.create(Registries.ITEM, GoodOldTimes.id("not_boxable"));

	public ToolboxItem(Item.Properties properties) {
		super(properties);
	}

	/** Whether {@code stack} fits in the toolbox; never an empty stack. */
	public static boolean fits(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		boolean yes = stack.is(BOXABLE);
		return ToolboxRule.fits(yes || stack.is(NOT_BOXABLE), yes, stack.getMaxStackSize(),
				stack.is(Ic2Construction.SCAFFOLD_ITEM) || stack.is(Ic2Mining.MINING_PIPE_ITEM));
	}

	/** The stacks a toolbox holds, in order; empty for an empty one. */
	public static List<ItemStack> contents(ItemStack toolbox) {
		ItemContainerContents contents = toolbox.get(DataComponents.CONTAINER);
		return contents == null ? List.of() : contents.nonEmptyItemCopyStream().toList();
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		ItemStack toolbox = player.getItemInHand(hand);
		if (toolbox.has(DataComponents.CONTAINER)) {
			unpack(toolbox, player);
		} else {
			pack(toolbox, player, hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : -1);
		}
		return InteractionResult.SUCCESS;
	}

	/** Takes the hotbar stacks that fit, but not the toolbox's own slot; nothing fits, nothing changes. */
	public static void pack(ItemStack toolbox, Player player, int toolboxSlot) {
		Inventory inventory = player.getInventory();
		boolean[] fits = new boolean[ToolboxRule.HOTBAR];
		for (int slot = 0; slot < ToolboxRule.HOTBAR; slot++) {
			ItemStack stack = inventory.getItem(slot);
			fits[slot] = stack != toolbox && fits(stack);
		}
		List<Integer> slots = ToolboxRule.pack(fits, toolboxSlot);
		if (slots.isEmpty()) {
			return;
		}
		List<ItemStack> taken = new ArrayList<>();
		for (int slot : slots) {
			taken.add(inventory.getItem(slot).copyAndClear());
			inventory.setItem(slot, ItemStack.EMPTY);
		}
		toolbox.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(taken));
	}

	/** Puts the stacks into the empty hotbar slots from the left and drops what does not fit. */
	public static void unpack(ItemStack toolbox, Player player) {
		List<ItemStack> stored = contents(toolbox);
		toolbox.remove(DataComponents.CONTAINER);
		Inventory inventory = player.getInventory();
		boolean[] empty = new boolean[ToolboxRule.HOTBAR];
		for (int slot = 0; slot < ToolboxRule.HOTBAR; slot++) {
			empty[slot] = inventory.getItem(slot).isEmpty();
		}
		int[] to = ToolboxRule.unpack(empty, stored.size());
		for (int index = 0; index < stored.size(); index++) {
			if (to[index] >= 0) {
				inventory.setItem(to[index], stored.get(index));
			} else {
				Containers.dropItemStack(player.level(), player.getX(), player.getY(), player.getZ(), stored.get(index));
			}
		}
	}

	/** A full toolbox is named after its first stack's item, as 1.2.5 did. */
	@Override
	public Component getName(ItemStack stack) {
		List<ItemStack> stored = contents(stack);
		if (stored.isEmpty()) {
			return super.getName(stack);
		}
		ItemStack first = stored.getFirst();
		return first.getItem().getName(first);
	}
}
