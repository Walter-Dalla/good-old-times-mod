package com.goodoldtimes.ee2.element;

import com.goodoldtimes.ee2.Ee2Sounds;
import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.area.Shape;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The Volcanite Amulet: lava, paid block by block, and on the hotbar no burning and flight in lava. */
public class VolcaniteItem extends AmuletItem {
	public VolcaniteItem(Item.Properties properties) {
		super(properties, Blocks.LAVA, Ee2Sounds.TRANSMUTE);
	}

	@Override
	boolean pay(ServerPlayer player) {
		return Liquids.payRedstone(player);
	}

	@Override
	boolean fills(BlockState state) {
		return state.isAir();
	}

	@Override
	public void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
		swing(stack, player);
		sound(level, player, Ee2Sounds.TRANSMUTE, 0.6F, 1.0F);
		LavaEssenceEntity.fire(level, player);
	}

	/** Dries the cube around the head, for free. */
	@Override
	public void onExtra(ItemStack stack, ServerLevel level, ServerPlayer player) {
		sound(level, player, Ee2Sounds.TRANSMUTE, 0.8F, 1.5F);
		boolean[] hissed = {false};
		Shape.cube(AreaBinding.cell(head(player)), 1 + charge(stack)).walk((cell, start) -> {
			BlockPos pos = AreaBinding.pos(cell);
			if (level.hasChunkAt(pos) && AreaBinding.mayChange(level, player, pos, Direction.UP, stack) && Liquids.dry(level, pos, player) && !hissed[0]) {
				hissed[0] = true;
				sound(level, player, SoundEvents.GENERIC_EXTINGUISH_FIRE, 1.0F, 1.2F / (level.getRandom().nextFloat() * 0.2F + 0.9F));
			}
			return true;
		});
	}

	@Override
	public void passive(ItemStack stack, ServerLevel level, ServerPlayer player) {
		HotbarGift.coolDown(player);
		Flight.feelLava(player);
	}

	@Override
	public boolean fireproof() {
		return true;
	}

	@Override
	public Lift lift(ServerPlayer player) {
		return Flight.inLava(player) ? Lift.FLYING : Lift.NONE;
	}
}
