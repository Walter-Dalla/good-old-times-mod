package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.item.ArmorRule;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The rubber boots ({@code docs/modpack/industrialcraft-2-armaduras.md} § Capacete solar e botas):
 * no protection but against falls, where they hold all of a short fall and most of a long one,
 * with no limit, paying in durability.
 */
public class RubberBootsItem extends Item implements Ic2ArmorDamage.Absorbing {
	/** Above the 0 of every other piece. */
	private static final int PRIORITY = 10;

	public RubberBootsItem(Item.Properties properties) {
		super(properties);
	}

	/** Takes its part of a fall before the other pieces do. */
	@Override
	public ArmorRule.Piece piece(ItemStack stack, ArmorRule.Slot slot, DamageSource source, double hit) {
		boolean fall = slot == ArmorRule.Slot.BOOTS && source.is(DamageTypeTags.IS_FALL);
		return new ArmorRule.Piece(PRIORITY, fall ? ArmorRule.rubberBootsShare(hit) : 0, Integer.MAX_VALUE);
	}

	@Override
	public void pay(ItemStack stack, LivingEntity wearer, EquipmentSlot slot, double absorbed) {
		int wear = ArmorRule.rubberBootsWear(absorbed);
		if (wear > 0) {
			stack.hurtAndBreak(wear, wearer, slot);
		}
	}
}
