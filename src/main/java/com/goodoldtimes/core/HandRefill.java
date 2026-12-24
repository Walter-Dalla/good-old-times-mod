package com.goodoldtimes.core;

import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * The hand refill of RedPower 2: when the stack in the main hand ends, the same item stored above it
 * in the inventory comes down ({@link HandRefillRule}). Used on the server thread only.
 */
public final class HandRefill {
	/** The players inside {@link #holding}, each with the stack that ended meanwhile, or the empty one. */
	private static final Map<ServerPlayer, ItemStack> HOLDING = new IdentityHashMap<>();

	private HandRefill() {
	}

	static void register() {
		CoreEvents.ITEM_BROKEN.register((holder, brokenCopy, slot) -> {
			if (slot == EquipmentSlot.MAINHAND && holder instanceof ServerPlayer player) {
				ended(player, brokenCopy);
			}
		});
	}

	/**
	 * Runs a method of the game that still writes to the player's hands after the item in them ends:
	 * a refill asked for meanwhile waits for its return, normal or not.
	 */
	public static <T> T holding(ServerPlayer player, Supplier<T> method) {
		if (HOLDING.containsKey(player)) {
			return method.get();
		}
		HOLDING.put(player, ItemStack.EMPTY);
		try {
			return method.get();
		} finally {
			ItemStack ended = HOLDING.remove(player);
			if (!ended.isEmpty()) {
				refill(player, ended);
			}
		}
	}

	/**
	 * Runs an action of the item in the main hand and refills the hand when the action ends the stack.
	 * A stack the action put on, armour for one, did not end.
	 */
	public static <T> T watching(ServerPlayer player, Supplier<T> action) {
		ItemStack before = player.getMainHandItem().copy();
		Map<EquipmentSlot, ItemStack> equipped = equipment(player);
		T result = action.get();
		if (!before.isEmpty() && HandRefillRule.spent(player.getMainHandItem().isEmpty(), movedToEquipment(player, before, equipped))) {
			ended(player, before);
		}
		return result;
	}

	/** A copy of what the player has in each equipment slot but the main hand. */
	private static Map<EquipmentSlot, ItemStack> equipment(ServerPlayer player) {
		Map<EquipmentSlot, ItemStack> equipped = new EnumMap<>(EquipmentSlot.class);
		for (EquipmentSlot slot : EquipmentSlot.VALUES) {
			if (slot != EquipmentSlot.MAINHAND) {
				equipped.put(slot, player.getItemBySlot(slot).copy());
			}
		}
		return equipped;
	}

	/** Whether a slot of {@code equipped}, the equipment before the action, now holds what {@code hand} was and did not then. */
	private static boolean movedToEquipment(ServerPlayer player, ItemStack hand, Map<EquipmentSlot, ItemStack> equipped) {
		return equipped.entrySet().stream().anyMatch(slot -> ItemStack.isSameItemSameComponents(hand, player.getItemBySlot(slot.getKey()))
				&& !ItemStack.isSameItemSameComponents(hand, slot.getValue()));
	}

	private static void ended(ServerPlayer player, ItemStack ended) {
		if (HOLDING.containsKey(player)) {
			HOLDING.put(player, ended);
		} else {
			refill(player, ended);
		}
	}

	/** Brings the selected column down one row, where it holds what {@code ended} was, if the main hand is empty. */
	public static void refill(ServerPlayer player, ItemStack ended) {
		if (!player.getMainHandItem().isEmpty()) {
			return;
		}
		Inventory inventory = player.getInventory();
		int hand = inventory.getSelectedSlot();
		int[] rows = HandRefillRule.rows();
		boolean[] same = new boolean[rows.length];
		for (int row = 0; row < rows.length; row++) {
			same[row] = sameItem(ended, inventory.getItem(hand + rows[row]));
		}
		int to = hand;
		for (int row : HandRefillRule.moves(same)) {
			int from = hand + row;
			inventory.setItem(to, inventory.getItem(from));
			inventory.setItem(from, ItemStack.EMPTY);
			to = from;
		}
	}

	/** The same item, wear ignored; of an item that does not wear, the same variant too. */
	private static boolean sameItem(ItemStack ended, ItemStack stored) {
		return ended.getMaxDamage() > 0 ? ItemStack.isSameItem(ended, stored) : ItemStack.isSameItemSameComponents(ended, stored);
	}
}
