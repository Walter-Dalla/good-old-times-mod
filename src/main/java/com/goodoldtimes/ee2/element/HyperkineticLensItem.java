package com.goodoldtimes.ee2.element;

import com.goodoldtimes.ee2.Ee2Sounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The Hyperkinetic Lens: every way of using it fires a {@link HyperkinesisEntity} of the power of its charge. */
public class HyperkineticLensItem extends ElementItem {
	/** The price of a shot by charge, in units of 384 EMC. */
	private static final int[] COST = {1, 2, 4, 6};

	public HyperkineticLensItem(Item.Properties properties) {
		super(properties, 3);
	}

	@Override
	protected void useInAir(ItemStack stack, ServerLevel level, ServerPlayer player) {
		sound(level, player, Ee2Sounds.WALL, 1.0F, 1.0F);
		fire(stack, level, player);
	}

	@Override
	public void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
		useInAir(stack, level, player);
	}

	/** Without the sound. */
	@Override
	public void onLeftClick(ItemStack stack, ServerLevel level, ServerPlayer player) {
		fire(stack, level, player);
	}

	private void fire(ItemStack stack, ServerLevel level, ServerPlayer player) {
		HyperkinesisEntity.fire(level, player, charge(stack), COST[charge(stack)]);
	}
}
