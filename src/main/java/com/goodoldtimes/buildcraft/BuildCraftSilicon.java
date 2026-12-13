package com.goodoldtimes.buildcraft;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/**
 * Registration of BuildCraft Silicon: the laser, the assembly table, the chipsets and the recipe
 * type. The four chipsets are plain items, one id each (the original kept them as damage values of
 * one item). Called from {@link BuildCraft#register()}.
 */
public final class BuildCraftSilicon {
	public static final Item REDSTONE_CHIPSET = plain("redstone_chipset");
	public static final Item REDSTONE_IRON_CHIPSET = plain("redstone_iron_chipset");
	public static final Item REDSTONE_GOLDEN_CHIPSET = plain("redstone_golden_chipset");
	public static final Item REDSTONE_DIAMOND_CHIPSET = plain("redstone_diamond_chipset");

	private BuildCraftSilicon() {
	}

	private static Item plain(String path) {
		return CoreItems.register(path, Item::new, new Item.Properties());
	}

	/** Called once from {@link BuildCraft#register()}. */
	static void register() {
		Registry.register(BuiltInRegistries.RECIPE_TYPE, AssemblyRecipe.ID, AssemblyRecipe.TYPE);
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, AssemblyRecipe.ID, AssemblyRecipe.SERIALIZER);
		CoreCreativeTab.add(REDSTONE_CHIPSET);
		CoreCreativeTab.add(REDSTONE_IRON_CHIPSET);
		CoreCreativeTab.add(REDSTONE_GOLDEN_CHIPSET);
		CoreCreativeTab.add(REDSTONE_DIAMOND_CHIPSET);
	}
}
