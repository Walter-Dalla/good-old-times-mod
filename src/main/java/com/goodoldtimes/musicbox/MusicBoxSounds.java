package com.goodoldtimes.musicbox;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/**
 * The sound events of the three songs that came in the original MusicBox jar, ids
 * {@code good-old-times:musicbox.<name>} ({@code docs/modpack/musicbox.md} § Músicas). Each one
 * streams its file under {@code sounds/musicbox/}; the jukebox songs that play them are data,
 * {@code data/good-old-times/jukebox_song/<name>.json}.
 */
public final class MusicBoxSounds {
	public static final SoundEvent STILL_ALIVE = register("still_alive");
	public static final SoundEvent WANT_YOU_GONE = register("want_you_gone");
	public static final SoundEvent OOT_SECRET = register("oot_secret");

	private MusicBoxSounds() {
	}

	private static SoundEvent register(String name) {
		return Registry.register(BuiltInRegistries.SOUND_EVENT, GoodOldTimes.id("musicbox." + name),
				SoundEvent.createVariableRangeEvent(GoodOldTimes.id("musicbox." + name)));
	}

	/** Called once from {@link MusicBox#register()}: loads the class, which registers the events. */
	public static void register() {
	}
}
