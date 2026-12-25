package com.goodoldtimes.ee2.device;

import com.goodoldtimes.ee2.Ee2Emc;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

/** The EMC value of a block in the world. */
public final class BlockValue {
	private BlockValue() {
	}

	/** The value of the block's own item; 0 = it has none, or only an item that places it. */
	public static int of(Block block) {
		return isTheBlock(block) ? Ee2Emc.of(new ItemStack(block)) : 0;
	}

	public static boolean isTheBlock(Block block) {
		return block.asItem() != Items.AIR && MercurialRule.isTheBlock(BuiltInRegistries.ITEM.getKey(block.asItem()).toString(),
				BuiltInRegistries.BLOCK.getKey(block).toString());
	}
}
