package com.goodoldtimes.ee2;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The EMC value of a real stack, read from {@link EmcTable}, and which items count as fuel. */
public final class Ee2Emc {
	/** The items of the fuel kind; everything else with a value is matter. */
	public static final TagKey<Item> FUELS = TagKey.create(Registries.ITEM, GoodOldTimes.id("ee2/fuels"));

	private Ee2Emc() {
	}

	/** Called once from {@link Ee2#register()}: reads the shipped table, so an error in it stops the game at start. */
	static void register() {
		EmcTable.get();
	}

	/** Value of one item of the stack; 0 = it has none. */
	public static int of(ItemStack stack) {
		if (stack.isEmpty()) {
			return 0;
		}
		String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
		int base = EmcTable.get().base(id);
		Long points = stack.get(Ee2Components.KLEIN_POINTS);
		long capacity = kleinCapacity(id);
		// A command can put points on any item: without a capacity they mean nothing.
		if (points != null && capacity > 0) {
			return EmcTable.klein(base, points, capacity);
		}
		return stack.isDamageableItem() ? EmcTable.worn(base, stack.getDamageValue(), stack.getMaxDamage()) : base;
	}

	/** The EMC a Klein star of this id holds when full; 0 = not a Klein star. */
	public static long kleinCapacity(String id) {
		return switch (id) {
			case "good-old-times:klein_star_ein" -> 50_000;
			case "good-old-times:klein_star_zwei" -> 200_000;
			case "good-old-times:klein_star_drei" -> 800_000;
			case "good-old-times:klein_star_vier" -> 3_200_000;
			case "good-old-times:klein_star_sphere" -> 12_800_000;
			case "good-old-times:klein_star_omega" -> 51_200_000;
			default -> 0;
		};
	}

	/** The number the tooltip shows for the stack, however many items it has; 0 = no line. */
	public static long tooltipValue(ItemStack stack) {
		long points = kleinCapacity(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()) > 0
				? stack.getOrDefault(Ee2Components.KLEIN_POINTS, 0L) : 0;
		return tooltipValue(of(stack), points);
	}

	/** A Klein star with points shows them in place of its value; one worth 0 shows nothing, points or not. */
	public static long tooltipValue(int value, long points) {
		return value > 0 && points > 0 ? points : value;
	}

	public static boolean isFuel(ItemStack stack) {
		return stack.is(FUELS);
	}
}
