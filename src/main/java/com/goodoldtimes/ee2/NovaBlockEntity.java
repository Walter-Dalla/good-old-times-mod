package com.goodoldtimes.ee2;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Remembers who placed a {@link NovaBlock}, by name (saved key {@code player}), and looks every tick for fire beside it. */
public class NovaBlockEntity extends BlockEntity {
	static final String PLAYER_TAG = "player";

	private @Nullable String player;

	public NovaBlockEntity(BlockPos pos, BlockState state) {
		super(Ee2Nova.NOVA_BLOCK_ENTITY, pos, state);
	}

	static void serverTick(Level level, BlockPos pos, BlockState state, NovaBlockEntity nova) {
		if (level instanceof ServerLevel server && state.getBlock() instanceof NovaBlock block && fireBeside(server, pos)) {
			block.light(server, pos);
		}
	}

	private static boolean fireBeside(ServerLevel level, BlockPos pos) {
		for (Direction side : Direction.values()) {
			BlockPos beside = pos.relative(side);
			if (level.hasChunkAt(beside) && level.getBlockState(beside).is(BlockTags.FIRE)) {
				return true;
			}
		}
		return false;
	}

	void setPlacer(ServerPlayer placer) {
		player = placer.getScoreboardName();
		setChanged();
	}

	/** Who placed it, when that player is in {@code level} now. */
	@Nullable ServerPlayer placer(ServerLevel level) {
		return playerNamed(level, player);
	}

	static @Nullable ServerPlayer playerNamed(ServerLevel level, @Nullable String name) {
		for (ServerPlayer player : level.players()) {
			if (player.getScoreboardName().equals(name)) {
				return player;
			}
		}
		return null;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		if (player != null) {
			output.putString(PLAYER_TAG, player);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		player = input.getString(PLAYER_TAG).orElse(null);
	}
}
