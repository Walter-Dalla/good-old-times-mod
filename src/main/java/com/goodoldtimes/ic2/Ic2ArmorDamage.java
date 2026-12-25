package com.goodoldtimes.ic2;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.ic2.item.ArmorRule;

import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * The armour step of a wearer of IndustrialCraft 2 or matter pieces ({@code docs/modpack/industrialcraft-2-armaduras.md}
 * § Combinação das peças; {@code equivalent-exchange-2-armaduras.md}), in place of the game's own: every worn piece, {@link Absorbing} or common,
 * goes through {@link ArmorRule#apply} together and pays for what it held. Called only from the
 * damage mixin on {@code LivingEntity}.
 */
public final class Ic2ArmorDamage {
	/** The worn slots in the order of {@link ArmorRule.Slot}. */
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	/**
	 * A piece with its own place in the armour step; wearing one brings the other worn pieces into it. As it
	 * stands here, the piece holds nothing and pays nothing: the jetpacks, the solar helmet, the static boots.
	 */
	public interface Absorbing {
		/** What the piece holds of this hit, worn in {@code slot}; share 0 when it holds none of it. */
		default ArmorRule.Piece piece(ItemStack stack, ArmorRule.Slot slot, DamageSource source, double hit) {
			return new ArmorRule.Piece(0, 0, 0);
		}

		/** Pays for the damage points it held: charge or durability. */
		default void pay(ItemStack stack, LivingEntity wearer, EquipmentSlot slot, double absorbed) {
		}
	}

	private record Worn(ItemStack stack, EquipmentSlot slot, ArmorRule.Piece piece) {
	}

	private Ic2ArmorDamage() {
	}

	/** Whether this step takes the place of the game's: at least one worn piece is {@link Absorbing}. */
	public static boolean replacesGameStep(LivingEntity wearer) {
		for (EquipmentSlot slot : SLOTS) {
			if (wearer.getItemBySlot(slot).getItem() instanceof Absorbing) {
				return true;
			}
		}
		return false;
	}

	/**
	 * The hit left after the worn pieces held their parts; the pieces have paid for what they held, but for
	 * a common one of a material that resists the source (netherite and fire), which holds its part unworn.
	 */
	public static float absorb(LivingEntity wearer, DamageSource source, float amount) {
		if (amount <= 0 || wearer.level().isClientSide()) {
			return amount;
		}
		List<Worn> worn = new ArrayList<>();
		// Boots first, as the 1.2.5 kept its worn pieces: the order decides between pieces that are equal in the rule.
		for (int i = SLOTS.length - 1; i >= 0; i--) {
			ItemStack stack = wearer.getItemBySlot(SLOTS[i]);
			if (stack.getItem() instanceof Absorbing item) {
				worn.add(new Worn(stack, SLOTS[i], item.piece(stack, ArmorRule.Slot.values()[i], source, amount)));
			} else if (!source.is(DamageTypeTags.BYPASSES_ARMOR)) {
				double points = armorPoints(stack, SLOTS[i]);
				if (points > 0) {
					worn.add(new Worn(stack, SLOTS[i], ArmorRule.common(points, durabilityLeft(stack))));
				}
			}
		}
		ArmorRule.Result result = ArmorRule.apply(amount, worn.stream().map(Worn::piece).toList());
		for (int i = 0; i < worn.size(); i++) {
			if (result.wear()[i] > 0) {
				Worn piece = worn.get(i);
				if (piece.stack().getItem() instanceof Absorbing item) {
					item.pay(piece.stack(), wearer, piece.slot(), result.absorbed()[i]);
				} else if (piece.stack().canBeHurtBy(source)) {
					piece.stack().hurtAndBreak(result.wear()[i], wearer, piece.slot());
				}
			}
		}
		return (float) result.left();
	}

	/** The armour points the piece itself gives in its slot, enchantments and the wearer's own aside. */
	private static double armorPoints(ItemStack stack, EquipmentSlot slot) {
		return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).compute(Attributes.ARMOR, 0, slot);
	}

	/** Uses the piece still has; no end to them for one that does not wear. */
	private static int durabilityLeft(ItemStack stack) {
		return stack.isDamageableItem() ? stack.getMaxDamage() - stack.getDamageValue() : Integer.MAX_VALUE;
	}
}
