package com.goodoldtimes.forestry;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.forestry.factory.LiquidContainers;

import net.minecraft.world.item.Item;

/** A can or a capsule of Forestry, empty or filled with one bucket of a liquid. */
public class LiquidContainerItem extends Item {
	private final LiquidContainers.@Nullable Row row;

	/** @param row the row this item is the filled form of, or null for an empty container */
	public LiquidContainerItem(LiquidContainers.@Nullable Row row, Properties properties) {
		super(properties);
		this.row = row;
	}

	/** What this container holds and what it is when empty; null for an empty container. */
	public LiquidContainers.@Nullable Row row() {
		return row;
	}
}
