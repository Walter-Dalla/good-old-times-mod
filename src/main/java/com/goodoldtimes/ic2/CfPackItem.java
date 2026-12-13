package com.goodoldtimes.ic2;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * IndustrialCraft 2's CF pack: a chest piece with no protection that carries foam pellets for the
 * sprayer. Its damage counts the pellets given, 260 damage points; worn, it pays the sprayer's
 * sprays. Spec: {@code docs/modpack/industrialcraft-2-espuma.md}.
 */
public class CfPackItem extends Item {
	/** Damage points of a pack. */
	public static final int MAX_DAMAGE = 260;
	/** Damage of a new pack from the recipe: half full. */
	public static final int CRAFTED = 129;

	public CfPackItem(Item.Properties properties) {
		super(properties);
	}

	/** Gives one pellet's worth of foam while the damage is below 259: true, and the damage goes up one. */
	public boolean takePellet(ItemStack pack) {
		if (pack.getDamageValue() >= pack.getMaxDamage() - 1) {
			return false;
		}
		pack.setDamageValue(pack.getDamageValue() + 1);
		return true;
	}
}
