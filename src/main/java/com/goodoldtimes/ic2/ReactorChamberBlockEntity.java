package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSource;
import com.goodoldtimes.ic2.reactor.ReactorRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A reactor chamber's place in the EU network: a source on every face, a sink on none, that sends
 * only what its reactor could not send itself ({@link ReactorBlockEntity}). It ticks on its own
 * never; its slots are the reactor's, reached through {@link ReactorChamberBlock}.
 */
public class ReactorChamberBlockEntity extends BlockEntity implements EuSource {
	/** The faces looked at for the reactor, in this order. */
	private static final Direction[] REACTOR_SEARCH = {Direction.EAST, Direction.WEST, Direction.UP, Direction.DOWN, Direction.SOUTH,
			Direction.NORTH};

	public ReactorChamberBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Reactor.REACTOR_CHAMBER_BLOCK_ENTITY, pos, state);
	}

	/** The reactor this chamber touches; {@code null} when none. */
	public @Nullable ReactorBlockEntity reactor() {
		return level == null ? null : reactorAround(level, worldPosition);
	}

	/** The first reactor on a face of {@code pos}, looked for east, west, up, down, south, north; {@code null} when none. */
	static @Nullable ReactorBlockEntity reactorAround(BlockGetter level, BlockPos pos) {
		for (Direction face : REACTOR_SEARCH) {
			if (level.getBlockEntity(pos.relative(face)) instanceof ReactorBlockEntity reactor) {
				return reactor;
			}
		}
		return null;
	}

	/**
	 * Sends {@code amount} EU into the network from this chamber.
	 *
	 * @return what no sink took
	 */
	int sendEnergy(ServerLevel level, int amount) {
		return Ic2Energy.network(level).emit(Ic2Energy.euPos(worldPosition), amount);
	}

	@Override
	public boolean emitsTo(EuSide side, EuNode receiver) {
		return true;
	}

	@Override
	public boolean acceptsFrom(EuSide side, EuNode emitter) {
		return false;
	}

	@Override
	public int maxOutput() {
		return ReactorRule.MAX_OUTPUT;
	}
}
