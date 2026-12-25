package com.goodoldtimes.ee2.armor;

import java.util.Locale;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.armor.MatterArmorRule.Cause;
import com.goodoldtimes.ee2.armor.MatterArmorRule.Matter;
import com.goodoldtimes.ic2.ElectricArmorItem;
import com.goodoldtimes.ic2.Ic2ArmorDamage;
import com.goodoldtimes.ic2.item.ArmorRule;

import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

/**
 * A piece of dark matter, red matter or upgraded red matter armour ({@code docs/modpack/equivalent-exchange-2-armaduras.md}).
 * It holds its part of a hit from any source ({@link MatterArmorRule}) and pays nothing for it: no durability, no
 * enchantment. The armour points it shows are for the armour bar only.
 */
public class MatterArmorItem extends Item implements Ic2ArmorDamage.Absorbing {
	private final Matter matter;
	private final ArmorType type;

	public MatterArmorItem(Item.Properties properties, Matter matter, ArmorType type) {
		super(dress(properties, matter, type));
		this.matter = matter;
		this.type = type;
	}

	/** Worn look of a set, {@code assets/good-old-times/equipment/<name>.json}. */
	public static ResourceKey<EquipmentAsset> look(Matter matter) {
		String name = switch (matter) {
			case DARK -> "dark_matter";
			case RED -> "red_matter";
			case RED_PLUS -> "red_matter_plus";
		};
		return ResourceKey.create(EquipmentAssets.ROOT_ID, GoodOldTimes.id(name));
	}

	private static Item.Properties dress(Item.Properties properties, Matter matter, ArmorType type) {
		AttributeModifier shown = new AttributeModifier(GoodOldTimes.id("ee2_armor." + type.getName().toLowerCase(Locale.ROOT)),
				MatterArmorRule.shown(ElectricArmorItem.slot(type)), AttributeModifier.Operation.ADD_VALUE);
		return properties.stacksTo(1)
				.component(DataComponents.EQUIPPABLE, Equippable.builder(type.getSlot()).noEquidSound().setAsset(look(matter)).setDamageOnHurt(false).build())
				.attributes(ItemAttributeModifiers.builder().add(Attributes.ARMOR, shown, EquipmentSlotGroup.bySlot(type.getSlot())).build());
	}

	/** Whether {@code wearer} has a piece of upgraded red matter, the ones with powers, in {@code slot}. */
	public static boolean hasPowers(LivingEntity wearer, EquipmentSlot slot) {
		return wearer.getItemBySlot(slot).getItem() instanceof MatterArmorItem piece && piece.matter == Matter.RED_PLUS && piece.type.getSlot() == slot;
	}

	/** Nothing in a slot other than its own. */
	@Override
	public ArmorRule.Piece piece(ItemStack stack, ArmorRule.Slot worn, DamageSource source, double hit) {
		return worn == ElectricArmorItem.slot(type) ? MatterArmorRule.piece(matter, worn, cause(source)) : Ic2ArmorDamage.Absorbing.super.piece(stack, worn, source, hit);
	}

	private static Cause cause(DamageSource source) {
		if (source.is(DamageTypeTags.IS_FALL)) {
			return Cause.FALL;
		}
		return source.is(DamageTypeTags.BYPASSES_ARMOR) ? Cause.PAST_ARMOR : Cause.OTHER;
	}
}
