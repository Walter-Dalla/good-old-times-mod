package com.goodoldtimes.redpower;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.Item;

/** Registration of the plain blocks and items of RedPower materials; the creative tab lists them in this order. */
public final class RedPowerMaterials {
	public static final Item RED_ALLOY_INGOT = CoreItems.register("red_alloy_ingot", Item::new, new Item.Properties());
	public static final Item BLUE_ALLOY_INGOT = CoreItems.register("blue_alloy_ingot", Item::new, new Item.Properties());
	public static final Item BRASS_INGOT = CoreItems.register("brass_ingot", Item::new, new Item.Properties());
	public static final Item SILICON_BOULE = CoreItems.register("silicon_boule", Item::new, new Item.Properties());
	public static final Item SILICON_WAFER = CoreItems.register("silicon_wafer", Item::new, new Item.Properties());
	public static final Item BLUE_DOPED_WAFER = CoreItems.register("blue_doped_wafer", Item::new, new Item.Properties());
	public static final Item RED_DOPED_WAFER = CoreItems.register("red_doped_wafer", Item::new, new Item.Properties());
	public static final Item TINPLATE = CoreItems.register("tinplate", Item::new, new Item.Properties());
	public static final Item FINE_COPPER_WIRE = CoreItems.register("fine_copper_wire", Item::new, new Item.Properties());
	public static final Item FINE_IRON_WIRE = CoreItems.register("fine_iron_wire", Item::new, new Item.Properties());
	public static final Item SILVER_NUGGET = CoreItems.register("silver_nugget", Item::new, new Item.Properties());
	public static final Item TIN_NUGGET = CoreItems.register("tin_nugget", Item::new, new Item.Properties());

	private RedPowerMaterials() {
	}

	static void register() {
		CoreCreativeTab.add(RED_ALLOY_INGOT, BLUE_ALLOY_INGOT, BRASS_INGOT, SILICON_BOULE, SILICON_WAFER, BLUE_DOPED_WAFER,
				RED_DOPED_WAFER, TINPLATE, FINE_COPPER_WIRE, FINE_IRON_WIRE, SILVER_NUGGET, TIN_NUGGET);
	}
}
