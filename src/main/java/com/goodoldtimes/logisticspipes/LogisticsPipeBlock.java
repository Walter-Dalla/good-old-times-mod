package com.goodoldtimes.logisticspipes;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.GenericPipeBlockEntity;
import com.goodoldtimes.buildcraft.transport.PipeKind;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A logistics pipe of one {@link LogisticsPipeKind}: a BuildCraft item pipe that joins every other
 * item pipe. Only a chassis has {@link #TARGET}, the face of the inventory its modules work on.
 */
public class LogisticsPipeBlock extends GenericPipeBlock {
	private final LogisticsPipeKind logisticsKind;

	public LogisticsPipeBlock(LogisticsPipeKind logisticsKind, Properties properties) {
		this.logisticsKind = logisticsKind;
		super(PipeKind.LOGISTICS_PIPE, properties, logisticsKind.chassis());
	}

	public LogisticsPipeKind logisticsKind() {
		return logisticsKind;
	}

	@Override
	protected GenericPipeBlockEntity createPipe(BlockPos pos, BlockState state) {
		return new LogisticsPipeBlockEntity(pos, state);
	}

	@Override
	protected BlockEntityType<? extends GenericPipeBlockEntity> pipeType() {
		return LogisticsBlocks.PIPE;
	}

	/**
	 * Sneaking with an empty hand, or clicking with the network monitor, the remote orderer or the
	 * wrench, sneaking or not, is answered here, before BuildCraft's wires and gates; any other
	 * click is left to them. A pipe not in the network yet uses the click and does nothing.
	 */
	@Override
	protected @Nullable InteractionResult usedFirst(ItemStack held, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand) {
		LogisticsClicks click = null;
		if (held.isEmpty()) {
			if (!player.isSecondaryUseActive() || hand != InteractionHand.MAIN_HAND) {
				return null;
			}
			click = LogisticsClicks.DISPLAY;
		} else if (held.is(LogisticsItems.NETWORK_MONITOR)) {
			click = LogisticsClicks.MONITOR;
		} else if (held.is(LogisticsItems.REMOTE_ORDERER)) {
			click = LogisticsClicks.ORDERER;
		} else if (!held.is(BuildCraftItems.WRENCH)) {
			return null;
		}
		if (!(level instanceof ServerLevel) || !(level.getBlockEntity(pos) instanceof LogisticsPipeBlockEntity pipe)
				|| !pipe.host().joined()) {
			return InteractionResult.SUCCESS;
		}
		if (click == null) {
			return pipe.logic().wrenched(player);
		}
		return player instanceof ServerPlayer serverPlayer ? click.clicked(serverPlayer, pipe) : InteractionResult.SUCCESS;
	}

	/**
	 * {@code UseBlockCallback} listener: the game does not offer the block the click of a player who
	 * sneaks with something in hand, so that click is answered here, as {@link #usedFirst} does.
	 */
	static InteractionResult sneakingClick(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (player.isSpectator() || !player.isSecondaryUseActive()) {
			return InteractionResult.PASS;
		}
		BlockPos pos = hit.getBlockPos();
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof LogisticsPipeBlock block)) {
			return InteractionResult.PASS;
		}
		InteractionResult result = block.usedFirst(player.getItemInHand(hand), state, level, pos, player, hand);
		return result == null ? InteractionResult.PASS : result;
	}
}
