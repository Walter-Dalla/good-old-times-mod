package com.goodoldtimes.ic2;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.ic2.item.ElectricSpec;
import com.goodoldtimes.ic2.item.JetpackRule;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;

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
	/** Worn look of the nano suit (body and leggings layers). */
	public static final ResourceKey<EquipmentAsset> NANO_ASSET = asset("nano");

	/** Worn looks of the batpack, the lappack, the solar helmet and the static boots (body layer). */
	public static final ResourceKey<EquipmentAsset> BATPACK_ASSET = asset("batpack");
	public static final ResourceKey<EquipmentAsset> LAPPACK_ASSET = asset("lappack");
	public static final ResourceKey<EquipmentAsset> SOLAR_ASSET = asset("solar");
	public static final ResourceKey<EquipmentAsset> STATIC_ASSET = asset("static");
	/** Worn look of the fuel jetpack (body layer). */
	public static final ResourceKey<EquipmentAsset> JETPACK_ASSET = asset("jetpack");
	/** Worn look of the electric jetpack (body layer). */
	public static final ResourceKey<EquipmentAsset> ELECTRIC_JETPACK_ASSET = asset("electric_jetpack");
	/** Worn look of the quantum suit (body and leggings layers). */
	public static final ResourceKey<EquipmentAsset> QUANTUM_ASSET = asset("quantum");

	/** The nano suit's four numbers: 100000 EU, transfer limit 160, tier 2, gives no energy. */
	private static final ElectricSpec NANO = new ElectricSpec(100000, 160, 2, false);
	/** The packs give energy and protect nothing: ratio 0, no EU per damage. */
	private static final ElectricSpec BATPACK_SPEC = new ElectricSpec(60000, 100, 1, true);
	private static final ElectricSpec LAPPACK_SPEC = new ElectricSpec(300000, 250, 2, true);
	private static final double NANO_RATIO = 1.0;
	private static final int NANO_EU_PER_DAMAGE = 40;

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
	public static final ElectricArmorItem NANO_HELMET = nano("nano_helmet", ArmorType.HELMET);
	public static final ElectricArmorItem NANO_CHESTPLATE = nano("nano_chestplate", ArmorType.CHESTPLATE);
	public static final ElectricArmorItem NANO_LEGGINGS = nano("nano_leggings", ArmorType.LEGGINGS);
	public static final ElectricArmorItem NANO_BOOTS = nano("nano_boots", ArmorType.BOOTS);
	public static final ElectricArmorItem BATPACK = electric("batpack", ArmorType.CHESTPLATE, BATPACK_SPEC, 0.0, 0, BATPACK_ASSET);
	public static final ElectricArmorItem LAPPACK = electric("lappack", ArmorType.CHESTPLATE, LAPPACK_SPEC, 0.0, 0, LAPPACK_ASSET);
	/** No protection, no durability, not enchantable, not repairable. */
	public static final SolarHelmetItem SOLAR_HELMET = CoreItems.register("solar_helmet", SolarHelmetItem::new,
			silent(new Item.Properties().stacksTo(1), ArmorType.HELMET, SOLAR_ASSET, false));
	/** No protection, no durability, not enchantable, not repairable. */
	public static final StaticBootsItem STATIC_BOOTS = CoreItems.register("static_boots", StaticBootsItem::new,
			silent(new Item.Properties().stacksTo(1), ArmorType.BOOTS, STATIC_ASSET, false));
	public static final Item FUEL_CAN = CoreItems.register("fuel_can", Item::new, new Item.Properties());
	/** One to a stack; burnt or used in a recipe it gives the empty can back. */
	public static final FilledFuelCanItem FILLED_FUEL_CAN = CoreItems.register("filled_fuel_can", FilledFuelCanItem::new,
			new Item.Properties().stacksTo(1).craftRemainder(FUEL_CAN));
	/** No protection, no durability, not enchantable, not repairable; its fuel is a component. */
	public static final JetpackItem JETPACK = CoreItems.register("jetpack", JetpackItem::new,
			silent(new Item.Properties().stacksTo(1), ArmorType.CHESTPLATE, JETPACK_ASSET, false));
	/** No protection, no durability, not enchantable, not repairable; its charge is EU. */
	public static final JetpackItem.Electric ELECTRIC_JETPACK = CoreItems.register("electric_jetpack", JetpackItem.Electric::new,
			silent(new Item.Properties().stacksTo(1), ArmorType.CHESTPLATE, ELECTRIC_JETPACK_ASSET, false));
	public static final QuantumArmorItem QUANTUM_HELMET = quantum("quantum_helmet", ArmorType.HELMET);
	public static final QuantumArmorItem QUANTUM_CHESTPLATE = quantum("quantum_chestplate", ArmorType.CHESTPLATE);
	public static final QuantumArmorItem QUANTUM_LEGGINGS = quantum("quantum_leggings", ArmorType.LEGGINGS);
	public static final QuantumArmorItem QUANTUM_BOOTS = quantum("quantum_boots", ArmorType.BOOTS);

	private Ic2Armor() {
	}

	private static ResourceKey<EquipmentAsset> asset(String name) {
		return ResourceKey.create(EquipmentAssets.ROOT_ID, GoodOldTimes.id(name));
	}

	private static ElectricArmorItem nano(String path, ArmorType type) {
		return electric(path, type, NANO, NANO_RATIO, NANO_EU_PER_DAMAGE, NANO_ASSET);
	}

	/** A quantum piece: rarity uncommon, look {@link #QUANTUM_ASSET}. */
	private static QuantumArmorItem quantum(String path, ArmorType type) {
		return CoreItems.register(path, properties -> new QuantumArmorItem(properties, type),
				ElectricArmorItem.properties(type, QuantumArmorItem.ratio(type), QUANTUM_ASSET).rarity(Rarity.UNCOMMON));
	}

	private static ElectricArmorItem electric(String path, ArmorType type, ElectricSpec spec, double ratio, int euPerDamage,
			ResourceKey<EquipmentAsset> asset) {
		return CoreItems.register(path, properties -> new ElectricArmorItem(properties, spec, ElectricArmorItem.slot(type), ratio, euPerDamage),
				ElectricArmorItem.properties(type, ratio, asset));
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
		return List.of(IRIDIUM_PLATE, BRONZE_HELMET, BRONZE_CHESTPLATE, BRONZE_LEGGINGS, BRONZE_BOOTS, COMPOSITE_VEST, RUBBER_BOOTS,
				NANO_HELMET, NANO_CHESTPLATE, NANO_LEGGINGS, NANO_BOOTS, BATPACK, LAPPACK, SOLAR_HELMET, STATIC_BOOTS,
				FUEL_CAN, FILLED_FUEL_CAN, JETPACK, ELECTRIC_JETPACK, QUANTUM_HELMET, QUANTUM_CHESTPLATE, QUANTUM_LEGGINGS, QUANTUM_BOOTS);
	}

	public static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, IRIDIUM_PLATE, BRONZE_HELMET, BRONZE_CHESTPLATE, BRONZE_LEGGINGS, BRONZE_BOOTS, COMPOSITE_VEST, RUBBER_BOOTS);
		Ic2Electric.addToCreativeTab(CoreCreativeTab.Tab.IC2, NANO_HELMET, NANO_CHESTPLATE, NANO_LEGGINGS, NANO_BOOTS, BATPACK, LAPPACK);
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, SOLAR_HELMET, STATIC_BOOTS, FUEL_CAN);
		// The filled can and the fuel jetpack are only listed full, as 1.2.5 listed them.
		CreativeModeTabEvents.modifyOutputEvent(CoreCreativeTab.key(CoreCreativeTab.Tab.IC2)).register(output -> output.insertAfter(FUEL_CAN,
				FilledFuelCanItem.filled(FILLED_FUEL_CAN, FilledFuelCanItem.CREATIVE_VALUE), JetpackItem.withFuel(JETPACK, JetpackRule.FUEL_FULL)));
		Ic2Electric.addToCreativeTab(CoreCreativeTab.Tab.IC2, ELECTRIC_JETPACK, QUANTUM_HELMET, QUANTUM_CHESTPLATE, QUANTUM_LEGGINGS, QUANTUM_BOOTS);
		Ic2Quantum.register();
	}
}
