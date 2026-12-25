package com.goodoldtimes.ee2.ring;

import com.goodoldtimes.ee2.power.PowerPayer;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The Gem of Eternal Density: switched on, it turns the common blocks of the inventory into matter; off, it gives back what it holds. */
public class EternalDensityItem extends SwitchedItem {
	public EternalDensityItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public boolean hasDuration() {
		return true;
	}

	@Override
	public void renew(ItemStack stack, ServerPlayer player) {
		PowerPayer.setDuration(player, this, BlackHoleBandItem.FREE_TICKS);
	}

	@Override
	public void passive(ItemStack stack, ServerLevel level, ServerPlayer player) {
		if (!isActive(stack)) {
			Density.release(stack, player);
		}
	}

	@Override
	public void active(ItemStack stack, ServerLevel level, ServerPlayer player) {
		Density.condense(stack, player);
	}
}
