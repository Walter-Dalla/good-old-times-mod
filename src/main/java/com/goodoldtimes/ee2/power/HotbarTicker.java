package com.goodoldtimes.ee2.power;

import java.util.List;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Power;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Gives each {@link Ee2HotbarItem} on a hotbar its turn, once per server tick, and lets the wait of the armour keys run. */
public final class HotbarTicker {
	private static final int SECOND_MODE_DRAIN = 2;

	private HotbarTicker() {
	}

	/** Called once from {@link Ee2Power}. */
	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
				PowerState.of(player.getUUID()).tickToggleCooldown();
				tick(player, stack -> stack.getItem() instanceof Ee2HotbarItem item ? item : null);
			}
		});
	}

	/**
	 * One tick of the player's hotbar, in slot order. The turn is per stack and the time left per item: two equal
	 * items switched on spend it twice and act twice, as in the original.
	 *
	 * @param itemOf the hooks of a stack that is not empty, null when it has none
	 */
	public static void tick(ServerPlayer player, Function<ItemStack, @Nullable Ee2HotbarItem> itemOf) {
		// The stacks as they are now: one that moves during the tick has one turn all the same.
		List<ItemStack> hotbar = List.copyOf(player.getInventory().getNonEquipmentItems().subList(0, Inventory.getSelectionSize()));
		for (ItemStack stack : hotbar) {
			if (!Ee2Power.canAct(player)) {
				return;
			}
			Ee2HotbarItem item = stack.isEmpty() ? null : itemOf.apply(stack);
			if (item != null) {
				tick(item, stack, player);
			}
		}
	}

	private static void tick(Ee2HotbarItem item, ItemStack stack, ServerPlayer player) {
		if (stack == player.getMainHandItem()) {
			item.held(stack, player.level(), player);
		}
		item.passive(stack, player.level(), player);
		if (item.hasDuration() && stack.getOrDefault(Ee2Components.ACTIVE, false)) {
			if (spend(item, stack, player, item.drain(stack))) {
				item.active(stack, player.level(), player);
			} else {
				item.onToggle(stack, player.level(), player);
			}
		}
		if (item.secondMode(stack)) {
			if (spend(item, stack, player, SECOND_MODE_DRAIN)) {
				item.active(stack, player.level(), player);
			} else {
				item.switchOffSecondMode(stack, player.level(), player);
			}
		}
	}

	/** Takes {@code drain} of the time left, renewing it when none is; whether there is time for this tick. */
	private static boolean spend(Ee2HotbarItem item, ItemStack stack, ServerPlayer player, int drain) {
		int left = PowerPayer.duration(player, stack.getItem());
		if (left > 0) {
			left -= drain;
			PowerPayer.setDuration(player, stack.getItem(), left);
		}
		if (left <= 0) {
			item.renew(stack, player);
		}
		return PowerPayer.duration(player, stack.getItem()) > 0;
	}
}
