package com.goodoldtimes.forestry;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Registration of the apiarist's chest and armour ({@code docs/modpack/forestry-apicultor.md}). */
public final class ForestryApiarist {
	/** The id of the chest's block, item, block entity type and menu. */
	public static final String CHEST_ID = "apiarist_chest";

	public static final FactoryMachineBlock CHEST = CoreBlocks.register(CHEST_ID, ChestBlock::new, FactoryMachineBlock.machineProperties(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem CHEST_ITEM = CoreItems.register(CHEST_ID, properties -> new BlockItem(CHEST, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockEntityType<ApiaristChestBlockEntity> CHEST_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(CHEST_ID), FabricBlockEntityTypeBuilder.create(ApiaristChestBlockEntity::new, CHEST).build());
	public static final MenuType<ApiaristChestMenu> CHEST_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(CHEST_ID),
			new MenuType<>(ApiaristChestMenu::client, FeatureFlags.VANILLA_SET));

	/** Worn look of the armour (body and leggings layers). */
	public static final ResourceKey<EquipmentAsset> ARMOR_ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID, GoodOldTimes.id("apiarist"));
	/** How much each piece takes before it breaks, whatever its slot. */
	private static final int ARMOR_DURABILITY = 100;
	/**
	 * The cloth of 1.2.5 in numbers: defence 1/3/2/1, enchant value 15. The durability, the repair item and
	 * the equip sound are replaced on each piece.
	 */
	private static final ArmorMaterial ARMOR = new ArmorMaterial(5, ArmorMaterials.makeDefense(1, 2, 3, 1, 3), 15,
			SoundEvents.ARMOR_EQUIP_GENERIC, 0.0F, 0.0F, ItemTags.REPAIRS_LEATHER_ARMOR, ARMOR_ASSET);
	public static final Item HELMET = armor("apiarist_helmet", ArmorType.HELMET);
	public static final Item CHESTPLATE = armor("apiarist_chestplate", ArmorType.CHESTPLATE);
	public static final Item LEGGINGS = armor("apiarist_leggings", ArmorType.LEGGINGS);
	public static final Item BOOTS = armor("apiarist_boots", ArmorType.BOOTS);

	private ForestryApiarist() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, CHEST_ITEM);
		armor().forEach(piece -> CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, piece));
		// The chest uses no MJ, so engines and power pipes must not find a receiver in it.
		ItemStorage.SIDED.registerForBlockEntity(ContainerStorage::of, CHEST_ENTITY);
	}

	/** The four pieces, from head to feet. */
	public static List<Item> armor() {
		return List.of(HELMET, CHESTPLATE, LEGGINGS, BOOTS);
	}

	/** A piece with no equip sound, as 1.2.5 had none. */
	private static Item armor(String id, ArmorType type) {
		return CoreItems.register(id, Item::new, new Item.Properties().humanoidArmor(ARMOR, type).durability(ARMOR_DURABILITY)
				.repairable(ForestryBeeProducts.WOVEN_SILK).component(DataComponents.EQUIPPABLE,
						Equippable.builder(type.getSlot()).noEquidSound().setAsset(ARMOR_ASSET).setDamageOnHurt(true).build()));
	}

	/** A machine that does nothing by itself, so it never ticks. */
	private static final class ChestBlock extends FactoryMachineBlock {
		private ChestBlock(Properties properties) {
			super(properties, ApiaristChestBlockEntity::new);
		}

		@Override
		public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
			return null;
		}
	}
}
