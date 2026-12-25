package com.goodoldtimes.ee2.power;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.FuelPayer;
import com.goodoldtimes.ee2.FuelPayer.Purchase;
import com.goodoldtimes.ee2.FuelPayer.Slot;
import com.goodoldtimes.ee2.KleinStarItem;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Runs {@link FuelPayer} on a real inventory, on the server: the price leaves the player's stacks, or nothing does. A
 * creative player pays too, as in the original. Also the only place that reads and writes the fuel of a stack and the time left of an item.
 */
public final class PowerPayer {
	private PowerPayer() {
	}

	/** The fuel on {@code stack}, for {@link FuelMeter}; below 0 in one that worked without being paid. */
	public static int fuel(ItemStack stack) {
		return stack.getOrDefault(Ee2Components.FUEL, 0);
	}

	/** Writes the fuel on {@code stack}, in 16 bits ({@link FuelMeter#wrap}); at 0 it is again equal to a new one. */
	public static void setFuel(ItemStack stack, int fuel) {
		int kept = FuelMeter.wrap(fuel);
		if (kept == 0) {
			stack.remove(Ee2Components.FUEL);
		} else {
			stack.set(Ee2Components.FUEL, kept);
		}
	}

	/** Buys fuel once from the best source the player has; the fuel bought, not yet on any stack, or 0. */
	public static int buyReagent(Player player) {
		return buy(player, FuelPayer::buyReagent);
	}

	/** Buys once from the same sources, but time: the ticks bought, or 0. */
	public static int buyDuration(Player player) {
		return buy(player, FuelPayer::buyDuration);
	}

	/** Takes {@code count} of {@code item} from the player, or nothing when there are fewer; whether it was paid. */
	public static boolean payItem(Player player, Item item, int count) {
		return pay(player, slots -> FuelPayer.payItem(slots, id(item), count));
	}

	/** Takes {@code points} from the first Klein star that holds them all; whether it was paid. */
	public static boolean payStar(Player player, int points) {
		return pay(player, slots -> FuelPayer.payStar(slots, points));
	}

	/** Ticks left of the effect of {@code item} for the player ({@link PowerState#duration}). */
	public static int duration(Player player, Item item) {
		return PowerState.of(player.getUUID()).duration(id(item));
	}

	public static void setDuration(Player player, Item item, int ticks) {
		PowerState.of(player.getUUID()).setDuration(id(item), ticks);
	}

	private static int buy(Player player, Function<List<Slot>, Optional<Purchase>> shop) {
		Optional<Purchase> purchase = shop.apply(slots(player));
		purchase.ifPresent(bought -> take(player, bought.slots()));
		return purchase.map(Purchase::fuel).orElse(0);
	}

	private static boolean pay(Player player, Function<List<Slot>, Optional<List<Slot>>> price) {
		Optional<List<Slot>> paid = price.apply(slots(player));
		paid.ifPresent(left -> take(player, left));
		return paid.isPresent();
	}

	/** The player's 36 slots as {@link FuelPayer} reads them, for a price that is taken only later, with {@link #take}. */
	public static List<Slot> slots(Player player) {
		return player.getInventory().getNonEquipmentItems().stream().map(PowerPayer::slot).toList();
	}

	private static Slot slot(ItemStack stack) {
		return stack.isEmpty() ? Slot.EMPTY : new Slot(id(stack.getItem()), stack.getCount(), stack.getItem() instanceof KleinStarItem ? KleinStarItem.points(stack) : 0);
	}

	/** Leaves in the inventory what a payment of its {@link #slots} left. */
	public static void take(Player player, List<Slot> left) {
		List<ItemStack> inventory = player.getInventory().getNonEquipmentItems();
		for (int i = 0; i < inventory.size(); i++) {
			ItemStack stack = inventory.get(i);
			Slot slot = left.get(i);
			if (stack.getCount() != slot.count()) {
				stack.setCount(slot.count());
			}
			if (stack.getItem() instanceof KleinStarItem && KleinStarItem.points(stack) != slot.points()) {
				KleinStarItem.setPoints(stack, slot.points());
			}
		}
		player.getInventory().setChanged();
	}

	private static String id(Item item) {
		return BuiltInRegistries.ITEM.getKey(item).toString();
	}
}
