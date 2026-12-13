package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.brew.Booze;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The stone mug of IndustrialCraft 2. Used on the face of a booze barrel that holds the treetap,
 * it draws one litre: the mug becomes a {@link BoozeMugItem} holding the barrel's drink as it was
 * before the draw. From a stack of several, one mug leaves the stack and the full one goes to the
 * inventory (or drops at the player's feet).
 */
public class EmptyMugItem extends Item {
	public EmptyMugItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		Direction face = context.getClickedFace();
		Player player = context.getPlayer();
		if (player == null || !state.is(Ic2Brewing.BARREL) || state.getValue(BarrelBlock.TREETAP).face() != face) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			// the client was sent the contents: an empty barrel refuses the draw
			return level.getBlockEntity(pos) instanceof BarrelBlockEntity seen && seen.rule().isEmpty()
					? InteractionResult.FAIL : InteractionResult.SUCCESS;
		}
		if (!(level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel) || barrel.rule().treetapSide() != face.get3DDataValue()) {
			return InteractionResult.PASS;
		}
		Booze drawn = barrel.rule().drawMug();
		if (drawn == null) {
			return InteractionResult.PASS;
		}
		barrel.changed();
		ItemStack full = BoozeMugItem.of(drawn);
		ItemStack held = context.getItemInHand();
		if (held.getCount() > 1) {
			held.shrink(1);
			if (!player.getInventory().add(full)) {
				player.spawnAtLocation((ServerLevel) level, full);
			}
		} else {
			player.setItemInHand(context.getHand(), full);
		}
		return InteractionResult.SUCCESS;
	}
}
