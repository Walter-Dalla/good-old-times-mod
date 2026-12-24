package com.goodoldtimes.forestry;

import java.util.List;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.Item;

/** Registration of the plain blocks and items of Forestry bee products; each creative tab lists its items in this order. */
public final class ForestryBeeProducts {
	public static final Item HONEY_COMB = CoreItems.register("honey_comb", Item::new, new Item.Properties());
	public static final Item COCOA_COMB = CoreItems.register("cocoa_comb", Item::new, new Item.Properties());
	public static final Item SIMMERING_COMB = CoreItems.register("simmering_comb", Item::new, new Item.Properties());
	public static final Item STRINGY_COMB = CoreItems.register("stringy_comb", Item::new, new Item.Properties());
	public static final Item FROZEN_COMB = CoreItems.register("frozen_comb", Item::new, new Item.Properties());
	public static final Item DRIPPING_COMB = CoreItems.register("dripping_comb", Item::new, new Item.Properties());
	public static final Item SILKY_COMB = CoreItems.register("silky_comb", Item::new, new Item.Properties());
	public static final Item PARCHED_COMB = CoreItems.register("parched_comb", Item::new, new Item.Properties());
	public static final Item MYSTERIOUS_COMB = CoreItems.register("mysterious_comb", Item::new, new Item.Properties());
	public static final Item IRRADIATED_COMB = CoreItems.register("irradiated_comb", Item::new, new Item.Properties());
	public static final Item POWDERY_COMB = CoreItems.register("powdery_comb", Item::new, new Item.Properties());
	public static final Item REDDENED_COMB = CoreItems.register("reddened_comb", Item::new, new Item.Properties());
	public static final Item DARKENED_COMB = CoreItems.register("darkened_comb", Item::new, new Item.Properties());
	public static final Item OMEGA_COMB = CoreItems.register("omega_comb", Item::new, new Item.Properties());
	public static final Item WHEATEN_COMB = CoreItems.register("wheaten_comb", Item::new, new Item.Properties());
	public static final Item HONEY_DROP = CoreItems.register("honey_drop", Item::new, new Item.Properties());
	public static final Item CHARGED_DROP = CoreItems.register("charged_drop", Item::new, new Item.Properties());
	public static final Item OMEGA_DROP = CoreItems.register("omega_drop", Item::new, new Item.Properties());
	public static final Item PROPOLIS = CoreItems.register("propolis", Item::new, new Item.Properties());
	public static final Item STICKY_PROPOLIS = CoreItems.register("sticky_propolis", Item::new, new Item.Properties());
	public static final Item PULSATING_PROPOLIS = CoreItems.register("pulsating_propolis", Item::new, new Item.Properties());
	public static final Item SILKY_PROPOLIS = CoreItems.register("silky_propolis", Item::new, new Item.Properties());
	public static final Item POLLEN = CoreItems.register("pollen", Item::new, new Item.Properties());
	public static final Item CRYSTALLINE_POLLEN = CoreItems.register("crystalline_pollen", Item::new, new Item.Properties());
	public static final Item BEESWAX = CoreItems.register("beeswax", Item::new, new Item.Properties());
	public static final Item REFRACTORY_WAX = CoreItems.register("refractory_wax", Item::new, new Item.Properties());
	public static final Item HONEYDEW = CoreItems.register("honeydew", Item::new, new Item.Properties());
	public static final Item ROYAL_JELLY = CoreItems.register("royal_jelly", Item::new, new Item.Properties());
	public static final Item PHOSPHOR = CoreItems.register("phosphor", Item::new, new Item.Properties());
	public static final Item PULSATING_DUST = CoreItems.register("pulsating_dust", Item::new, new Item.Properties());
	public static final Item PULSATING_MESH = CoreItems.register("pulsating_mesh", Item::new, new Item.Properties());
	public static final Item SILK_WISP = CoreItems.register("silk_wisp", Item::new, new Item.Properties());
	public static final Item WOVEN_SILK = CoreItems.register("woven_silk", Item::new, new Item.Properties());

	public static final List<Item> BEE_COMB = List.of(HONEY_COMB, COCOA_COMB, SIMMERING_COMB, STRINGY_COMB, FROZEN_COMB, DRIPPING_COMB, SILKY_COMB,
			PARCHED_COMB, MYSTERIOUS_COMB, IRRADIATED_COMB, POWDERY_COMB, REDDENED_COMB, DARKENED_COMB,
			OMEGA_COMB, WHEATEN_COMB);

	private ForestryBeeProducts() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, HONEY_COMB, COCOA_COMB, SIMMERING_COMB, STRINGY_COMB, FROZEN_COMB,
				DRIPPING_COMB, SILKY_COMB, PARCHED_COMB, MYSTERIOUS_COMB, IRRADIATED_COMB, POWDERY_COMB,
				REDDENED_COMB, DARKENED_COMB, OMEGA_COMB, WHEATEN_COMB, HONEY_DROP, CHARGED_DROP, OMEGA_DROP,
				PROPOLIS, STICKY_PROPOLIS, PULSATING_PROPOLIS, SILKY_PROPOLIS, POLLEN, CRYSTALLINE_POLLEN, BEESWAX,
				REFRACTORY_WAX, HONEYDEW, ROYAL_JELLY, PHOSPHOR, PULSATING_DUST, PULSATING_MESH, SILK_WISP,
				WOVEN_SILK);
	}
}
