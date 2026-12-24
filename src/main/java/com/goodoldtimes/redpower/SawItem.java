package com.goodoldtimes.redpower;

import net.minecraft.world.item.Item;

/** A handsaw: cuts blocks and microblocks in the crafting grid ({@link MicroCraftingRecipe}), one use per cut. */
public class SawItem extends CraftToolItem {
	private final int sharpness;

	public SawItem(Item.Properties properties, int uses, int sharpness) {
		super(properties, uses);
		this.sharpness = sharpness;
	}

	/** The hardest material it cuts, 0 to 2. */
	public int sharpness() {
		return sharpness;
	}
}
