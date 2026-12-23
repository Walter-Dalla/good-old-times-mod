package com.goodoldtimes.redpower;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registration of RedPower 2's stones: marble, basalt, their bricks and the basalt cobblestone, in
 * the order the creative tab lists them, and the feature types of the marble and the
 * volcano in the world ({@link MarbleFeature}, {@link VolcanoFeature}).
 */
public final class RedPowerStone {
	public static final Block MARBLE = CoreBlocks.register("marble", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.requiresCorrectToolForDrops()
			.strength(1.0F, 6.0F), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final Block BASALT = CoreBlocks.register("basalt", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_BLACK)
			.requiresCorrectToolForDrops()
			.strength(2.5F, 12.0F), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final Block MARBLE_BRICK = CoreBlocks.register("marble_brick", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.requiresCorrectToolForDrops()
			.strength(1.0F, 6.0F), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final Block BASALT_COBBLESTONE = CoreBlocks.register("basalt_cobblestone", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_BLACK)
			.requiresCorrectToolForDrops()
			.strength(2.5F, 12.0F), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final Block BASALT_BRICK = CoreBlocks.register("basalt_brick", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_BLACK)
			.requiresCorrectToolForDrops()
			.strength(2.5F, 12.0F), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	public static final BlockItem MARBLE_ITEM = CoreItems.register("marble", properties -> new BlockItem(MARBLE, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem BASALT_ITEM = CoreItems.register("basalt", properties -> new BlockItem(BASALT, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem MARBLE_BRICK_ITEM = CoreItems.register("marble_brick", properties -> new BlockItem(MARBLE_BRICK, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem BASALT_COBBLESTONE_ITEM = CoreItems.register("basalt_cobblestone", properties -> new BlockItem(BASALT_COBBLESTONE, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem BASALT_BRICK_ITEM = CoreItems.register("basalt_brick", properties -> new BlockItem(BASALT_BRICK, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	/** The feature type of {@link MarbleFeature}, {@code good-old-times:marble}. */
	public static final MapCodec<MarbleFeature> MARBLE_TYPE = Registry.register(BuiltInRegistries.FEATURE_TYPE,
			GoodOldTimes.id("marble"), MarbleFeature.CODEC);
	/** The feature type of {@link VolcanoFeature}, {@code good-old-times:volcano}. */
	public static final MapCodec<VolcanoFeature> VOLCANO_TYPE = Registry.register(BuiltInRegistries.FEATURE_TYPE,
			GoodOldTimes.id("volcano"), VolcanoFeature.CODEC);

	private RedPowerStone() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_WORLD, MARBLE_ITEM, BASALT_ITEM, MARBLE_BRICK_ITEM, BASALT_COBBLESTONE_ITEM, BASALT_BRICK_ITEM);
	}
}
