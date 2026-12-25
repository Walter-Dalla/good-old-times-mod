package com.goodoldtimes.ee2;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ee2.tool.KatarItem;
import com.goodoldtimes.ee2.tool.MatterAxeItem;
import com.goodoldtimes.ee2.tool.MatterHammerItem;
import com.goodoldtimes.ee2.tool.MatterHoeItem;
import com.goodoldtimes.ee2.tool.MatterPickaxeItem;
import com.goodoldtimes.ee2.tool.MatterShearsItem;
import com.goodoldtimes.ee2.tool.MatterShovelItem;
import com.goodoldtimes.ee2.tool.MatterSwordItem;
import com.goodoldtimes.ee2.tool.MorningStarItem;
import com.goodoldtimes.ee2.tool.ToolSpecs;

import net.minecraft.world.item.Item;

/** Registration of the tools of Equivalent Exchange 2, in the order of the creative tab. */
public final class Ee2Tools {
	public static final MatterPickaxeItem DARK_MATTER_PICKAXE = CoreItems.register("dark_matter_pickaxe",
			properties -> new MatterPickaxeItem(properties, ToolSpecs.DARK_PICKAXE), new Item.Properties());
	public static final MatterAxeItem DARK_MATTER_AXE = CoreItems.register("dark_matter_axe",
			properties -> new MatterAxeItem(properties, ToolSpecs.DARK_AXE), new Item.Properties());
	public static final MatterShovelItem DARK_MATTER_SHOVEL = CoreItems.register("dark_matter_shovel",
			properties -> new MatterShovelItem(properties, ToolSpecs.DARK_SHOVEL), new Item.Properties());
	public static final MatterHoeItem DARK_MATTER_HOE = CoreItems.register("dark_matter_hoe",
			properties -> new MatterHoeItem(properties, ToolSpecs.DARK_HOE), new Item.Properties());
	public static final MatterSwordItem DARK_MATTER_SWORD = CoreItems.register("dark_matter_sword",
			properties -> new MatterSwordItem(properties, ToolSpecs.DARK_SWORD), new Item.Properties());
	public static final MatterShearsItem DARK_MATTER_SHEARS = CoreItems.register("dark_matter_shears",
			properties -> new MatterShearsItem(properties, ToolSpecs.DARK_SHEARS), new Item.Properties());
	public static final MatterHammerItem DARK_MATTER_HAMMER = CoreItems.register("dark_matter_hammer",
			properties -> new MatterHammerItem(properties, ToolSpecs.DARK_HAMMER), new Item.Properties());
	public static final MatterPickaxeItem RED_MATTER_PICKAXE = CoreItems.register("red_matter_pickaxe",
			properties -> new MatterPickaxeItem(properties, ToolSpecs.RED_PICKAXE), new Item.Properties());
	public static final MatterAxeItem RED_MATTER_AXE = CoreItems.register("red_matter_axe",
			properties -> new MatterAxeItem(properties, ToolSpecs.RED_AXE), new Item.Properties());
	public static final MatterShovelItem RED_MATTER_SHOVEL = CoreItems.register("red_matter_shovel",
			properties -> new MatterShovelItem(properties, ToolSpecs.RED_SHOVEL), new Item.Properties());
	public static final MatterHoeItem RED_MATTER_HOE = CoreItems.register("red_matter_hoe",
			properties -> new MatterHoeItem(properties, ToolSpecs.RED_HOE), new Item.Properties());
	public static final MatterSwordItem RED_MATTER_SWORD = CoreItems.register("red_matter_sword",
			properties -> new MatterSwordItem(properties, ToolSpecs.RED_SWORD), new Item.Properties());
	public static final MatterShearsItem RED_MATTER_SHEARS = CoreItems.register("red_matter_shears",
			properties -> new MatterShearsItem(properties, ToolSpecs.RED_SHEARS), new Item.Properties());
	public static final MatterHammerItem RED_MATTER_HAMMER = CoreItems.register("red_matter_hammer",
			properties -> new MatterHammerItem(properties, ToolSpecs.RED_HAMMER), new Item.Properties());
	public static final KatarItem RED_KATAR = CoreItems.register("red_katar",
			properties -> new KatarItem(properties, ToolSpecs.KATAR), new Item.Properties());
	public static final MorningStarItem RED_MORNING_STAR = CoreItems.register("red_morning_star",
			properties -> new MorningStarItem(properties, ToolSpecs.MORNING_STAR), new Item.Properties());

	private Ee2Tools() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, DARK_MATTER_PICKAXE, DARK_MATTER_AXE, DARK_MATTER_SHOVEL,
				DARK_MATTER_HOE, DARK_MATTER_SWORD, DARK_MATTER_SHEARS, DARK_MATTER_HAMMER, RED_MATTER_PICKAXE,
				RED_MATTER_AXE, RED_MATTER_SHOVEL, RED_MATTER_HOE, RED_MATTER_SWORD, RED_MATTER_SHEARS,
				RED_MATTER_HAMMER, RED_KATAR, RED_MORNING_STAR);
	}
}
