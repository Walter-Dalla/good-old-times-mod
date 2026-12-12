package com.goodoldtimes.ic2;

import java.util.Locale;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.item.ArmorRule;
import com.goodoldtimes.ic2.item.ElectricSpec;

import net.minecraft.resources.ResourceKey;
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

/**
 * An armour piece that holds EU and spends charge instead of durability
 * ({@code docs/modpack/industrialcraft-2-armaduras.md} § Armadura elétrica): it holds the slot's
 * fraction times its ratio of a hit, up to charge / EU per damage points, and pays EU per point
 * held. Not enchantable, not repairable, no durability. The armour points it shows are
 * {@link ArmorRule#display}; the game's own armour step does not count them again
 * ({@link Ic2ArmorDamage#gameArmor}).
 */
public class ElectricArmorItem extends Item implements ElectricItem, Ic2ArmorDamage.Absorbing {
	private final ElectricSpec spec;
	private final ArmorRule.Slot slot;
	private final double ratio;
	private final int euPerDamage;

	public ElectricArmorItem(Item.Properties properties, ElectricSpec spec, ArmorRule.Slot slot, double ratio, int euPerDamage) {
		super(properties);
		this.spec = spec;
		this.slot = slot;
		this.ratio = ratio;
		this.euPerDamage = euPerDamage;
	}

	/**
	 * Properties of a piece worn as {@code type} with the given look: one to a stack, the shown
	 * armour points as its armour attribute, never worn by the game's armour step.
	 */
	public static Item.Properties properties(ArmorType type, double ratio, ResourceKey<EquipmentAsset> asset) {
		Item.Properties properties = Ic2Armor.silent(new Item.Properties().stacksTo(1), type, asset, false);
		int shown = ArmorRule.display(ArmorRule.share(slot(type), ratio));
		if (shown > 0) {
			properties.attributes(ItemAttributeModifiers.builder()
					.add(Attributes.ARMOR,
							new AttributeModifier(GoodOldTimes.id("ic2_armor." + type.getName().toLowerCase(Locale.ROOT)), shown, AttributeModifier.Operation.ADD_VALUE),
							EquipmentSlotGroup.bySlot(type.getSlot()))
					.build());
		}
		return properties;
	}

	/** The slot of {@link ArmorRule} for a worn type. */
	public static ArmorRule.Slot slot(ArmorType type) {
		return switch (type) {
			case HELMET -> ArmorRule.Slot.HELMET;
			case CHESTPLATE, BODY -> ArmorRule.Slot.CHESTPLATE;
			case LEGGINGS -> ArmorRule.Slot.LEGGINGS;
			case BOOTS -> ArmorRule.Slot.BOOTS;
		};
	}

	@Override
	public ElectricSpec spec() {
		return spec;
	}

	public double ratio() {
		return ratio;
	}

	public int euPerDamage() {
		return euPerDamage;
	}

	/** Nothing of a source that passes the game's armour step, nor in a slot other than its own. */
	@Override
	public double share(ItemStack stack, ArmorRule.Slot worn, DamageSource source, double hit) {
		return worn == slot && !Ic2ArmorDamage.bypassesArmor(source) ? ArmorRule.share(slot, ratio) : 0;
	}

	@Override
	public int limit(ItemStack stack) {
		return ArmorRule.limit(Ic2Electric.charge(stack), euPerDamage);
	}

	/** Spends the points held times the EU per damage, past the transfer limit; all it has when that is not enough. */
	@Override
	public void pay(ItemStack stack, LivingEntity wearer, EquipmentSlot worn, double absorbed) {
		Ic2Electric.discharge(stack, ArmorRule.energy(absorbed, euPerDamage), Integer.MAX_VALUE, true, false);
	}

	@Override
	public int shownArmor(ItemStack stack, ArmorRule.Slot worn) {
		return worn == slot ? ArmorRule.display(ArmorRule.share(slot, ratio)) : 0;
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return Ic2Electric.barVisible(stack);
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Ic2Electric.barWidth(stack);
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return Ic2Electric.barColor(stack);
	}
}
