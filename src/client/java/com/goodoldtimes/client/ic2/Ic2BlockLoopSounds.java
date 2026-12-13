package com.goodoldtimes.client.ic2;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.goodoldtimes.ic2.Ic2Sounds;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * The looping sounds of the IndustrialCraft 2 blocks that work ({@link Ic2Sounds#blockLoop}): every
 * loaded block entity within hearing range of the local player whose block has a loop plays, at
 * the block centre, the loops its current state answers. A block that starts playing plays its
 * start sound, one that stops plays its stop sound; a block removed or out of range just goes
 * silent. One sound instance per block and loop.
 *
 * <p>Also the operation sounds ({@link Ic2Sounds#blockOperation}): the server's operation events
 * start the block's sound once from its beginning and cut it at the end or on a cut; a block
 * removed, unloaded or replaced cuts it too.
 */
public final class Ic2BlockLoopSounds {
	/** The distance at which a block sound of the default range fades out. */
	private static final double RANGE = 16.0;
	private static final int CHUNK_RADIUS = (int) Math.ceil(RANGE / 16.0) + 1;
	private static final Map<BlockPos, Playing> BLOCKS = new HashMap<>();
	private static final Map<BlockPos, Operation> OPERATIONS = new HashMap<>();
	private static ClientLevel lastLevel;

	private Ic2BlockLoopSounds() {
	}

	/** Called once from {@link Ic2Client#register()}. */
	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(Ic2BlockLoopSounds::tick);
		Ic2Sounds.listenToOperations(Ic2BlockLoopSounds::onOperation);
	}

	/** An operation event of the machine at {@code pos}: a start plays the sound anew, an end or a cut stops it. */
	private static void onOperation(Level level, BlockPos pos, Ic2Sounds.BlockOperation sound, int event) {
		Minecraft minecraft = Minecraft.getInstance();
		BlockPos key = pos.immutable();
		Operation previous = OPERATIONS.remove(key);
		if (previous != null) {
			previous.end();
		}
		if (event == Ic2Sounds.OPERATION_START && level == minecraft.level) {
			Operation instance = new Operation(sound.operation(), key, level.getBlockState(key).getBlock());
			OPERATIONS.put(key, instance);
			minecraft.getSoundManager().play(instance);
		}
	}

	private static void tick(Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		ClientLevel level = minecraft.level;
		if (player == null || level == null || level != lastLevel) {
			stopAll();
			lastLevel = level;
			if (player == null || level == null) {
				return;
			}
		}
		Iterator<Map.Entry<BlockPos, Operation>> operations = OPERATIONS.entrySet().iterator();
		while (operations.hasNext()) {
			Map.Entry<BlockPos, Operation> entry = operations.next();
			Operation operation = entry.getValue();
			if (operation.isStopped() || !level.isLoaded(entry.getKey()) || !level.getBlockState(entry.getKey()).is(operation.block)) {
				operation.end();
				operations.remove();
			}
		}
		Set<BlockPos> seen = new HashSet<>();
		int chunkX = player.blockPosition().getX() >> 4;
		int chunkZ = player.blockPosition().getZ() >> 4;
		for (int dx = -CHUNK_RADIUS; dx <= CHUNK_RADIUS; dx++) {
			for (int dz = -CHUNK_RADIUS; dz <= CHUNK_RADIUS; dz++) {
				LevelChunk chunk = level.getChunkSource().getChunk(chunkX + dx, chunkZ + dz, ChunkStatus.FULL, false);
				if (chunk == null) {
					continue;
				}
				for (BlockEntity entity : chunk.getBlockEntities().values()) {
					BlockState state = entity.getBlockState();
					Ic2Sounds.BlockLoop loop = Ic2Sounds.blockLoopOf(state.getBlock());
					BlockPos pos = entity.getBlockPos();
					if (loop == null || entity.isRemoved() || !inRange(player, pos)) {
						continue;
					}
					BlockPos key = pos.immutable();
					seen.add(key);
					update(minecraft, level, key, loop, loop.loops().apply(state));
				}
			}
		}
		Iterator<Map.Entry<BlockPos, Playing>> it = BLOCKS.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<BlockPos, Playing> entry = it.next();
			if (!seen.contains(entry.getKey())) {
				entry.getValue().stopAll();
				it.remove();
			}
		}
	}

	private static boolean inRange(LocalPlayer player, BlockPos pos) {
		return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= RANGE * RANGE;
	}

	/** Brings the sounds of the block at {@code pos} to {@code wanted}, with its start or stop sound on a change. */
	private static void update(Minecraft minecraft, ClientLevel level, BlockPos pos, Ic2Sounds.BlockLoop loop, List<SoundEvent> wanted) {
		Playing playing = BLOCKS.get(pos);
		if (playing == null) {
			// First seen (placed, loaded or come into range): no start sound for a block already working.
			playing = new Playing(!wanted.isEmpty());
			BLOCKS.put(pos, playing);
		} else if (playing.on != !wanted.isEmpty()) {
			SoundEvent edge = wanted.isEmpty() ? loop.stop() : loop.start();
			if (edge != null) {
				level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, edge, SoundSource.BLOCKS, 1.0F, 1.0F, false);
			}
			playing.on = !wanted.isEmpty();
		}
		Iterator<Map.Entry<SoundEvent, Loop>> it = playing.loops.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<SoundEvent, Loop> entry = it.next();
			if (!wanted.contains(entry.getKey()) || entry.getValue().isStopped()) {
				entry.getValue().end();
				it.remove();
			}
		}
		for (SoundEvent sound : wanted) {
			if (!playing.loops.containsKey(sound)) {
				Loop instance = new Loop(sound, pos);
				playing.loops.put(sound, instance);
				minecraft.getSoundManager().play(instance);
			}
		}
	}

	private static void stopAll() {
		for (Playing playing : BLOCKS.values()) {
			playing.stopAll();
		}
		BLOCKS.clear();
		for (Operation operation : OPERATIONS.values()) {
			operation.end();
		}
		OPERATIONS.clear();
	}

	/** The loops one block plays now and whether it was playing any. */
	private static final class Playing {
		final Map<SoundEvent, Loop> loops = new HashMap<>();
		boolean on;

		Playing(boolean on) {
			this.on = on;
		}

		void stopAll() {
			for (Loop loop : loops.values()) {
				loop.end();
			}
			loops.clear();
		}
	}

	/** One play of an operation sound at a block centre, not looped, cut when told. */
	private static final class Operation extends AbstractTickableSoundInstance {
		final Block block;

		Operation(SoundEvent sound, BlockPos pos, Block block) {
			super(sound, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
			this.block = block;
			this.looping = false;
			this.delay = 0;
			this.x = pos.getX() + 0.5;
			this.y = pos.getY() + 0.5;
			this.z = pos.getZ() + 0.5;
		}

		@Override
		public void tick() {
		}

		void end() {
			stop();
		}
	}

	/** A looping sound fixed at a block centre, ended when told. */
	private static final class Loop extends AbstractTickableSoundInstance {
		Loop(SoundEvent sound, BlockPos pos) {
			super(sound, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
			this.looping = true;
			this.delay = 0;
			this.x = pos.getX() + 0.5;
			this.y = pos.getY() + 0.5;
			this.z = pos.getZ() + 0.5;
		}

		@Override
		public void tick() {
		}

		void end() {
			stop();
		}
	}
}
