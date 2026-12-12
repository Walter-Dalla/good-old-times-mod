package com.goodoldtimes.ic2;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.Item;

/**
 * Registration of the IndustrialCraft 2 plain materials: the dusts and the ingots the furnace
 * makes from them. The ids are the 1.2.5 names; other lanes read the public fields.
 */
public final class Ic2Materials {
	public static final Item COAL_DUST = plain("coal_dust");
	public static final Item IRON_DUST = plain("iron_dust");
	public static final Item GOLD_DUST = plain("gold_dust");
	public static final Item COPPER_DUST = plain("copper_dust");
	public static final Item TIN_DUST = plain("tin_dust");
	public static final Item BRONZE_DUST = plain("bronze_dust");
	public static final Item SILVER_DUST = plain("silver_dust");
	public static final Item CLAY_DUST = plain("clay_dust");
	public static final Item SMALL_IRON_DUST = plain("small_iron_dust");
	public static final Item HYDRATED_COAL_DUST = plain("hydrated_coal_dust");
	/** Refined iron: an iron ingot smelted once more. */
	public static final Item REFINED_IRON_INGOT = plain("refined_iron_ingot");
	public static final Item MIXED_METAL_INGOT = plain("mixed_metal_ingot");
	/** Refined uranium. */
	public static final Item URANIUM_INGOT = plain("uranium_ingot");

	private Ic2Materials() {
	}

	static void register() {
		CoreCreativeTab.add(COAL_DUST, IRON_DUST, GOLD_DUST, COPPER_DUST, TIN_DUST, BRONZE_DUST, SILVER_DUST, CLAY_DUST,
				SMALL_IRON_DUST, HYDRATED_COAL_DUST, REFINED_IRON_INGOT, MIXED_METAL_INGOT, URANIUM_INGOT);
	}

	private static Item plain(String id) {
		return CoreItems.register(id, Item::new, new Item.Properties());
	}
}
