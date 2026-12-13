package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.energy.CableType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The insulation cutter ({@code docs/modpack/industrialcraft-2-ferramentas.md} § Alicate).
 * Right-click on a cable that takes one more layer of insulation: one rubber from the player's
 * inventory goes on it, for 1 point. Left-click on a cable with a layer (through
 * {@link CableBlock}'s attack hook): the layer comes off as a rubber dropped at the cable, for 3
 * points. The cable becomes the other cable block, with the arms it had.
 */
public class CutterItem extends Item {
	/** Durability points of the cutter. */
	public static final int USES = 512;
	/** Points a layer put on costs. */
	public static final int INSULATE_COST = 1;
	/** Points a layer taken off costs. */
	public static final int STRIP_COST = 3;
	/** Ticks before a player can pick up the stripped rubber. */
	private static final int PICK_UP_DELAY = 10;

	public CutterItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Player player = context.getPlayer();
		BlockState state = level.getBlockState(pos);
		if (player == null || !(state.getBlock() instanceof CableBlock cable) || cable.type().moreInsulation() == null) {
			return InteractionResult.PASS;
		}
		int rubber = rubberSlot(player.getInventory());
		if (rubber < 0) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		player.getInventory().removeItem(rubber, 1);
		swap(level, pos, state, cable.type().moreInsulation());
		context.getItemInHand().hurtAndBreak(INSULATE_COST, player, context.getHand());
		return InteractionResult.SUCCESS;
	}

	/**
	 * A player started digging the cable at {@code pos} with {@code cutter} in the main hand: one
	 * layer comes off when there is one.
	 */
	public static void strip(Level level, BlockPos pos, BlockState state, Player player, ItemStack cutter) {
		if (!(level instanceof ServerLevel serverLevel) || !(state.getBlock() instanceof CableBlock cable)) {
			return;
		}
		CableType less = cable.type().lessInsulation();
		if (less == null) {
			return;
		}
		swap(level, pos, state, less);
		double x = pos.getX() + serverLevel.getRandom().nextFloat() * 0.7 + 0.15;
		double y = pos.getY() + serverLevel.getRandom().nextFloat() * 0.7 + 0.15;
		double z = pos.getZ() + serverLevel.getRandom().nextFloat() * 0.7 + 0.15;
		ItemEntity drop = new ItemEntity(serverLevel, x, y, z, new ItemStack(Ic2Resources.RUBBER));
		drop.setPickUpDelay(PICK_UP_DELAY);
		serverLevel.addFreshEntity(drop);
		cutter.hurtAndBreak(STRIP_COST, player, InteractionHand.MAIN_HAND);
		Ic2Sounds.play(level, pos, Ic2Sounds.INSULATION_CUTTERS);
	}

	/** The first slot of the inventory holding rubber; -1 for none. */
	private static int rubberSlot(Inventory inventory) {
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			if (inventory.getItem(slot).is(Ic2Resources.RUBBER)) {
				return slot;
			}
		}
		return -1;
	}

	/** Replaces the cable with one of {@code type}, keeping its arms and its colour (even on a bare cable, as 1.2.5 kept it). */
	private static void swap(Level level, BlockPos pos, BlockState state, CableType type) {
		BlockState next = Ic2.cableBlock(type).defaultBlockState().setValue(CableBlock.COLOR, state.getValue(CableBlock.COLOR));
		for (Direction direction : Direction.values()) {
			next = next.setValue(CableBlock.CONNECTED.get(direction), state.getValue(CableBlock.CONNECTED.get(direction)));
		}
		level.setBlock(pos, next, Block.UPDATE_ALL);
	}
}
