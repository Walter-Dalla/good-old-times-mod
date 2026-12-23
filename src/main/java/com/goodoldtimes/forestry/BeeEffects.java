package com.goodoldtimes.forestry;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/** What the effect alleles of a working queen do around her apiary. */
public final class BeeEffects {
	/** The armour pieces that weaken the bee effects on whoever wears them. */
	public static final TagKey<Item> APIARIST_ARMOR = TagKey.create(Registries.ITEM, GoodOldTimes.id("apiarist_armor"));

	private BeeEffects() {
	}

	/**
	 * Applies the two effects and returns the per-effect counters the apiary saves; {@code state} is
	 * what the previous call returned, all zeros the first time.
	 */
	static int[] apply(ServerLevel level, BlockPos apiary, String activeEffect, String inactiveEffect, int[] territory, int[] state) {
		return state;
	}
}
