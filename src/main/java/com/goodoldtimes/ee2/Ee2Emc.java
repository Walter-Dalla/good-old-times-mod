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
		return stack.isDamageableItem() ? of(id(stack), kleinPoints(stack), stack.getDamageValue(), stack.getMaxDamage())
				: of(id(stack), kleinPoints(stack), 0, 0);
	}

	/** Value of an item by its id, the points it holds if it is a Klein star, and its wear if it is not. */
	public static int of(String id, long points, int damage, int maxDamage) {
		int base = EmcTable.get().base(id);
		long capacity = kleinCapacity(id);
		return capacity > 0 ? EmcTable.klein(base, points, capacity) : EmcTable.worn(base, damage, maxDamage);
	}

	/** The EMC the stack holds as a Klein star; 0 for an empty star, which carries no component, and for any other item. */
	public static long kleinPoints(ItemStack stack) {
		return kleinCapacity(id(stack)) > 0 ? stack.getOrDefault(Ee2Components.KLEIN_POINTS, 0L) : 0;
	}

	private static String id(ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	/** The EMC a Klein star of this id holds when full; 0 = not a Klein star. An item is a star by this alone, empty or not. */
	public static long kleinCapacity(String id) {
		return switch (id) {
			case "good-old-times:klein_star_ein" -> KleinStarRule.capacity(1);
			case "good-old-times:klein_star_zwei" -> KleinStarRule.capacity(2);
			case "good-old-times:klein_star_drei" -> KleinStarRule.capacity(3);
			case "good-old-times:klein_star_vier" -> KleinStarRule.capacity(4);
			case "good-old-times:klein_star_sphere" -> KleinStarRule.capacity(5);
			case "good-old-times:klein_star_omega" -> KleinStarRule.capacity(6);
			default -> 0;
		};
	}

	/** The number the tooltip shows for the stack, however many items it has; 0 = no line. */
	public static long tooltipValue(ItemStack stack) {
		return tooltipValue(of(stack), kleinPoints(stack));
	}

	/** A Klein star with points shows them in place of its value; one worth 0 shows nothing, points or not. */
	public static long tooltipValue(int value, long points) {
		return value > 0 && points > 0 ? points : value;
	}

	public static boolean isFuel(ItemStack stack) {
		return stack.is(FUELS);
	}
}
