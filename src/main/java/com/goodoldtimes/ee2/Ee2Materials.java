package com.goodoldtimes.ee2;

import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Registration of the plain blocks and items of Equivalent Exchange 2 materials; each creative tab lists its items in this order. */
public final class Ee2Materials {
	public static final Block DARK_MATTER_BLOCK = CoreBlocks.register("dark_matter_block", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_BLACK)
			.requiresCorrectToolForDrops()
			.strength(1000000.0F, 1000000.0F)
			.pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final Block RED_MATTER_BLOCK = CoreBlocks.register("red_matter_block", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_RED)
			.requiresCorrectToolForDrops()
			.strength(2000000.0F, 2000000.0F)
			.pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	public static final BlockItem DARK_MATTER_BLOCK_ITEM = CoreItems.register("dark_matter_block", properties -> new BlockItem(DARK_MATTER_BLOCK, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem RED_MATTER_BLOCK_ITEM = CoreItems.register("red_matter_block", properties -> new BlockItem(RED_MATTER_BLOCK, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	public static final Item LOW_COVALENCE_DUST = CoreItems.register("low_covalence_dust", Item::new, new Item.Properties());
	public static final Item MEDIUM_COVALENCE_DUST = CoreItems.register("medium_covalence_dust", Item::new, new Item.Properties());
	public static final Item HIGH_COVALENCE_DUST = CoreItems.register("high_covalence_dust", Item::new, new Item.Properties());
	public static final Item ALCHEMICAL_COAL = CoreItems.register("alchemical_coal", Item::new, new Item.Properties());
	public static final Item MOBIUS_FUEL = CoreItems.register("mobius_fuel", Item::new, new Item.Properties());
	public static final Item AETERNALIS_FUEL = CoreItems.register("aeternalis_fuel", Item::new, new Item.Properties());
	public static final Item DARK_MATTER = CoreItems.register("dark_matter", Item::new, new Item.Properties());
	public static final Item RED_MATTER = CoreItems.register("red_matter", Item::new, new Item.Properties());
	public static final Item IRON_BAND = CoreItems.register("iron_band", Item::new, new Item.Properties());

	private Ee2Materials() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, LOW_COVALENCE_DUST, MEDIUM_COVALENCE_DUST,
				HIGH_COVALENCE_DUST, ALCHEMICAL_COAL, MOBIUS_FUEL, AETERNALIS_FUEL, DARK_MATTER, RED_MATTER,
				DARK_MATTER_BLOCK_ITEM, RED_MATTER_BLOCK_ITEM, IRON_BAND);
	}
}
