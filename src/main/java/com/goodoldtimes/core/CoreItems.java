package com.goodoldtimes.core;

import java.util.function.Function;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

/** Items shared by more than one recreated mod. */
public final class CoreItems {
	/** Silver ingot. No ore, recipe or smelting yet: they come with RedPower World. */
	public static final Item SILVER_INGOT = register("silver_ingot", Item::new, new Item.Properties());

	private CoreItems() {
	}

	/** Registers an item under {@code good-old-times:<path>}; the id is set on the properties first. */
	public static <T extends Item> T register(String path, Function<Item.Properties, T> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, GoodOldTimes.id(path));
		T item = factory.apply(properties.setId(key));
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	/** Forces the static registration above. */
	static void init() {
	}
}
