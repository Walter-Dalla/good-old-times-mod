package com.goodoldtimes.ee2;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ee2.armor.MatterArmorItem;
import com.goodoldtimes.ee2.armor.MatterArmorRule.Matter;
import com.goodoldtimes.ee2.armor.RedPlusKeys;
import com.goodoldtimes.ee2.armor.RedPlusPassives;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorType;

/** Registration of the matter armour of Equivalent Exchange 2; the creative tab lists it in this order. */
public final class Ee2Armor {
	public static final MatterArmorItem DARK_MATTER_HELMET = piece("dark_matter_helmet", Matter.DARK, ArmorType.HELMET);
	public static final MatterArmorItem DARK_MATTER_CHESTPLATE = piece("dark_matter_chestplate", Matter.DARK, ArmorType.CHESTPLATE);
	public static final MatterArmorItem DARK_MATTER_LEGGINGS = piece("dark_matter_leggings", Matter.DARK, ArmorType.LEGGINGS);
	public static final MatterArmorItem DARK_MATTER_BOOTS = piece("dark_matter_boots", Matter.DARK, ArmorType.BOOTS);
	public static final MatterArmorItem RED_MATTER_HELMET = piece("red_matter_helmet", Matter.RED, ArmorType.HELMET);
	public static final MatterArmorItem RED_MATTER_CHESTPLATE = piece("red_matter_chestplate", Matter.RED, ArmorType.CHESTPLATE);
	public static final MatterArmorItem RED_MATTER_LEGGINGS = piece("red_matter_leggings", Matter.RED, ArmorType.LEGGINGS);
	public static final MatterArmorItem RED_MATTER_BOOTS = piece("red_matter_boots", Matter.RED, ArmorType.BOOTS);
	public static final MatterArmorItem ABYSS_HELMET = piece("abyss_helmet", Matter.RED_PLUS, ArmorType.HELMET);
	public static final MatterArmorItem INFERNAL_ARMOR = piece("infernal_armor", Matter.RED_PLUS, ArmorType.CHESTPLATE);
	public static final MatterArmorItem GRAVITY_GREAVES = piece("gravity_greaves", Matter.RED_PLUS, ArmorType.LEGGINGS);
	public static final MatterArmorItem HURRICANE_BOOTS = piece("hurricane_boots", Matter.RED_PLUS, ArmorType.BOOTS);

	private Ee2Armor() {
	}

	private static MatterArmorItem piece(String id, Matter matter, ArmorType type) {
		return CoreItems.register(id, properties -> new MatterArmorItem(properties, matter, type), new Item.Properties());
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, DARK_MATTER_HELMET, DARK_MATTER_CHESTPLATE,
				DARK_MATTER_LEGGINGS, DARK_MATTER_BOOTS, RED_MATTER_HELMET, RED_MATTER_CHESTPLATE,
				RED_MATTER_LEGGINGS, RED_MATTER_BOOTS, ABYSS_HELMET, INFERNAL_ARMOR, GRAVITY_GREAVES,
				HURRICANE_BOOTS);
		RedPlusPassives.register();
		Ee2Power.setArmorKeys(new RedPlusKeys());
	}
}
