package com.goodoldtimes.redpower;

import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

/**
 * RedPower 2's ores, their gems and the gem blocks. The emerald, copper and tin of the original
 * are the game's and the core's. The creative tab lists them in this order.
 */
public final class RedPowerOres {
	public static final Block RUBY_ORE = ore("ruby_ore", CoreBlocks.Tier.IRON);
	public static final Block SAPPHIRE_ORE = ore("sapphire_ore", CoreBlocks.Tier.IRON);
	/** Smelts to the core's silver ingot. */
	public static final Block SILVER_ORE = ore("silver_ore", CoreBlocks.Tier.STONE);
	public static final Block TUNGSTEN_ORE = ore("tungsten_ore", CoreBlocks.Tier.IRON);
	public static final Block NIKOLITE_ORE = ore("nikolite_ore", CoreBlocks.Tier.IRON);
	public static final Block RUBY_BLOCK = gemBlock("ruby_block");
	public static final Block SAPPHIRE_BLOCK = gemBlock("sapphire_block");

	public static final BlockItem RUBY_ORE_ITEM = blockItem("ruby_ore", RUBY_ORE);
	public static final BlockItem SAPPHIRE_ORE_ITEM = blockItem("sapphire_ore", SAPPHIRE_ORE);
	public static final BlockItem SILVER_ORE_ITEM = blockItem("silver_ore", SILVER_ORE);
	public static final BlockItem TUNGSTEN_ORE_ITEM = blockItem("tungsten_ore", TUNGSTEN_ORE);
	public static final BlockItem NIKOLITE_ORE_ITEM = blockItem("nikolite_ore", NIKOLITE_ORE);
	public static final BlockItem RUBY_BLOCK_ITEM = blockItem("ruby_block", RUBY_BLOCK);
	public static final BlockItem SAPPHIRE_BLOCK_ITEM = blockItem("sapphire_block", SAPPHIRE_BLOCK);

	public static final Item RUBY = CoreItems.register("ruby", Item::new, new Item.Properties());
	public static final Item SAPPHIRE = CoreItems.register("sapphire", Item::new, new Item.Properties());
	public static final Item NIKOLITE = CoreItems.register("nikolite", Item::new, new Item.Properties());

	private RedPowerOres() {
	}

	/** Hardness 3, resistance 3 (1.2.5's 5 on today's scale), as the core's tin ore. */
	private static Block ore(String path, CoreBlocks.Tier tier) {
		return CoreBlocks.register(path, Block::new, BlockBehaviour.Properties.of()
				.mapColor(MapColor.STONE)
				.instrument(NoteBlockInstrument.BASEDRUM)
				.requiresCorrectToolForDrops()
				.strength(3.0F, 3.0F), CoreBlocks.Tool.PICKAXE, tier);
	}

	/** Block of nine gems: hardness 5, resistance 6 (1.2.5's 10 on today's scale), metal sound, an iron pickaxe. */
	private static Block gemBlock(String path) {
		return CoreBlocks.register(path, Block::new, BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.requiresCorrectToolForDrops()
				.strength(5.0F, 6.0F)
				.sound(BlockSoundSets.METAL), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.IRON);
	}

	private static BlockItem blockItem(String path, Block block) {
		return CoreItems.register(path, properties -> new BlockItem(block, properties), new Item.Properties().useBlockDescriptionPrefix());
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_WORLD, RUBY_ORE_ITEM, SAPPHIRE_ORE_ITEM, SILVER_ORE_ITEM, TUNGSTEN_ORE_ITEM, NIKOLITE_ORE_ITEM,
				RUBY_BLOCK_ITEM, SAPPHIRE_BLOCK_ITEM);
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_CORE, RUBY, SAPPHIRE, NIKOLITE);
	}
}
