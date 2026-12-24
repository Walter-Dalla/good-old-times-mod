package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.RubberWoodBlock.Resin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The treetap of IndustrialCraft 2: {@link #USES} uses. Used on the hole side of a rubber wood, it drains a
 * wet hole (1 to 3 sticky resin pop out of that side and the hole turns dry) or, on a dry hole,
 * closes it for good on one chance in {@link #CLOSE_CHANCE} and, rolled apart, gets one resin on
 * one chance in {@link #DRY_RESIN_CHANCE}. Any use on rubber wood wears the tool by one, even on a
 * side with no hole. Each time resin pops out, the treetap sound plays at the block.
 */
public class TreetapItem extends Item {
	/** 1.2.5 declared 16 and broke it only past them. */
	public static final int USES = 17;
	/** A dry hole closes for good (the block turns {@link Resin#NATURAL}) on one chance in this many. */
	public static final int CLOSE_CHANCE = 5;
	/** A dry hole still gives one resin on one chance in this many. */
	public static final int DRY_RESIN_CHANCE = 5;
	/** Ticks before a player can pick up the resin that popped out. */
	public static final int PICK_UP_DELAY = 10;

	public TreetapItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		if (!state.is(Ic2Resources.RUBBER_WOOD)) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel server) {
			extract(server, pos, state, context.getClickedFace(), server.getRandom());
			ItemStack stack = context.getItemInHand();
			Player player = context.getPlayer();
			if (player != null) {
				stack.hurtAndBreak(1, player, context.getHand());
			} else {
				stack.hurtAndBreak(1, server, null, item -> {
				});
			}
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * Drains the hole when {@code side} is the hole's side; nothing on any other side. The chances
	 * are rolled on {@code random} (the level's in play), in this order: for a wet hole the resin
	 * count, for a dry hole the closing and then the resin.
	 */
	public static void extract(ServerLevel level, BlockPos pos, BlockState state, Direction side, RandomSource random) {
		Resin resin = state.getValue(RubberWoodBlock.RESIN);
		if (!resin.hasHole() || state.getValue(RubberWoodBlock.FACING) != side) {
			return;
		}
		if (resin == Resin.WET) {
			level.setBlock(pos, state.setValue(RubberWoodBlock.RESIN, Resin.DRY), Block.UPDATE_ALL);
			eject(level, pos, side, random.nextInt(3) + 1);
			level.scheduleTick(pos, Ic2Resources.RUBBER_WOOD, RubberWoodBlock.DRY_LOOK_TICKS);
			return;
		}
		if (random.nextInt(CLOSE_CHANCE) == 0) {
			level.setBlock(pos, state.setValue(RubberWoodBlock.RESIN, Resin.NATURAL), Block.UPDATE_ALL);
		}
		if (random.nextInt(DRY_RESIN_CHANCE) == 0) {
			eject(level, pos, side, 1);
		}
	}

	/** {@code count} sticky resin from the middle of the block, a little toward {@code side}. */
	private static void eject(ServerLevel level, BlockPos pos, Direction side, int count) {
		double x = pos.getX() + 0.5 + side.getStepX() * 0.3;
		double y = pos.getY() + 0.5;
		double z = pos.getZ() + 0.5 + side.getStepZ() * 0.3;
		for (int i = 0; i < count; i++) {
			ItemEntity resin = new ItemEntity(level, x, y, z, new ItemStack(Ic2Resources.STICKY_RESIN));
			resin.setPickUpDelay(PICK_UP_DELAY);
			level.addFreshEntity(resin);
		}
		Ic2Sounds.play(level, pos, Ic2Sounds.TREETAP);
	}
}
