package com.goodoldtimes.client.musicbox;

import java.util.Optional;

import com.goodoldtimes.musicbox.MusicBoxPayloads;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.phys.Vec3;

/**
 * The one stream of the music boxes ({@code docs/modpack/musicbox.md} § Tocar): a song from any box
 * stops the one a box started before, and stops the game's background music, which waits until the
 * box's song ends ({@code MusicTickMixin}). The game's jukeboxes are left alone: the stream is played
 * directly, not through the jukebox level event.
 */
public final class MusicBoxPlayer {
	/** The song a box started and that may still be playing; {@code null} when none. */
	private static SoundInstance playing;

	private MusicBoxPlayer() {
	}

	/** Receiver of {@link MusicBoxPayloads.Play}; runs on the client thread. */
	static void receive(MusicBoxPayloads.Play payload, ClientPlayNetworking.Context context) {
		play(payload.pos(), payload.song());
	}

	/**
	 * Stops the box stream, then plays {@code song} from the centre of {@code pos} when it is a known
	 * jukebox song; an empty or unknown song only stops (as the original did).
	 */
	public static void play(BlockPos pos, String song) {
		Minecraft minecraft = Minecraft.getInstance();
		stop();
		Optional<JukeboxSong> found = find(minecraft.level, song);
		if (found.isEmpty()) {
			return;
		}
		minecraft.getMusicManager().stopPlaying();
		SoundInstance instance = SimpleSoundInstance.forJukeboxSong(found.get().soundEvent().value(), Vec3.atCenterOf(pos));
		minecraft.getSoundManager().play(instance);
		playing = instance;
	}

	/** Whether a box's song is playing; one that ended by itself is forgotten here. */
	public static boolean isPlaying() {
		if (playing != null && !Minecraft.getInstance().getSoundManager().isActive(playing)) {
			playing = null;
		}
		return playing != null;
	}

	/** Stops the stream a box started, if any. */
	private static void stop() {
		if (playing != null) {
			Minecraft.getInstance().getSoundManager().stop(playing);
			playing = null;
		}
	}

	/** Forgets the held stream when leaving a world; the sound engine stops its sounds by itself. */
	static void release() {
		playing = null;
	}

	private static Optional<JukeboxSong> find(ClientLevel level, String song) {
		Identifier id = Identifier.tryParse(song);
		if (level == null || song.isEmpty() || id == null) {
			return Optional.empty();
		}
		return level.registryAccess().lookupOrThrow(Registries.JUKEBOX_SONG).getOptional(id);
	}
}
