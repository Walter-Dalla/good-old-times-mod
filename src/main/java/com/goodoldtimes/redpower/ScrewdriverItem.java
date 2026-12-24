package com.goodoldtimes.redpower;

import com.goodoldtimes.redpower.micro.ScrewdriverRule;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * RedPower 2's screwdriver ({@code docs/modpack/redpower-2-chave-de-fenda.md}): turns the repeater,
 * the dispenser, the retracted piston and the parts of a {@link Rotatable}, as {@link ScrewdriverRule}
 * says. Handled before the block's own use, as in 1.2.5; a refused click costs nothing and goes on to
 * that use.
 */
public class ScrewdriverItem extends Item {
	public ScrewdriverItem(Properties properties) {
		super(properties);
	}

	/** {@code UseBlockCallback} listener, registered by {@link RedPowerHandTools#register()}. */
	static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isSpectator() || !(stack.getItem() instanceof ScrewdriverItem)
				|| !player.mayUseItemAt(hit.getBlockPos(), hit.getDirection(), stack)
				|| !(turn(level, hit.getBlockPos()) || turnPart(level, player, hit))) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			stack.hurtAndBreak(ScrewdriverRule.TURN_COST, player, hand);
		}
		return InteractionResult.SUCCESS;
	}

	/** Whether the block is one of the game's that turn; only the server turns it. */
	private static boolean turn(Level level, BlockPos pos) {
		BlockState turned = turned(level, pos, level.getBlockState(pos));
		if (turned == null) {
			return false;
		}
		if (!level.isClientSide()) {
			level.setBlock(pos, turned, Block.UPDATE_ALL);
		}
		return true;
	}

	/** Whether the part aimed at in a {@link Rotatable} turns; only the server turns it. */
	private static boolean turnPart(Level level, Player player, BlockHitResult hit) {
		if (!(level.getBlockEntity(hit.getBlockPos()) instanceof Rotatable rotatable)) {
			return false;
		}
		int part = rotatable.aimedPart(player, hit);
		if (part == Rotatable.NO_PART) {
			return false;
		}
		boolean sneaking = player.isSecondaryUseActive();
		int max = rotatable.maxRotation(part, sneaking);
		if (max == 0) {
			return false;
		}
		if (!level.isClientSide()) {
			rotatable.rotate(part, sneaking, ScrewdriverRule.next(rotatable.rotation(part, sneaking), max));
		}
		return true;
	}

	/** One of the game's blocks after a turn; null for a block that does not turn. */
	private static @Nullable BlockState turned(Level level, BlockPos pos, BlockState state) {
		if (state.is(Blocks.REPEATER)) {
			int input = ScrewdriverRule.repeater(state.getValue(RepeaterBlock.FACING).get3DDataValue());
			BlockState turned = state.setValue(RepeaterBlock.FACING, Direction.from3DDataValue(input));
			// Other repeaters lock it from its sides, which are now others.
			return turned.setValue(RepeaterBlock.LOCKED, ((RepeaterBlock) state.getBlock()).isLocked(level, pos, turned));
		}
		if (state.is(Blocks.DISPENSER)) {
			int facing = ScrewdriverRule.dispenser(state.getValue(DispenserBlock.FACING).get3DDataValue());
			return state.setValue(DispenserBlock.FACING, Direction.from3DDataValue(facing));
		}
		if (state.is(Blocks.PISTON) || state.is(Blocks.STICKY_PISTON)) {
			int facing = ScrewdriverRule.piston(state.getValue(PistonBaseBlock.FACING).get3DDataValue(), state.getValue(PistonBaseBlock.EXTENDED));
			return facing == ScrewdriverRule.REFUSED ? null : state.setValue(PistonBaseBlock.FACING, Direction.from3DDataValue(facing));
		}
		return null;
	}
}
