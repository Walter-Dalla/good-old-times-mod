package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;

/** In-world checks of Forestry's containers and cans. */
public class ForestryContainersGameTests {
	/** The five liquids are in the fluid registry and no item is their bucket. */
	@GameTest
	public void newLiquidsAreRegistered(GameTestHelper helper) {
		for (String path : List.of("seed_oil", "apple_juice", "honey", "mead", "milk")) {
			Fluid fluid = BuiltInRegistries.FLUID.getOptional(GoodOldTimes.id(path)).orElse(null);
			check(helper, fluid != null, path + " is no fluid");
			ResourceKey<Item> bucket = fluid.getBucket();
			check(helper, bucket == null || BuiltInRegistries.ITEM.getValue(bucket) == Items.AIR, path + " has the bucket " + bucket);
		}
		helper.succeed();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
