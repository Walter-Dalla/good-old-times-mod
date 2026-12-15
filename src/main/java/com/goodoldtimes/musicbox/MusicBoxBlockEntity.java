package com.goodoldtimes.musicbox;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A music box in the world: the chosen song (the id of a jukebox song as text, {@code ""} for none)
 * and the powered flag of {@link MusicBoxRule#step}. Saved as {@code Song} and {@code Powered}, the
 * original's keys.
 */
public class MusicBoxBlockEntity extends BlockEntity {
	private static final String SONG_TAG = "Song";
	private static final String POWERED_TAG = "Powered";

	private String song = MusicBoxRule.NO_SONG;
	private boolean powered = MusicBoxRule.START_POWERED;

	public MusicBoxBlockEntity(BlockPos pos, BlockState state) {
		super(MusicBox.BLOCK_ENTITY, pos, state);
	}

	public String song() {
		return song;
	}

	public void setSong(String song) {
		this.song = song;
		setChanged();
	}

	public boolean powered() {
		return powered;
	}

	/** Server tick: {@link MusicBoxRule#step} on the neighbour signal. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, MusicBoxBlockEntity box) {
		MusicBoxRule.Step step = MusicBoxRule.step(box.powered, level.hasNeighborSignal(pos));
		if (step.powered() != box.powered) {
			box.powered = step.powered();
			box.setChanged();
		}
		if (step.play() && level instanceof ServerLevel server) {
			MusicBoxPayloads.broadcastPlay(server, pos, box.song);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		song = input.getStringOr(SONG_TAG, MusicBoxRule.NO_SONG);
		powered = input.getBooleanOr(POWERED_TAG, MusicBoxRule.START_POWERED);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putString(SONG_TAG, song);
		output.putBoolean(POWERED_TAG, powered);
	}
}
