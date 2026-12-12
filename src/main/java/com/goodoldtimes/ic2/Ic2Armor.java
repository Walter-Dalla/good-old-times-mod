package com.goodoldtimes.ic2;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.core.CoreTags;

import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

/**
 * Registration of the IndustrialCraft 2 armour pieces and what they need
 * ({@code docs/modpack/industrialcraft-2-armaduras.md}); called from {@link Ic2#register()}.
 */
public final class Ic2Armor {
	/** Worn look of the bronze pieces (body and leggings layers). */
	public static final ResourceKey<EquipmentAsset> BRONZE_ASSET = asset("bronze");
	/** Worn look of the composite vest (body layer). */
	public static final ResourceKey<EquipmentAsset> COMPOSITE_ASSET = asset("composite");
	/** Worn look of the rubber boots (body layer). */
	public static final ResourceKey<EquipmentAsset> RUBBER_ASSET = asset("rubber");

	/**
	 * Iron in numbers (§ Bronze e colete composto): defence 2/6/5/2, durability 15 times the game's
	 * per-piece table, enchant value 9, repaired with bronze ingots. The equip sound is replaced
	 * by none on each piece.
	 */
	private static final ArmorMaterial BRONZE = new ArmorMaterial(15, ArmorMaterials.makeDefense(2, 5, 6, 2, 5), 9,
			SoundEvents.ARMOR_EQUIP_GENERIC, 0.0F, 0.0F, CoreTags.BRONZE_INGOTS, BRONZE_ASSET);
	/**
	 * The composite vest: iron's defence, 50 times the game's chestplate durability (800), enchant
	 * value 12. Its repair tag is replaced by the advanced alloy on the item.
	 */
	private static final ArmorMaterial COMPOSITE = new ArmorMaterial(50, ArmorMaterials.makeDefense(2, 5, 6, 2, 5), 12,
			SoundEvents.ARMOR_EQUIP_GENERIC, 0.0F, 0.0F, ItemTags.REPAIRS_IRON_ARMOR, COMPOSITE_ASSET);

	/** The quantum suit's part. */
	public static final Item IRIDIUM_PLATE = CoreItems.register("iridium_plate", Item::new, new Item.Properties().rarity(Rarity.UNCOMMON));
	public static final Item BRONZE_HELMET = bronze("bronze_helmet", ArmorType.HELMET);
	public static final Item BRONZE_CHESTPLATE = bronze("bronze_chestplate", ArmorType.CHESTPLATE);
	public static final Item BRONZE_LEGGINGS = bronze("bronze_leggings", ArmorType.LEGGINGS);
	public static final Item BRONZE_BOOTS = bronze("bronze_boots", ArmorType.BOOTS);
	public static final Item COMPOSITE_VEST = CoreItems.register("composite_vest", Item::new,
			silent(new Item.Properties().humanoidArmor(COMPOSITE, ArmorType.CHESTPLATE), ArmorType.CHESTPLATE, COMPOSITE_ASSET, true)
					.repairable(Ic2Materials.ADVANCED_ALLOY));
	/** 64 uses of falling; not enchantable, not repairable, and the game's armour step never wears them. */
	public static final RubberBootsItem RUBBER_BOOTS = CoreItems.register("rubber_boots", RubberBootsItem::new,
			silent(new Item.Properties().durability(64), ArmorType.BOOTS, RUBBER_ASSET, false));

	private Ic2Armor() {
	}

	private static ResourceKey<EquipmentAsset> asset(String name) {
		return ResourceKey.create(EquipmentAssets.ROOT_ID, GoodOldTimes.id(name));
	}

	private static Item bronze(String path, ArmorType type) {
		return CoreItems.register(path, Item::new, silent(new Item.Properties().humanoidArmor(BRONZE, type), type, BRONZE_ASSET, true));
	}

	/**
	 * Makes the piece wearable in its slot with the given look and no equip sound (the items stay
	 * silent until the mod has its own sounds). {@code damageOnHurt} false keeps the game's armour
	 * step from wearing the piece out.
	 */
	static Item.Properties silent(Item.Properties properties, ArmorType type, ResourceKey<EquipmentAsset> asset, boolean damageOnHurt) {
		return properties.component(DataComponents.EQUIPPABLE,
				Equippable.builder(type.getSlot()).noEquidSound().setAsset(asset).setDamageOnHurt(damageOnHurt).build());
	}

	/** Every item of this class, in creative-tab order. */
	public static List<Item> items() {
		return List.of(IRIDIUM_PLATE, BRONZE_HELMET, BRONZE_CHESTPLATE, BRONZE_LEGGINGS, BRONZE_BOOTS, COMPOSITE_VEST, RUBBER_BOOTS);
	}

	public static void register() {
		CoreCreativeTab.add(IRIDIUM_PLATE, BRONZE_HELMET, BRONZE_CHESTPLATE, BRONZE_LEGGINGS, BRONZE_BOOTS, COMPOSITE_VEST, RUBBER_BOOTS);
	}
}
