package com.goodoldtimes.ee2;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * A Klein star. Its points are the component {@link Ee2Components#KLEIN_POINTS}, absent on an empty star.
 * The bar shows them; the star has no durability, so nothing repairs it.
 */
public class KleinStarItem extends Item implements Ee2KeyItem {
	private final int level;

	/** @param level 1 (Ein) to 6 (Omega) */
	public KleinStarItem(Item.Properties properties, int level) {
		super(properties);
		this.level = level;
	}

	/** 1 (Ein) to 6 (Omega). */
	public int level() {
		return level;
	}

	/** The most points the star holds. */
	public long capacity() {
		return KleinStarRule.capacity(level);
	}

	/** The EMC the star holds; 0 on a new one. */
	public static long points(ItemStack stack) {
		return stack.getOrDefault(Ee2Components.KLEIN_POINTS, 0L);
	}

	/** Writes the EMC the star holds, as given; at 0 the star is again equal to a new one. */
	public static void setPoints(ItemStack stack, long points) {
		if (points > 0) {
			stack.set(Ee2Components.KLEIN_POINTS, points);
		} else {
			stack.remove(Ee2Components.KLEIN_POINTS);
		}
	}

	/** The extra key tells the holder what the star holds. */
	@Override
	public void onExtra(ItemStack stack, ServerLevel level, ServerPlayer player) {
		player.sendSystemMessage(Component.translatable("message." + GoodOldTimes.MOD_ID + ".ee2.klein_points", points(stack)));
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return KleinStarRule.barVisible(points(stack));
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return KleinStarRule.barWidth(points(stack), capacity(), Item.MAX_BAR_WIDTH);
	}

	/** The durability bar's colours: green full, red empty. */
	@Override
	public int getBarColor(ItemStack stack) {
		return Mth.hsvToRgb(KleinStarRule.barFill(points(stack), capacity()) / 3.0F, 1.0F, 1.0F);
	}
}
