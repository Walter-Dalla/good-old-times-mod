package com.goodoldtimes.ironchests;

import java.util.EnumMap;
import java.util.Map;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registration of Iron Chests: the five chest blocks and their items, the one block entity type
 * they share, and their place in the creative tab. Ids come from {@link ChestVariant#id()}.
 */
public final class IronChests {
	private static final Map<ChestVariant, IronChestBlock> BLOCKS = new EnumMap<>(ChestVariant.class);
	private static final Map<ChestVariant, BlockItem> ITEMS = new EnumMap<>(ChestVariant.class);

	static {
		for (ChestVariant variant : ChestVariant.values()) {
			IronChestBlock block = registerBlock(variant);
			BLOCKS.put(variant, block);
			ITEMS.put(variant, CoreItems.register(variant.id(), properties -> new BlockItem(block, properties),
					new Item.Properties().useBlockDescriptionPrefix()));
		}
	}

	/** One type for the five chests, id {@code good-old-times:iron_chest}. */
	public static final BlockEntityType<IronChestBlockEntity> BLOCK_ENTITY_TYPE = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("iron_chest"),
			FabricBlockEntityTypeBuilder.create(IronChestBlockEntity::new, BLOCKS.values().toArray(Block[]::new)).build());

	private IronChests() {
	}

	/** Called once from {@code GoodOldTimes.onInitialize}, after {@code Core.register()}. */
	public static void register() {
		for (ChestVariant variant : ChestVariant.values()) {
			CoreCreativeTab.add(ITEMS.get(variant));
		}
	}

	public static IronChestBlock block(ChestVariant variant) {
		return BLOCKS.get(variant);
	}

	public static BlockItem item(ChestVariant variant) {
		return ITEMS.get(variant);
	}

	private static IronChestBlock registerBlock(ChestVariant variant) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, GoodOldTimes.id(variant.id()));
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.strength(3.0F)
				.sound(BlockSoundSets.METAL)
				.requiresCorrectToolForDrops()
				.setId(key);
		return Registry.register(BuiltInRegistries.BLOCK, key, new IronChestBlock(variant, properties));
	}
}
