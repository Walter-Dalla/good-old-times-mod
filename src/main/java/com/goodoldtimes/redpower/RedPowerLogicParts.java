package com.goodoldtimes.redpower;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.Item;

/** Registration of the plain blocks and items of RedPower logic parts; each creative tab lists its items in this order. */
public final class RedPowerLogicParts {
	public static final Item STONE_WAFER = CoreItems.register("stone_wafer", Item::new, new Item.Properties());
	public static final Item STONE_WIRE = CoreItems.register("stone_wire", Item::new, new Item.Properties());
	public static final Item STONE_ANODE = CoreItems.register("stone_anode", Item::new, new Item.Properties());
	public static final Item STONE_CATHODE = CoreItems.register("stone_cathode", Item::new, new Item.Properties());
	public static final Item STONE_POINTER = CoreItems.register("stone_pointer", Item::new, new Item.Properties());
	public static final Item STONE_REDWIRE = CoreItems.register("stone_redwire", Item::new, new Item.Properties());
	public static final Item PLATE_ASSEMBLY = CoreItems.register("plate_assembly", Item::new, new Item.Properties());
	public static final Item SILICON_CHIP = CoreItems.register("silicon_chip", Item::new, new Item.Properties());
	public static final Item TAINTED_SILICON_CHIP = CoreItems.register("tainted_silicon_chip", Item::new, new Item.Properties());
	public static final Item STONE_BUNDLE = CoreItems.register("stone_bundle", Item::new, new Item.Properties());

	private RedPowerLogicParts() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_LOGIC, STONE_WAFER, STONE_WIRE, STONE_ANODE, STONE_CATHODE,
				STONE_POINTER, STONE_REDWIRE, PLATE_ASSEMBLY, SILICON_CHIP, TAINTED_SILICON_CHIP, STONE_BUNDLE);
	}
}
