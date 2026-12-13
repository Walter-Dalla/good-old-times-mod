package com.goodoldtimes.ic2;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registration of the IndustrialCraft 2 construction blocks (spec:
 * {@code docs/modpack/industrialcraft-2-construcao.md}); called from {@link Ic2#register()}. Other
 * lanes read the public fields. The creative tab lists the items in field order.
 */
public final class Ic2Construction {
	private static final List<Item> ITEMS = new ArrayList<>();

	/** Block of nine bronze ingots: hardness 4, resistance 4, metal, any pickaxe. */
	public static final Block BRONZE_BLOCK = metalBlock("bronze_block", MapColor.COLOR_ORANGE);
	public static final BlockItem BRONZE_BLOCK_ITEM = blockItem(BRONZE_BLOCK, "bronze_block");
	/** Block of nine uranium ingots; its top and bottom look different from its sides. */
	public static final Block URANIUM_BLOCK = metalBlock("uranium_block", MapColor.COLOR_GREEN);
	public static final BlockItem URANIUM_BLOCK_ITEM = blockItem(URANIUM_BLOCK, "uranium_block");

	private Ic2Construction() {
	}

	static void register() {
		CoreCreativeTab.add(ITEMS.toArray(ItemLike[]::new));
	}

	private static Block metalBlock(String id, MapColor color) {
		return CoreBlocks.register(id, Block::new, BlockBehaviour.Properties.of()
				.mapColor(color)
				.requiresCorrectToolForDrops()
				.strength(4.0F, 4.0F)
				.sound(BlockSoundSets.METAL), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	}

	private static BlockItem blockItem(Block block, String id) {
		BlockItem item = CoreItems.register(id, properties -> new BlockItem(block, properties), new Item.Properties().useBlockDescriptionPrefix());
		ITEMS.add(item);
		return item;
	}
}
