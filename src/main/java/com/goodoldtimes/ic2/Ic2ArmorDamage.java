package com.goodoldtimes.ic2;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.ic2.item.ArmorRule;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * The armour step of the IndustrialCraft 2 pieces ({@code docs/modpack/industrialcraft-2-armaduras.md}
 * § Combinação das peças), run before the game's own armour step: each worn piece that is
 * {@link Absorbing} holds its part of the hit up to its limit and pays for it; what is left goes
 * on to the game's step. Called only from the damage mixin on {@code LivingEntity}.
 */
public final class Ic2ArmorDamage {
	/** The worn slots in the order of {@link ArmorRule.Slot}. */
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	/** A piece that holds part of a hit in this step. */
	public interface Absorbing {
		/** Part of this hit the piece would hold, before its limit; 0 when it holds none of it. */
		double share(ItemStack stack, ArmorRule.Slot slot, DamageSource source, double hit);

		/** Most damage points the piece can hold now. */
		int limit(ItemStack stack);

		/** Pays for the damage points it held: charge or durability. */
		void pay(ItemStack stack, LivingEntity wearer, EquipmentSlot slot, double absorbed);

		/** Armour points the piece shows, which the game's own step must not count again. */
		default int shownArmor(ItemStack stack, ArmorRule.Slot slot) {
			return 0;
		}
	}

	private Ic2ArmorDamage() {
	}

	/**
	 * Whether the game lets this source pass its armour step. The electric armour lets the same
	 * sources pass; the rubber boots still act on falls, which are among them.
	 */
	public static boolean bypassesArmor(DamageSource source) {
		return source.is(DamageTypeTags.BYPASSES_ARMOR);
	}

	/** The hit left after the worn pieces held their parts; the pieces have paid for what they held. */
	public static float absorb(LivingEntity wearer, DamageSource source, float amount) {
		if (amount <= 0 || wearer.level().isClientSide()) {
			return amount;
		}
		List<ItemStack> stacks = new ArrayList<>();
		List<Absorbing> pieces = new ArrayList<>();
		List<ArmorRule.Slot> slots = new ArrayList<>();
		List<EquipmentSlot> equipment = new ArrayList<>();
		for (ArmorRule.Slot slot : ArmorRule.Slot.values()) {
			EquipmentSlot worn = SLOTS[slot.ordinal()];
			ItemStack stack = wearer.getItemBySlot(worn);
			if (stack.getItem() instanceof Absorbing piece) {
				stacks.add(stack);
				pieces.add(piece);
				slots.add(slot);
				equipment.add(worn);
			}
		}
		if (pieces.isEmpty()) {
			return amount;
		}
		double[] shares = new double[pieces.size()];
		int[] limits = new int[pieces.size()];
		for (int i = 0; i < pieces.size(); i++) {
			shares[i] = pieces.get(i).share(stacks.get(i), slots.get(i), source, amount);
			limits[i] = pieces.get(i).limit(stacks.get(i));
		}
		double[] absorbed = ArmorRule.absorbedAll(amount, shares, limits);
		double total = 0;
		for (int i = 0; i < pieces.size(); i++) {
			if (absorbed[i] > 0) {
				pieces.get(i).pay(stacks.get(i), wearer, equipment.get(i), absorbed[i]);
				total += absorbed[i];
			}
		}
		return (float) Math.max(0, amount - total);
	}

	/**
	 * The armour value the game's step uses: the wearer's, less the points the worn pieces of this
	 * step show, so that a piece never reduces the same hit twice.
	 */
	public static int gameArmor(LivingEntity wearer, int armor) {
		int shown = 0;
		for (ArmorRule.Slot slot : ArmorRule.Slot.values()) {
			ItemStack stack = wearer.getItemBySlot(SLOTS[slot.ordinal()]);
			if (stack.getItem() instanceof Absorbing piece) {
				shown += piece.shownArmor(stack, slot);
			}
		}
		return Math.max(0, armor - shown);
	}
}
