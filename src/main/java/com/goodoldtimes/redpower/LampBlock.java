package com.goodoldtimes.redpower;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;

/**
 * A lamp, {@link #LIT} while any of its six faces is powered. It answers in the same tick, on and
 * off: it has none of the wait the game's redstone lamp has before going off.
 */
public class LampBlock extends Block {
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	/** Light a lit lamp gives. */
	static final int LIGHT = 15;

	public LampBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(LIT, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LIT);
	}

	/** Also runs when a command or a piston puts the lamp there; its own change of {@link #LIT} is skipped. */
	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!oldState.is(this)) {
			readPower(state, level, pos);
		}
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbourBlock, @Nullable Orientation orientation,
			boolean movedByPiston) {
		readPower(state, level, pos);
	}

	private static void readPower(BlockState state, Level level, BlockPos pos) {
		if (level.isClientSide()) {
			return;
		}
		boolean powered = level.hasNeighborSignal(pos);
		if (state.getValue(LIT) != powered) {
			level.setBlock(pos, state.setValue(LIT, powered), Block.UPDATE_CLIENTS);
		}
	}

	/** Redstone dust turns to the lamp; it emits no power itself. */
	@Override
	protected boolean isSignalSource(BlockState state) {
		return true;
	}
}
