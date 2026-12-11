package com.goodoldtimes.core;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Tags shared by more than one recreated mod, in the common {@code c} namespace, for the
 * materials the Fabric conventional tags have no constant for. The parent tags ({@code c:ingots},
 * {@code c:ores}, ...) are the constants of {@code ConventionalItemTags} and {@code ConventionalBlockTags}.
 */
public final class CoreTags {
	public static final TagKey<Item> SILVER_INGOTS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/silver"));
	public static final TagKey<Item> TIN_INGOTS = item("ingots/tin");
	public static final TagKey<Item> BRONZE_INGOTS = item("ingots/bronze");
	/** {@code c:ores/tin}, item side. */
	public static final TagKey<Item> TIN_ORE_ITEMS = item("ores/tin");
	/** {@code c:storage_blocks/tin}, item side. */
	public static final TagKey<Item> TIN_STORAGE_BLOCK_ITEMS = item("storage_blocks/tin");
	/** {@code c:ores/tin}, block side. */
	public static final TagKey<Block> TIN_ORES = block("ores/tin");
	/** {@code c:storage_blocks/tin}, block side. */
	public static final TagKey<Block> TIN_STORAGE_BLOCKS = block("storage_blocks/tin");

	private CoreTags() {
	}

	private static TagKey<Item> item(String path) {
		return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
	}

	private static TagKey<Block> block(String path) {
		return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", path));
	}
}
