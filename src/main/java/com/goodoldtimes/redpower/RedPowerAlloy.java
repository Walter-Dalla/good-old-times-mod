package com.goodoldtimes.redpower;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/** RedPower 2's alloy furnace and the recipe type it reads ({@link AlloyRecipe}). */
public final class RedPowerAlloy {
	private RedPowerAlloy() {
	}

	static void register() {
		Registry.register(BuiltInRegistries.RECIPE_TYPE, AlloyRecipe.ID, AlloyRecipe.TYPE);
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, AlloyRecipe.ID, AlloyRecipe.SERIALIZER);
	}
}
