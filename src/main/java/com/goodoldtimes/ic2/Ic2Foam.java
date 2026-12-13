package com.goodoldtimes.ic2;

import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registration of the IndustrialCraft 2 construction foam (spec:
 * {@code docs/modpack/industrialcraft-2-espuma.md}); called from {@link Ic2#register()}. Other
 * lanes read the public fields.
 */
public final class Ic2Foam {
	/**
	 * Hardness 0.01 and 1.2.5's blast resistance 10 (6 on today's scale, as in
	 * {@code industrialcraft-2-construcao.md}), wool sound, no collision, lets light through,
	 * drops nothing, ticks at random.
	 */
	public static final FoamBlock CONSTRUCTION_FOAM = CoreBlocks.register("construction_foam", FoamBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOL)
			.strength(0.01F, 6.0F)
			.sound(BlockSoundSets.WOOL)
			.noCollision()
			.noOcclusion()
			.noLootTable()
			.randomTicks(), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final BlockItem CONSTRUCTION_FOAM_ITEM = CoreItems.register("construction_foam",
			properties -> new BlockItem(CONSTRUCTION_FOAM, properties), new Item.Properties().useBlockDescriptionPrefix());
	/**
	 * Hardness 3 and 1.2.5's blast resistance 30 (18 on today's scale), stone sound, a stone
	 * pickaxe, drops nothing (not even to Silk Touch); no item.
	 */
	public static final FoamWallBlock CONSTRUCTION_FOAM_WALL = CoreBlocks.register("construction_foam_wall", FoamWallBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.STONE)
					.requiresCorrectToolForDrops()
					.strength(3.0F, 18.0F)
					.sound(BlockSoundSets.STONE)
					.noLootTable(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.STONE);

	private Ic2Foam() {
	}

	static void register() {
		CoreCreativeTab.add(CONSTRUCTION_FOAM_ITEM);
	}
}
