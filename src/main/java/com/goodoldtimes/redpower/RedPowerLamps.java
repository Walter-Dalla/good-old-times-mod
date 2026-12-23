package com.goodoldtimes.redpower;

import java.util.List;

import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Registration of the plain blocks and items of RedPower lighting; each creative tab lists its items in this order. */
public final class RedPowerLamps {
	public static final LampBlock WHITE_LAMP = CoreBlocks.register("white_lamp", LampBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.strength(0.5F, 0.5F)
			.lightLevel(state -> state.getValue(LampBlock.LIT) ? LampBlock.LIGHT : 0), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final LampBlock ORANGE_LAMP = CoreBlocks.register("orange_lamp", LampBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.strength(0.5F, 0.5F)
			.lightLevel(state -> state.getValue(LampBlock.LIT) ? LampBlock.LIGHT : 0), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final LampBlock MAGENTA_LAMP = CoreBlocks.register("magenta_lamp", LampBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.strength(0.5F, 0.5F)
			.lightLevel(state -> state.getValue(LampBlock.LIT) ? LampBlock.LIGHT : 0), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final LampBlock LIGHT_BLUE_LAMP = CoreBlocks.register("light_blue_lamp", LampBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.strength(0.5F, 0.5F)
			.lightLevel(state -> state.getValue(LampBlock.LIT) ? LampBlock.LIGHT : 0), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final LampBlock YELLOW_LAMP = CoreBlocks.register("yellow_lamp", LampBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.strength(0.5F, 0.5F)
			.lightLevel(state -> state.getValue(LampBlock.LIT) ? LampBlock.LIGHT : 0), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final LampBlock LIME_LAMP = CoreBlocks.register("lime_lamp", LampBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.strength(0.5F, 0.5F)
			.lightLevel(state -> state.getValue(LampBlock.LIT) ? LampBlock.LIGHT : 0), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final LampBlock PINK_LAMP = CoreBlocks.register("pink_lamp", LampBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.strength(0.5F, 0.5F)
			.lightLevel(state -> state.getValue(LampBlock.LIT) ? LampBlock.LIGHT : 0), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final LampBlock GRAY_LAMP = CoreBlocks.register("gray_lamp", LampBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.strength(0.5F, 0.5F)
			.lightLevel(state -> state.getValue(LampBlock.LIT) ? LampBlock.LIGHT : 0), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final LampBlock LIGHT_GRAY_LAMP = CoreBlocks.register("light_gray_lamp", LampBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.strength(0.5F, 0.5F)
			.lightLevel(state -> state.getValue(LampBlock.LIT) ? LampBlock.LIGHT : 0), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final LampBlock CYAN_LAMP = CoreBlocks.register("cyan_lamp", LampBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.strength(0.5F, 0.5F)
			.lightLevel(state -> state.getValue(LampBlock.LIT) ? LampBlock.LIGHT : 0), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final LampBlock PURPLE_LAMP = CoreBlocks.register("purple_lamp", LampBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.strength(0.5F, 0.5F)
			.lightLevel(state -> state.getValue(LampBlock.LIT) ? LampBlock.LIGHT : 0), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final LampBlock BLUE_LAMP = CoreBlocks.register("blue_lamp", LampBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.strength(0.5F, 0.5F)
			.lightLevel(state -> state.getValue(LampBlock.LIT) ? LampBlock.LIGHT : 0), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final LampBlock BROWN_LAMP = CoreBlocks.register("brown_lamp", LampBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.strength(0.5F, 0.5F)
			.lightLevel(state -> state.getValue(LampBlock.LIT) ? LampBlock.LIGHT : 0), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final LampBlock GREEN_LAMP = CoreBlocks.register("green_lamp", LampBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.strength(0.5F, 0.5F)
			.lightLevel(state -> state.getValue(LampBlock.LIT) ? LampBlock.LIGHT : 0), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final LampBlock RED_LAMP = CoreBlocks.register("red_lamp", LampBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.strength(0.5F, 0.5F)
			.lightLevel(state -> state.getValue(LampBlock.LIT) ? LampBlock.LIGHT : 0), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final LampBlock BLACK_LAMP = CoreBlocks.register("black_lamp", LampBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.strength(0.5F, 0.5F)
			.lightLevel(state -> state.getValue(LampBlock.LIT) ? LampBlock.LIGHT : 0), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);

	public static final BlockItem WHITE_LAMP_ITEM = CoreItems.register("white_lamp", properties -> new BlockItem(WHITE_LAMP, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem ORANGE_LAMP_ITEM = CoreItems.register("orange_lamp", properties -> new BlockItem(ORANGE_LAMP, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem MAGENTA_LAMP_ITEM = CoreItems.register("magenta_lamp", properties -> new BlockItem(MAGENTA_LAMP, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem LIGHT_BLUE_LAMP_ITEM = CoreItems.register("light_blue_lamp", properties -> new BlockItem(LIGHT_BLUE_LAMP, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem YELLOW_LAMP_ITEM = CoreItems.register("yellow_lamp", properties -> new BlockItem(YELLOW_LAMP, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem LIME_LAMP_ITEM = CoreItems.register("lime_lamp", properties -> new BlockItem(LIME_LAMP, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem PINK_LAMP_ITEM = CoreItems.register("pink_lamp", properties -> new BlockItem(PINK_LAMP, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem GRAY_LAMP_ITEM = CoreItems.register("gray_lamp", properties -> new BlockItem(GRAY_LAMP, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem LIGHT_GRAY_LAMP_ITEM = CoreItems.register("light_gray_lamp", properties -> new BlockItem(LIGHT_GRAY_LAMP, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem CYAN_LAMP_ITEM = CoreItems.register("cyan_lamp", properties -> new BlockItem(CYAN_LAMP, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem PURPLE_LAMP_ITEM = CoreItems.register("purple_lamp", properties -> new BlockItem(PURPLE_LAMP, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem BLUE_LAMP_ITEM = CoreItems.register("blue_lamp", properties -> new BlockItem(BLUE_LAMP, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem BROWN_LAMP_ITEM = CoreItems.register("brown_lamp", properties -> new BlockItem(BROWN_LAMP, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem GREEN_LAMP_ITEM = CoreItems.register("green_lamp", properties -> new BlockItem(GREEN_LAMP, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem RED_LAMP_ITEM = CoreItems.register("red_lamp", properties -> new BlockItem(RED_LAMP, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem BLACK_LAMP_ITEM = CoreItems.register("black_lamp", properties -> new BlockItem(BLACK_LAMP, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	public static final List<LampBlock> DYE_LAMP = List.of(WHITE_LAMP, ORANGE_LAMP, MAGENTA_LAMP, LIGHT_BLUE_LAMP, YELLOW_LAMP, LIME_LAMP, PINK_LAMP, GRAY_LAMP,
			LIGHT_GRAY_LAMP, CYAN_LAMP, PURPLE_LAMP, BLUE_LAMP, BROWN_LAMP, GREEN_LAMP, RED_LAMP, BLACK_LAMP);
	public static final List<BlockItem> DYE_LAMP_ITEM = List.of(WHITE_LAMP_ITEM, ORANGE_LAMP_ITEM, MAGENTA_LAMP_ITEM, LIGHT_BLUE_LAMP_ITEM, YELLOW_LAMP_ITEM,
			LIME_LAMP_ITEM, PINK_LAMP_ITEM, GRAY_LAMP_ITEM, LIGHT_GRAY_LAMP_ITEM, CYAN_LAMP_ITEM,
			PURPLE_LAMP_ITEM, BLUE_LAMP_ITEM, BROWN_LAMP_ITEM, GREEN_LAMP_ITEM, RED_LAMP_ITEM, BLACK_LAMP_ITEM);

	private RedPowerLamps() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_LIGHTING, WHITE_LAMP_ITEM, ORANGE_LAMP_ITEM, MAGENTA_LAMP_ITEM,
				LIGHT_BLUE_LAMP_ITEM, YELLOW_LAMP_ITEM, LIME_LAMP_ITEM, PINK_LAMP_ITEM, GRAY_LAMP_ITEM,
				LIGHT_GRAY_LAMP_ITEM, CYAN_LAMP_ITEM, PURPLE_LAMP_ITEM, BLUE_LAMP_ITEM, BROWN_LAMP_ITEM,
				GREEN_LAMP_ITEM, RED_LAMP_ITEM, BLACK_LAMP_ITEM);
	}
}
