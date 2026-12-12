package com.goodoldtimes.buildcraft;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** The block entity of the pipes that carry items, {@code good-old-times:item_pipe}. */
public class ItemPipeBlockEntity extends GenericPipeBlockEntity {
	public ItemPipeBlockEntity(BlockPos pos, BlockState state) {
		super(BuildCraftTransport.ITEM_PIPE, pos, state);
	}

	/** What the item lookup finds on {@code side}; null = no items go in on that face. */
	public @Nullable Storage<ItemVariant> itemStorage(Direction side) {
		return null;
	}
}
