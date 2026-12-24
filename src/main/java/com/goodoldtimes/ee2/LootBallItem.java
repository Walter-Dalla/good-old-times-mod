package com.goodoldtimes.ee2;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.forestry.ForestryBackpacks;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

/**
 * A bundle of drops as an item ({@code docs/modpack/equivalent-exchange-2-armazenamento.md} § Loot ball): it unpacks
 * as soon as a player has it. The list is in {@link Ee2Bag#LOOT}.
 */
public class LootBallItem extends Item {
	public LootBallItem(Properties properties) {
		super(properties);
	}

	/** A ball with a copy of the stacks, the empty ones left out and those over their maximum split. */
	public static ItemStack of(List<ItemStack> contents) {
		ItemStack ball = new ItemStack(Ee2Bag.LOOT_BALL);
		setContents(ball, contents);
		return ball;
	}

	/** New stacks, equal to what the ball holds. */
	public static List<ItemStack> contents(ItemStack ball) {
		return ball.getOrDefault(Ee2Bag.LOOT, List.<ItemStackTemplate>of()).stream().map(ItemStackTemplate::create).toList();
	}

	public static void setContents(ItemStack ball, List<ItemStack> contents) {
		ball.set(Ee2Bag.LOOT, split(contents).stream().map(ItemStackTemplate::fromNonEmptyStack).toList());
	}

	/** Copies of the stacks, none empty and none over its maximum: a count over 99 could not be saved. */
	static List<ItemStack> split(List<ItemStack> stacks) {
		List<ItemStack> split = new ArrayList<>();
		for (ItemStack stack : stacks) {
			for (int left = stack.getCount(); left > 0; left -= stack.getMaxStackSize()) {
				split.add(stack.copyWithCount(Math.min(left, stack.getMaxStackSize())));
			}
		}
		return split;
	}

	/**
	 * The game has no event for an item picked up, so the ball unpacks in its first tick in an inventory. The backpacks
	 * are offered each stack first, as they are offered every item picked up.
	 */
	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		if (!(owner instanceof ServerPlayer player)) {
			return;
		}
		List<ItemStack> contents = contents(stack);
		stack.shrink(1); // first, so that its slot is free
		for (ItemStack loot : contents) {
			loot.setCount(ForestryBackpacks.onPickup(player, loot));
			player.getInventory().placeItemBackInInventory(loot, Prediction.SERVER_ONLY);
		}
	}
}
