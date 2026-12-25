package com.goodoldtimes.ee2.ring;

import com.goodoldtimes.ee2.power.PowerPayer;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** The Black Hole Band: switched on, it pulls what lies around the player, for free; a click removes a liquid. */
public class BlackHoleBandItem extends SwitchedItem {
	/** Ticks the free effect lasts before it is renewed. */
	static final int FREE_TICKS = 200;

	public BlackHoleBandItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public boolean hasDuration() {
		return true;
	}

	@Override
	public void renew(ItemStack stack, ServerPlayer player) {
		PowerPayer.setDuration(player, this, FREE_TICKS);
	}

	@Override
	public void active(ItemStack stack, ServerLevel level, ServerPlayer player) {
		BlackHole.pull(level, player);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		return BlackHole.drain(level, player, hand);
	}
}
