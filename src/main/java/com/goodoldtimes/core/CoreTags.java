package com.goodoldtimes.core;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/** Tags shared by more than one recreated mod, in the common {@code c} namespace. */
public final class CoreTags {
	public static final TagKey<Item> SILVER_INGOTS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/silver"));

	private CoreTags() {
	}
}
