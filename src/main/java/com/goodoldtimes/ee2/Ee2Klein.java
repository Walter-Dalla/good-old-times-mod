package com.goodoldtimes.ee2;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.Item;

/** Registration of the Klein stars of Equivalent Exchange 2; the creative tab lists them in this order. */
public final class Ee2Klein {
	public static final KleinStarItem KLEIN_STAR_EIN = CoreItems.register("klein_star_ein", properties -> new KleinStarItem(properties, 1), new Item.Properties()
			.stacksTo(1));
	public static final KleinStarItem KLEIN_STAR_ZWEI = CoreItems.register("klein_star_zwei", properties -> new KleinStarItem(properties, 2), new Item.Properties()
			.stacksTo(1));
	public static final KleinStarItem KLEIN_STAR_DREI = CoreItems.register("klein_star_drei", properties -> new KleinStarItem(properties, 3), new Item.Properties()
			.stacksTo(1));
	public static final KleinStarItem KLEIN_STAR_VIER = CoreItems.register("klein_star_vier", properties -> new KleinStarItem(properties, 4), new Item.Properties()
			.stacksTo(1));
	public static final KleinStarItem KLEIN_STAR_SPHERE = CoreItems.register("klein_star_sphere", properties -> new KleinStarItem(properties, 5), new Item.Properties()
			.stacksTo(1));
	public static final KleinStarItem KLEIN_STAR_OMEGA = CoreItems.register("klein_star_omega", properties -> new KleinStarItem(properties, 6), new Item.Properties()
			.stacksTo(1));

	private Ee2Klein() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, KLEIN_STAR_EIN, KLEIN_STAR_ZWEI, KLEIN_STAR_DREI,
				KLEIN_STAR_VIER, KLEIN_STAR_SPHERE, KLEIN_STAR_OMEGA);
	}
}
