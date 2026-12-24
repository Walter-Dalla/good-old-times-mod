package com.goodoldtimes.redpower;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/** RedPower 2: how microblocks are cut, joined and turned in the crafting grid. */
public final class RedPowerCutting {
	private RedPowerCutting() {
	}

	static void register() {
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, GoodOldTimes.id("microblock_crafting"), MicroCraftingRecipe.SERIALIZER);
	}
}
