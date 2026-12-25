package com.goodoldtimes.ee2.element;

import com.goodoldtimes.ee2.Ee2Sounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The Evertide Amulet: water without end, and on the hotbar breath and flight in it. */
public class EvertideItem extends AmuletItem {
	public EvertideItem(Item.Properties properties) {
		super(properties, Blocks.WATER, Ee2Sounds.WATERBALL);
	}

	@Override
	boolean pay(ServerPlayer player) {
		return true;
	}

	@Override
	boolean fills(BlockState state) {
		return state.canBeReplaced();
	}

	@Override
	public void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
		swing(stack, player);
		sound(level, player, Ee2Sounds.WATERBALL, 0.6F, 1.0F);
		WaterEssenceEntity.fire(level, player);
	}

	/** The game hurts at 20 below 0, which is never reached. */
	@Override
	public void passive(ItemStack stack, ServerLevel level, ServerPlayer player) {
		if (player.getAirSupply() < 0) {
			player.setAirSupply(0);
		}
		Flight.feelWater(player);
	}

	@Override
	public Lift lift(ServerPlayer player) {
		return Flight.inWater(player) ? Lift.FLYING : Lift.NONE;
	}
}
