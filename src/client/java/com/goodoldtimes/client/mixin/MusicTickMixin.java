package com.goodoldtimes.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.goodoldtimes.client.musicbox.MusicBoxPlayer;

import net.minecraft.client.sounds.MusicManager;

/**
 * The game's background music waits while a music box plays: as in 1.2.5, no song starts and the
 * time to the next one does not run. Both happen in the one method skipped here, 26.4:
 * <pre>
 * public void tick();
 *   194: aload_0
 *   196: getfield      nextSongDelay:I
 *   199: iconst_1
 *   200: isub
 *   202: putfield      nextSongDelay:I
 *   205: ifgt          213
 *   210: invokevirtual startPlaying:(Lnet/minecraft/sounds/Music;)V
 *   213: return
 * </pre>
 * The song that was playing is stopped once, by {@link MusicBoxPlayer#play}.
 */
@Mixin(MusicManager.class)
abstract class MusicTickMixin {
	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void goodOldTimes$waitForTheMusicBox(CallbackInfo info) {
		if (MusicBoxPlayer.isPlaying()) {
			info.cancel();
		}
	}
}
