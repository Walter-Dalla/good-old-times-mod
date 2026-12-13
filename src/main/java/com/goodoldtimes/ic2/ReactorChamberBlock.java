package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.item.WrenchRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A reactor chamber: stands only beside exactly one nuclear reactor, whose grid it widens by one
 * column, and pops off as an item as soon as that is no longer so (its reactor gone, or a second
 * one placed beside it). Using it opens its reactor's screen; hoppers reach its reactor's slots
 * through it (the container is the reactor's, so breaking a chamber spills nothing). The reactor's
 * hot hull puffs smoke and flames on it too.
 */
public class ReactorChamberBlock extends BaseEntityBlock implements Wrenchable, WorldlyContainerHolder {
	public ReactorChamberBlock(Properties properties) {
		super(properties);
	}

	@Override
	public WrenchRule.Target wrenchTarget() {
		return WrenchRule.Target.REACTOR_CHAMBER;
	}

	/** Exactly one of the six neighbours is a nuclear reactor. */
	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		int reactors = 0;
		for (Direction face : Direction.values()) {
			if (level.getBlockState(pos.relative(face)).is(Ic2Reactor.NUCLEAR_REACTOR)) {
				reactors++;
			}
		}
		return reactors == 1;
	}

	/** A chamber that may no longer stand here drops itself and leaves. */
	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbourBlock, @Nullable Orientation orientation,
			boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighbourBlock, orientation, movedByPiston);
		if (level instanceof ServerLevel && !state.canSurvive(level, pos)) {
			popResource(level, pos, new ItemStack(this));
			level.removeBlock(pos, false);
		}
	}

	/** A wrench acts before the reactor's screen. */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hitResult) {
		return Wrenchable.useItemOn(stack, level, pos, player, hand, hitResult);
	}

	/** Right click without sneaking opens the screen of the reactor this chamber touches. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (player.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}
		ReactorBlockEntity reactor = ReactorChamberBlockEntity.reactorAround(level, pos);
		if (reactor == null) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel) {
			player.openMenu(reactor);
		}
		return InteractionResult.SUCCESS;
	}

	/** Client side: the smoke and flames of the reactor's hull, by its heat. */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		ReactorBlockEntity reactor = ReactorChamberBlockEntity.reactorAround(level, pos);
		if (reactor != null) {
			ReactorBlock.heatParticles(level, pos, reactor.heat(), random);
		}
	}

	/** The reactor's slots, for hoppers and the like; {@code null} with no reactor beside. */
	@Override
	public @Nullable WorldlyContainer getContainer(BlockState state, LevelAccessor level, BlockPos pos) {
		return ReactorChamberBlockEntity.reactorAround(level, pos);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new ReactorChamberBlockEntity(pos, state);
	}
}
