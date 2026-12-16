package com.goodoldtimes.ic2;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.construction.ScaffoldRule;

import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Registration of the IndustrialCraft 2 construction blocks (spec:
 * {@code docs/modpack/industrialcraft-2-construcao.md}); called from {@link Ic2#register()}. Other
 * lanes read the public fields. The creative tab lists the items in field order.
 */
public final class Ic2Construction {
	private static final List<Item> ITEMS = new ArrayList<>();
	/** The reinforced blocks' explosion resistance: 1.2.5's 150, as its explosion read it (150 x 3 / 5). */
	public static final float BLAST_RESISTANCE = 90.0F;

	/** Block of nine bronze ingots: hardness 4, resistance 4, metal, any pickaxe. */
	public static final Block BRONZE_BLOCK = metalBlock("bronze_block", MapColor.COLOR_ORANGE);
	public static final BlockItem BRONZE_BLOCK_ITEM = blockItem(BRONZE_BLOCK, "bronze_block");
	/** Block of nine uranium ingots; its top and bottom look different from its sides. */
	public static final Block URANIUM_BLOCK = metalBlock("uranium_block", MapColor.COLOR_GREEN);
	public static final BlockItem URANIUM_BLOCK_ITEM = blockItem(URANIUM_BLOCK, "uranium_block");

	/** Hardness 80 and the explosion resistance of 1.2.5's 150 (90 on today's scale); an iron pickaxe. */
	public static final Block REINFORCED_STONE = CoreBlocks.register("reinforced_stone", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.requiresCorrectToolForDrops()
			.strength(80.0F, BLAST_RESISTANCE)
			.sound(BlockSoundSets.METAL), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.IRON);
	public static final BlockItem REINFORCED_STONE_ITEM = blockItem(REINFORCED_STONE, "reinforced_stone");
	/** See-through, hardness 5, the reinforced stone's blast resistance; like the game's glass it drops only to Silk Touch. */
	public static final Block REINFORCED_GLASS = CoreBlocks.register("reinforced_glass", TransparentBlock::new, BlockBehaviour.Properties.of()
			.instrument(NoteBlockInstrument.HAT)
			.strength(5.0F, BLAST_RESISTANCE)
			.sound(BlockSoundSets.GLASS)
			.noOcclusion()
			.isValidSpawn(Blocks::never)
			.isRedstoneConductor(Blocks::never)
			.isSuffocating(Blocks::never)
			.isViewBlocking((state, level, pos, box) -> false), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final BlockItem REINFORCED_GLASS_ITEM = blockItem(REINFORCED_GLASS, "reinforced_glass");
	/** The game's door with the iron door's behaviour (only redstone opens it), hardness 50, an iron pickaxe. */
	public static final DoorBlock REINFORCED_DOOR = CoreBlocks.register("reinforced_door", properties -> new DoorBlock(BlockSetType.IRON, properties),
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.METAL)
					.requiresCorrectToolForDrops()
					.strength(50.0F, BLAST_RESISTANCE)
					.sound(BlockSoundSets.METAL)
					.noOcclusion()
					.pushReaction(PushReaction.POPPED), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.IRON);
	public static final DoubleHighBlockItem REINFORCED_DOOR_ITEM = item(CoreItems.register("reinforced_door",
			properties -> new DoubleHighBlockItem(REINFORCED_DOOR, properties), new Item.Properties().useBlockDescriptionPrefix()));

	/**
	 * Hardness 1.5 and 1.2.5's blast resistance 5 (3 on today's scale), metal, any pickaxe. Its shape
	 * depends on the neighbours (pole or joined), hence the dynamic shape.
	 */
	public static final IronFenceBlock IRON_FENCE = CoreBlocks.register("iron_fence", IronFenceBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.METAL)
			.requiresCorrectToolForDrops()
			.strength(1.5F, 3.0F)
			.sound(BlockSoundSets.METAL)
			.noOcclusion()
			.dynamicShape(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem IRON_FENCE_ITEM = blockItem(IRON_FENCE, "iron_fence");

	/** Hardness 0.8 and 1.2.5's blast resistance 2 (1.2 on today's scale), wool sound, no tool needed. */
	public static final RubberSheetBlock RUBBER_SHEET = CoreBlocks.register("rubber_sheet", RubberSheetBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_BLACK)
			.strength(0.8F, 1.2F)
			.sound(BlockSoundSets.WOOL), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final BlockItem RUBBER_SHEET_ITEM = blockItem(RUBBER_SHEET, "rubber_sheet");

	/** Wooden scaffold: hardness 0.5 and 1.2.5's blast resistance 0.2 (0.12 on today's scale), an axe mines it fast; it burns. */
	public static final ScaffoldBlock SCAFFOLD = CoreBlocks.register("scaffold", properties -> new ScaffoldBlock(ScaffoldRule.Kind.WOOD, properties),
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.WOOD)
					.instrument(NoteBlockInstrument.BASS)
					.strength(0.5F, 0.12F)
					.sound(BlockSoundSets.WOOD)
					.noOcclusion()
					.ignitedByLava(), CoreBlocks.Tool.AXE, CoreBlocks.Tier.ANY);
	public static final BlockItem SCAFFOLD_ITEM = blockItem(SCAFFOLD, "scaffold");
	/** Iron scaffold: hardness 0.8 and 1.2.5's blast resistance 10 (6 on today's scale), any pickaxe. */
	public static final ScaffoldBlock IRON_SCAFFOLD = CoreBlocks.register("iron_scaffold",
			properties -> new ScaffoldBlock(ScaffoldRule.Kind.IRON, properties), BlockBehaviour.Properties.of()
					.mapColor(MapColor.METAL)
					.requiresCorrectToolForDrops()
					.strength(0.8F, 6.0F)
					.sound(BlockSoundSets.METAL)
					.noOcclusion(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem IRON_SCAFFOLD_ITEM = blockItem(IRON_SCAFFOLD, "iron_scaffold");

	/** Fire odds of the wooden scaffold, 1.2.5's: chance to catch fire 8, to burn away 20 (the game's planks: 5 and 20). */
	static final int SCAFFOLD_IGNITE_ODDS = 8;
	static final int SCAFFOLD_BURN_ODDS = 20;

	private Ic2Construction() {
	}

	static void register() {
		FlammableBlockRegistry.getDefaultInstance().add(SCAFFOLD, SCAFFOLD_IGNITE_ODDS, SCAFFOLD_BURN_ODDS);
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, ITEMS.toArray(ItemLike[]::new));
	}

	private static Block metalBlock(String id, MapColor color) {
		return CoreBlocks.register(id, Block::new, BlockBehaviour.Properties.of()
				.mapColor(color)
				.requiresCorrectToolForDrops()
				.strength(4.0F, 4.0F)
				.sound(BlockSoundSets.METAL), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	}

	private static BlockItem blockItem(Block block, String id) {
		return item(CoreItems.register(id, properties -> new BlockItem(block, properties), new Item.Properties().useBlockDescriptionPrefix()));
	}

	private static <T extends Item> T item(T item) {
		ITEMS.add(item);
		return item;
	}
}
