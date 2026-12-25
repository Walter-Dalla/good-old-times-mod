package com.goodoldtimes.ee2.device;

import java.util.List;

import com.goodoldtimes.ee2.Ee2Emc;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.ShelfMushroomBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.SlabType;

/** The EMC value of a block in the world. */
public final class BlockValue {
	private static final List<IntegerProperty> AMOUNTS = List.of(BlockStateProperties.CANDLES, BlockStateProperties.PICKLES, BlockStateProperties.EGGS,
			BlockStateProperties.FLOWER_AMOUNT, BlockStateProperties.SEGMENT_AMOUNT, BlockStateProperties.LAYERS);

	private BlockValue() {
	}

	/** The value of the block's own item; 0 = it has none, or only an item that places it. */
	public static int of(Block block) {
		return isTheBlock(block) ? Ee2Emc.of(new ItemStack(block)) : 0;
	}

	/** The value the eye credits for a block it changes: none for one that holds several of its item, which would be lost. */
	public static int asSource(BlockState state) {
		return holdsSeveral(state) ? 0 : of(state.getBlock());
	}

	/** Whether the state is several of the block's item in one place, as a double slab, a cluster of candles or lichen on two faces. */
	public static boolean holdsSeveral(BlockState state) {
		return state.getOptionalValue(BlockStateProperties.SLAB_TYPE).orElse(SlabType.BOTTOM) == SlabType.DOUBLE
				|| state.getBlock() instanceof MultifaceBlock && MultifaceBlock.availableFaces(state).size() > 1
				|| state.is(Blocks.SHELF_MUSHROOM) && state.getValue(ShelfMushroomBlock.AGE) > 0
				|| AMOUNTS.stream().anyMatch(amount -> state.getOptionalValue(amount).orElse(1) > 1);
	}

	public static boolean isTheBlock(Block block) {
		return block.asItem() != Items.AIR && MercurialRule.isTheBlock(BuiltInRegistries.ITEM.getKey(block.asItem()).toString(),
				BuiltInRegistries.BLOCK.getKey(block).toString());
	}
}
